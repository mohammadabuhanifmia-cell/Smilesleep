package com.example.smartcontrols

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.PointF
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.FaceDetector
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

data class FaceFrameAnalysis(
    val faceDetected: Boolean = false,
    val isTooDark: Boolean = false,
    val meanLuma: Float = 0f,
    val confidence: Float = 0f,
    val signature: FloatArray? = null,
)

/**
 * Camera2 front-camera engine (API 24+, zero extra Gradle dependencies).
 * Uses repeating TEMPLATE_PREVIEW YUV_420_888 streams so Auto-Exposure always converges
 * (preventing dark/black snapshots), renders live camera previews in Compose,
 * runs on-device eye-aligned FaceDetector matching, and captures exposed Intruder Selfies.
 */
object AppLockCameraHelper {

    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun findFrontCameraId(context: Context): String? = runCatching {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        val ids = manager.cameraIdList
        for (id in ids) {
            val chars = manager.getCameraCharacteristics(id)
            if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT) {
                return id
            }
        }
        ids.firstOrNull()
    }.getOrNull()

    fun getSensorOrientation(context: Context, cameraId: String): Int = runCatching {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        manager?.getCameraCharacteristics(cameraId)?.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 270
    }.getOrDefault(270)

    /**
     * Converts a YUV_420_888 Image to an upright, naturally mirrored front-camera ARGB_8888 Bitmap,
     * paired with its mean frame luminance (0..255).
     */
    fun yuv420ToUprightBitmap(
        image: Image,
        sensorOrientation: Int,
        mirrorHorizontal: Boolean = true,
    ): Pair<Bitmap, Float>? = runCatching {
        val width = image.width
        val height = image.height
        val planes = image.planes
        if (planes.size < 3 || width <= 0 || height <= 0) return@runCatching null

        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        val uvRowStride = uPlane.rowStride
        val uvPixelStride = uPlane.pixelStride

        val yBytes = ByteArray(yBuf.remaining()).also { yBuf.get(it) }
        val uBytes = ByteArray(uBuf.remaining()).also { uBuf.get(it) }
        val vBytes = ByteArray(vBuf.remaining()).also { vBuf.get(it) }

        val argb = IntArray(width * height)
        var lumaSum = 0L

        for (y in 0 until height) {
            val yRowOffset = y * yRowStride
            val uvRowOffset = (y shr 1) * uvRowStride
            val rowOut = y * width
            for (x in 0 until width) {
                val yIdx = (yRowOffset + x * yPixelStride).coerceIn(0, yBytes.lastIndex)
                val uvIdx = (uvRowOffset + (x shr 1) * uvPixelStride)
                val uIdx = uvIdx.coerceIn(0, uBytes.lastIndex)
                val vIdx = uvIdx.coerceIn(0, vBytes.lastIndex)

                val yVal = yBytes[yIdx].toInt() and 0xFF
                val uVal = (uBytes[uIdx].toInt() and 0xFF) - 128
                val vVal = (vBytes[vIdx].toInt() and 0xFF) - 128
                lumaSum += yVal

                val r = (yVal + ((359 * vVal) shr 8)).coerceIn(0, 255)
                val g = (yVal - ((88 * uVal + 183 * vVal) shr 8)).coerceIn(0, 255)
                val b = (yVal + ((454 * uVal) shr 8)).coerceIn(0, 255)

                argb[rowOut + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        val meanLuma = lumaSum.toFloat() / (width * height).coerceAtLeast(1)
        val rawBmp = Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)
        val matrix = Matrix().apply {
            postRotate(sensorOrientation.toFloat())
            if (mirrorHorizontal) {
                // postScale applies around rotated center/origin cleanly after createBitmap transforms bounds
                postScale(-1f, 1f)
            }
        }
        val transformed = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
        if (transformed !== rawBmp) rawBmp.recycle()

        // Ensure even width because android.media.FaceDetector requires even widths.
        val finalBmp = if (transformed.width % 2 != 0 && transformed.width > 2) {
            val cropped = Bitmap.createBitmap(transformed, 0, 0, transformed.width - 1, transformed.height)
            if (cropped !== transformed) transformed.recycle()
            cropped
        } else {
            transformed
        }

        finalBmp to meanLuma
    }.getOrNull()

    /**
     * Detects a face on an upright bitmap using Android FaceDetector and computes an eye-aligned
     * 20x20 contrast-normalized luminance vector invariant to ambient exposure shifts.
     */
    fun analyzeFaceFrame(bitmap: Bitmap, meanLuma: Float): FaceFrameAnalysis {
        if (meanLuma < 18f) {
            return FaceFrameAnalysis(faceDetected = false, isTooDark = true, meanLuma = meanLuma)
        }
        val evenWidth = bitmap.width and 1.inv()
        if (evenWidth < 32 || bitmap.height < 32) {
            return FaceFrameAnalysis(faceDetected = false, isTooDark = false, meanLuma = meanLuma)
        }

        val rgb565 = Bitmap.createBitmap(evenWidth, bitmap.height, Bitmap.Config.RGB_565)
        try {
            val w = evenWidth
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

            // Gently brighten indoor low-light frames purely for FaceDetector reliability
            if (meanLuma < 85f) {
                val gain = (95f / meanLuma.coerceAtLeast(18f)).coerceIn(1f, 3.2f)
                for (i in pixels.indices) {
                    val p = pixels[i]
                    val r = (((p shr 16) and 0xFF) * gain).toInt().coerceIn(0, 255)
                    val g = (((p shr 8) and 0xFF) * gain).toInt().coerceIn(0, 255)
                    val b = ((p and 0xFF) * gain).toInt().coerceIn(0, 255)
                    pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            rgb565.setPixels(pixels, 0, w, 0, 0, w, h)

            val detector = FaceDetector(w, h, 1)
            val faces = arrayOfNulls<FaceDetector.Face>(1)
            val found = detector.findFaces(rgb565, faces)
            val face = if (found > 0) faces[0] else null
            if (face == null || face.confidence() < 0.30f || face.eyesDistance() < 12f) {
                return FaceFrameAnalysis(
                    faceDetected = false,
                    isTooDark = meanLuma < 26f,
                    meanLuma = meanLuma,
                )
            }

            val sig = extractEyeAlignedSignature(bitmap, face)
            return FaceFrameAnalysis(
                faceDetected = sig != null,
                isTooDark = false,
                meanLuma = meanLuma,
                confidence = face.confidence(),
                signature = sig,
            )
        } finally {
            rgb565.recycle()
        }
    }

    private fun extractEyeAlignedSignature(bitmap: Bitmap, face: FaceDetector.Face): FloatArray? {
        val mid = PointF()
        face.getMidPoint(mid)
        val eyesDist = face.eyesDistance().coerceAtLeast(14f)
        val cropSide = (eyesDist * 2.75f).toInt().coerceIn(28, minOf(bitmap.width, bitmap.height))
        val centerX = mid.x
        val centerY = mid.y + eyesDist * 0.30f
        val left = (centerX - cropSide / 2f).toInt().coerceIn(0, (bitmap.width - cropSide).coerceAtLeast(0))
        val top = (centerY - cropSide / 2f).toInt().coerceIn(0, (bitmap.height - cropSide).coerceAtLeast(0))
        val actualW = cropSide.coerceAtMost(bitmap.width - left)
        val actualH = cropSide.coerceAtMost(bitmap.height - top)
        if (actualW < 20 || actualH < 20) return null

        val cropped = Bitmap.createBitmap(bitmap, left, top, actualW, actualH)
        val grid = 20
        val scaled = Bitmap.createScaledBitmap(cropped, grid, grid, true)
        if (cropped !== bitmap) cropped.recycle()

        val vec = FloatArray(grid * grid)
        var minL = 255f
        var maxL = 0f
        var idx = 0
        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val p = scaled.getPixel(x, y)
                val luma = 0.299f * ((p shr 16) and 0xFF) +
                    0.587f * ((p shr 8) and 0xFF) +
                    0.114f * (p and 0xFF)
                vec[idx++] = luma
                if (luma < minL) minL = luma
                if (luma > maxL) maxL = luma
            }
        }
        if (scaled !== cropped && scaled !== bitmap) scaled.recycle()

        // Local contrast normalization before zero-mean L2 unit-norm
        val range = (maxL - minL).coerceAtLeast(8f)
        var mean = 0f
        for (i in vec.indices) {
            val stretched = (vec[i] - minL) / range
            vec[i] = stretched
            mean += stretched
        }
        mean /= vec.size.toFloat()

        var normSq = 0f
        for (i in vec.indices) {
            vec[i] -= mean
            normSq += vec[i] * vec[i]
        }
        val norm = sqrt(normSq.toDouble()).toFloat().coerceAtLeast(1e-4f)
        for (i in vec.indices) {
            vec[i] /= norm
        }
        return vec
    }

    fun compareSignatures(enrolledList: List<FloatArray>, candidate: FloatArray): Float {
        if (enrolledList.isEmpty() || candidate.isEmpty()) return 0f
        var best = -1f
        for (enrolled in enrolledList) {
            if (enrolled.size != candidate.size) continue
            var dot = 0f
            for (i in enrolled.indices) {
                dot += enrolled[i] * candidate[i]
            }
            if (dot > best) best = dot
        }
        return best.coerceIn(-1f, 1f)
    }

    /**
     * Continuous live front-camera preview session using Camera2 TEMPLATE_PREVIEW so Auto-Exposure
     * settles quickly and live frames render smoothly in Compose UI.
     */
    class LiveFaceCameraSession(
        private val context: Context,
        private val onError: (String) -> Unit = {},
        private val onFrame: (Bitmap, FaceFrameAnalysis) -> Unit,
    ) {
        private val mainHandler = Handler(Looper.getMainLooper())
        private val stopped = AtomicBoolean(false)
        private val processing = AtomicBoolean(false)
        private var lastDeliveredMs = 0L

        private var thread: HandlerThread? = null
        private var bgHandler: Handler? = null
        private var cameraDevice: CameraDevice? = null
        private var captureSession: CameraCaptureSession? = null
        private var imageReader: ImageReader? = null

        @Suppress("MissingPermission")
        fun start() {
            if (!hasCameraPermission(context)) {
                mainHandler.post { onError("Camera permission is required for Smart Face Unlock.") }
                return
            }
            val cameraId = findFrontCameraId(context)
            if (cameraId == null) {
                mainHandler.post { onError("No front camera found on this device.") }
                return
            }
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            if (manager == null) {
                mainHandler.post { onError("Camera service unavailable.") }
                return
            }

            stopped.set(false)
            val ht = HandlerThread("app_lock_live_face_${System.currentTimeMillis()}").apply { start() }
            thread = ht
            val handler = Handler(ht.looper)
            bgHandler = handler
            val sensorOrientation = getSensorOrientation(context, cameraId)

            runCatching {
                val reader = ImageReader.newInstance(320, 240, ImageFormat.YUV_420_888, 2)
                imageReader = reader
                reader.setOnImageAvailableListener({ ir ->
                    val img = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                    if (stopped.get()) {
                        img.close()
                        return@setOnImageAvailableListener
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastDeliveredMs < 75L || !processing.compareAndSet(false, true)) {
                        img.close()
                        return@setOnImageAvailableListener
                    }
                    lastDeliveredMs = now
                    try {
                        val pair = yuv420ToUprightBitmap(img, sensorOrientation, mirrorHorizontal = true)
                        if (pair != null && !stopped.get()) {
                            val (bmp, meanLuma) = pair
                            val analysis = analyzeFaceFrame(bmp, meanLuma)
                            if (!stopped.get()) {
                                mainHandler.post {
                                    if (!stopped.get()) {
                                        onFrame(bmp, analysis)
                                    }
                                }
                            }
                        }
                    } finally {
                        img.close()
                        processing.set(false)
                    }
                }, handler)

                manager.openCamera(
                    cameraId,
                    object : CameraDevice.StateCallback() {
                        override fun onOpened(camera: CameraDevice) {
                            if (stopped.get()) {
                                runCatching { camera.close() }
                                return
                            }
                            cameraDevice = camera
                            val surface: Surface = reader.surface
                            runCatching {
                                @Suppress("DEPRECATION")
                                camera.createCaptureSession(
                                    listOf(surface),
                                    object : CameraCaptureSession.StateCallback() {
                                        override fun onConfigured(session: CameraCaptureSession) {
                                            if (stopped.get()) {
                                                runCatching { session.close() }
                                                return
                                            }
                                            captureSession = session
                                            runCatching {
                                                val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                                    addTarget(surface)
                                                    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                                    set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                                                    set(
                                                        CaptureRequest.CONTROL_AF_MODE,
                                                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                                                    )
                                                }
                                                session.setRepeatingRequest(req.build(), null, handler)
                                            }.onFailure {
                                                mainHandler.post { onError("Could not start front camera preview.") }
                                            }
                                        }

                                        override fun onConfigureFailed(session: CameraCaptureSession) {
                                            mainHandler.post { onError("Failed to configure front camera session.") }
                                        }
                                    },
                                    handler,
                                )
                            }.onFailure {
                                mainHandler.post { onError("Could not create camera preview session.") }
                            }
                        }

                        override fun onDisconnected(camera: CameraDevice) {
                            stop()
                        }

                        override fun onError(camera: CameraDevice, error: Int) {
                            stop()
                            mainHandler.post { onError("Front camera error ($error).") }
                        }
                    },
                    handler,
                )
            }.onFailure {
                stop()
                mainHandler.post { onError("Could not open front camera.") }
            }
        }

        fun stop() {
            if (!stopped.compareAndSet(false, true)) return
            runCatching { captureSession?.stopRepeating() }
            runCatching { captureSession?.close() }
            captureSession = null
            runCatching { cameraDevice?.close() }
            cameraDevice = null
            runCatching { imageReader?.close() }
            imageReader = null
            runCatching { thread?.quitSafely() }
            thread = null
            bgHandler = null
        }
    }

    /**
     * Captures a properly exposed front-camera photo using repeating TEMPLATE_PREVIEW warmup frames
     * (skipping initial unexposed dark frames) so Intruder Selfies are bright and crisp.
     */
    @Suppress("MissingPermission")
    fun captureSingleFrontPhoto(
        context: Context,
        saveToIntruders: Boolean,
        onResult: (Bitmap?, File?) -> Unit,
    ) {
        if (!hasCameraPermission(context)) {
            onResult(null, null)
            return
        }
        val cameraId = findFrontCameraId(context)
        if (cameraId == null) {
            onResult(null, null)
            return
        }
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (manager == null) {
            onResult(null, null)
            return
        }

        val thread = HandlerThread("app_lock_intruder_cam_${System.currentTimeMillis()}").apply { start() }
        val handler = Handler(thread.looper)
        val finished = AtomicBoolean(false)
        var cameraDevice: CameraDevice? = null
        var captureSession: CameraCaptureSession? = null
        var reader: ImageReader? = null
        var bestBmp: Bitmap? = null
        var bestLuma = -1f
        var frameCount = 0

        fun cleanup() {
            runCatching { captureSession?.stopRepeating() }
            runCatching { captureSession?.close() }
            runCatching { cameraDevice?.close() }
            runCatching { reader?.close() }
            runCatching { thread.quitSafely() }
        }

        fun deliver(bitmap: Bitmap?, file: File?) {
            if (!finished.compareAndSet(false, true)) return
            cleanup()
            onResult(bitmap, file)
        }

        fun finalizeWithBitmap(chosen: Bitmap?) {
            if (chosen == null) {
                deliver(null, null)
                return
            }
            var savedFile: File? = null
            if (saveToIntruders) {
                runCatching {
                    val dir = AppLockPrefs.intrudersDir(context)
                    val f = File(dir, "intruder_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(f).use { fos ->
                        chosen.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                    }
                    savedFile = f
                    AppLockPrefs.incrementUnreadIntruderCount(context)
                }
            }
            deliver(chosen, savedFile)
        }

        // Safety timeout so background capture always resolves with best warmed frame
        handler.postDelayed({ finalizeWithBitmap(bestBmp) }, 2_400L)

        runCatching {
            val sensorOrientation = getSensorOrientation(context, cameraId)
            reader = ImageReader.newInstance(640, 480, ImageFormat.YUV_420_888, 2)
            reader?.setOnImageAvailableListener({ ir ->
                val img = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    if (finished.get()) return@setOnImageAvailableListener
                    frameCount += 1
                    val pair = yuv420ToUprightBitmap(img, sensorOrientation, mirrorHorizontal = true) ?: return@setOnImageAvailableListener
                    val (bmp, meanLuma) = pair
                    if (meanLuma > bestLuma) {
                        val prev = bestBmp
                        bestBmp = bmp
                        bestLuma = meanLuma
                        if (prev != null && prev !== bmp) prev.recycle()
                    } else {
                        bmp.recycle()
                    }
                    // Allow at least 6 preview frames (~350-500ms) for Auto-Exposure to brighten
                    if (frameCount >= 6 && (bestLuma >= 26f || frameCount >= 12)) {
                        val chosen = bestBmp
                        bestBmp = null
                        finalizeWithBitmap(chosen)
                    }
                } finally {
                    img.close()
                }
            }, handler)

            manager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        if (finished.get()) {
                            runCatching { camera.close() }
                            return
                        }
                        cameraDevice = camera
                        val targetSurface: Surface = reader?.surface ?: run {
                            deliver(null, null)
                            return
                        }
                        runCatching {
                            @Suppress("DEPRECATION")
                            camera.createCaptureSession(
                                listOf(targetSurface),
                                object : CameraCaptureSession.StateCallback() {
                                    override fun onConfigured(session: CameraCaptureSession) {
                                        if (finished.get()) {
                                            runCatching { session.close() }
                                            return
                                        }
                                        captureSession = session
                                        runCatching {
                                            val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                                addTarget(targetSurface)
                                                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                                            }
                                            session.setRepeatingRequest(req.build(), null, handler)
                                        }.onFailure { deliver(null, null) }
                                    }

                                    override fun onConfigureFailed(session: CameraCaptureSession) {
                                        deliver(null, null)
                                    }
                                },
                                handler,
                            )
                        }.onFailure { deliver(null, null) }
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        deliver(null, null)
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        deliver(null, null)
                    }
                },
                handler,
            )
        }.onFailure {
            deliver(null, null)
        }
    }
}
