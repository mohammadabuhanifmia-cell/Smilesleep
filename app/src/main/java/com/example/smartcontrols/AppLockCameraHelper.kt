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
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class FaceFrameAnalysis(
    val faceDetected: Boolean = false,
    val isTooDark: Boolean = false,
    val needsFillLight: Boolean = false,
    val meanLuma: Float = 0f,
    val confidence: Float = 0f,
    val signature: FloatArray? = null,
    val shiftedSignatures: List<FloatArray> = emptyList(),
)

/**
 * Fast, lighting-resilient Camera2 front-camera engine (API 24+, zero extra dependencies).
 *
 * Key accuracy & speed upgrades:
 * - Adaptive gamma + gain brightening applied to BOTH FaceDetector input AND descriptor extraction.
 * - Flags `needsFillLight` whenever ambient luma < 68 so the UI automatically illuminates a white
 *   screen Fill-Light ring around the camera/edge to brighten the user's face in dark rooms.
 * - Combines side-light-balanced 16x16 facial luminance with 12x12 gradient structure (eyes, nose,
 *   mouth geometry) so recognition succeeds rapidly even under shifting indoor/backlight lighting.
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
     * Detects a face on an upright bitmap using Android FaceDetector with adaptive low-light gamma
     * lift (for BOTH detection & signature extraction) and builds a lighting-invariant descriptor.
     */
    fun analyzeFaceFrame(bitmap: Bitmap, meanLuma: Float): FaceFrameAnalysis {
        val needsFill = meanLuma < 68f
        if (meanLuma < 10f) {
            return FaceFrameAnalysis(
                faceDetected = false,
                isTooDark = true,
                needsFillLight = true,
                meanLuma = meanLuma,
            )
        }
        val evenWidth = bitmap.width and 1.inv()
        if (evenWidth < 32 || bitmap.height < 32) {
            return FaceFrameAnalysis(
                faceDetected = false,
                isTooDark = false,
                needsFillLight = needsFill,
                meanLuma = meanLuma,
            )
        }

        val w = evenWidth
        val h = bitmap.height
        val enhanced = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val rgb565 = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        try {
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

            // Apply adaptive gamma + gain lift whenever lighting is below bright daylight
            if (meanLuma < 118f) {
                val gamma = when {
                    meanLuma < 32f -> 0.50
                    meanLuma < 60f -> 0.62
                    meanLuma < 90f -> 0.76
                    else -> 0.88
                }
                val gain = (112f / meanLuma.coerceAtLeast(16f)).coerceIn(1.0f, 3.0f)
                val lut = IntArray(256) { v ->
                    val lifted = ((v / 255.0).pow(gamma) * 255.0 * (0.65 + 0.35 * gain)).toInt()
                    lifted.coerceIn(0, 255)
                }
                for (i in pixels.indices) {
                    val p = pixels[i]
                    val r = lut[(p shr 16) and 0xFF]
                    val g = lut[(p shr 8) and 0xFF]
                    val b = lut[p and 0xFF]
                    pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            enhanced.setPixels(pixels, 0, w, 0, 0, w, h)
            rgb565.setPixels(pixels, 0, w, 0, 0, w, h)

            val detector = FaceDetector(w, h, 1)
            val faces = arrayOfNulls<FaceDetector.Face>(1)
            val found = detector.findFaces(rgb565, faces)
            val face = if (found > 0) faces[0] else null
            if (face == null || face.confidence() < 0.24f || face.eyesDistance() < 10f) {
                return FaceFrameAnalysis(
                    faceDetected = false,
                    isTooDark = meanLuma < 24f,
                    needsFillLight = needsFill || meanLuma < 82f,
                    meanLuma = meanLuma,
                )
            }

            // Compute main descriptor + tiny alignment-shifted variants for instant matching
            val mid = PointF()
            face.getMidPoint(mid)
            val eyesDist = face.eyesDistance().coerceAtLeast(12f)
            val primarySig = extractDescriptor(enhanced, mid.x, mid.y, eyesDist)
                ?: return FaceFrameAnalysis(
                    faceDetected = false,
                    isTooDark = meanLuma < 22f,
                    needsFillLight = needsFill,
                    meanLuma = meanLuma,
                )

            val shiftPx = (eyesDist * 0.08f).coerceAtLeast(2f)
            val shifted = buildList {
                add(primarySig)
                extractDescriptor(enhanced, mid.x - shiftPx, mid.y, eyesDist)?.let(::add)
                extractDescriptor(enhanced, mid.x + shiftPx, mid.y, eyesDist)?.let(::add)
                extractDescriptor(enhanced, mid.x, mid.y - shiftPx * 0.7f, eyesDist)?.let(::add)
                extractDescriptor(enhanced, mid.x, mid.y + shiftPx * 0.7f, eyesDist)?.let(::add)
            }

            return FaceFrameAnalysis(
                faceDetected = true,
                isTooDark = false,
                needsFillLight = needsFill,
                meanLuma = meanLuma,
                confidence = face.confidence(),
                signature = primarySig,
                shiftedSignatures = shifted,
            )
        } finally {
            enhanced.recycle()
            rgb565.recycle()
        }
    }

    /**
     * Extracts a 400-dim hybrid descriptor compatible with existing saved template storage:
     * - 16x16 (=256) side-light-balanced local-contrast facial luminance
     * - 12x12 (=144) horizontal + vertical gradient magnitude (structure / geometry)
     */
    private fun extractDescriptor(
        bitmap: Bitmap,
        centerX: Float,
        eyeMidY: Float,
        eyesDist: Float,
    ): FloatArray? {
        val cropSide = (eyesDist * 2.70f).toInt().coerceIn(28, minOf(bitmap.width, bitmap.height))
        val targetY = eyeMidY + eyesDist * 0.30f
        val left = (centerX - cropSide / 2f).toInt().coerceIn(0, (bitmap.width - cropSide).coerceAtLeast(0))
        val top = (targetY - cropSide / 2f).toInt().coerceIn(0, (bitmap.height - cropSide).coerceAtLeast(0))
        val actualW = cropSide.coerceAtMost(bitmap.width - left)
        val actualH = cropSide.coerceAtMost(bitmap.height - top)
        if (actualW < 20 || actualH < 20) return null

        val cropped = Bitmap.createBitmap(bitmap, left, top, actualW, actualH)
        val lGrid = 16
        val gGrid = 12
        val scaledL = Bitmap.createScaledBitmap(cropped, lGrid, lGrid, true)
        val scaledG = Bitmap.createScaledBitmap(cropped, gGrid + 2, gGrid + 2, true)
        if (cropped !== bitmap) cropped.recycle()

        try {
            // 1) Side-light-balanced 16x16 luminance (256 dims)
            val lumaPart = FloatArray(lGrid * lGrid)
            var minL = 255f
            var maxL = 0f
            var idx = 0
            for (y in 0 until lGrid) {
                for (x in 0 until lGrid) {
                    val p = scaledL.getPixel(x, y)
                    val l = 0.299f * ((p shr 16) and 0xFF) +
                        0.587f * ((p shr 8) and 0xFF) +
                        0.114f * (p and 0xFF)
                    lumaPart[idx++] = l
                    if (l < minL) minL = l
                    if (l > maxL) maxL = l
                }
            }
            // Remove linear left-to-right shading drift (handles side windows / lamp lighting!)
            var leftSum = 0f
            var rightSum = 0f
            val half = lGrid / 2
            for (y in 0 until lGrid) {
                for (x in 0 until half) leftSum += lumaPart[y * lGrid + x]
                for (x in half until lGrid) rightSum += lumaPart[y * lGrid + x]
            }
            val driftSlope = ((rightSum - leftSum) / (lGrid * half).toFloat()) / lGrid.toFloat()
            val range = (maxL - minL).coerceAtLeast(10f)
            var lMean = 0f
            for (y in 0 until lGrid) {
                for (x in 0 until lGrid) {
                    val pos = y * lGrid + x
                    val balanced = (lumaPart[pos] - driftSlope * (x - lGrid / 2f) - minL) / range
                    lumaPart[pos] = balanced
                    lMean += balanced
                }
            }
            lMean /= lumaPart.size.toFloat()
            var lNormSq = 0f
            for (i in lumaPart.indices) {
                lumaPart[i] -= lMean
                lNormSq += lumaPart[i] * lumaPart[i]
            }
            val lNorm = sqrt(lNormSq.toDouble()).toFloat().coerceAtLeast(1e-4f)
            for (i in lumaPart.indices) lumaPart[i] /= lNorm

            // 2) Gradient structure magnitude 12x12 (144 dims) — highly invariant to brightness
            val gw = gGrid + 2
            val gray = FloatArray(gw * gw)
            for (y in 0 until gw) {
                for (x in 0 until gw) {
                    val p = scaledG.getPixel(x, y)
                    gray[y * gw + x] = 0.299f * ((p shr 16) and 0xFF) +
                        0.587f * ((p shr 8) and 0xFF) +
                        0.114f * (p and 0xFF)
                }
            }
            val gradPart = FloatArray(gGrid * gGrid)
            var gMean = 0f
            var gIdx = 0
            for (y in 1..gGrid) {
                for (x in 1..gGrid) {
                    val gx = abs(gray[y * gw + (x + 1)] - gray[y * gw + (x - 1)])
                    val gy = abs(gray[(y + 1) * gw + x] - gray[(y - 1) * gw + x])
                    val mag = sqrt((gx * gx + gy * gy).toDouble()).toFloat()
                    gradPart[gIdx++] = mag
                    gMean += mag
                }
            }
            gMean /= gradPart.size.toFloat()
            var gNormSq = 0f
            for (i in gradPart.indices) {
                gradPart[i] -= gMean
                gNormSq += gradPart[i] * gradPart[i]
            }
            val gNorm = sqrt(gNormSq.toDouble()).toFloat().coerceAtLeast(1e-4f)
            for (i in gradPart.indices) gradPart[i] /= gNorm

            // Combine with balanced weighting (60% geometry gradient, 40% balanced luminance) -> 400 dims
            val combined = FloatArray(lumaPart.size + gradPart.size)
            val wL = sqrt(0.45f)
            val wG = sqrt(0.55f)
            for (i in lumaPart.indices) combined[i] = lumaPart[i] * wL
            for (i in gradPart.indices) combined[lumaPart.size + i] = gradPart[i] * wG
            return combined
        } finally {
            scaledL.recycle()
            scaledG.recycle()
        }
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

    fun compareAnyShifted(enrolledList: List<FloatArray>, candidates: List<FloatArray>): Float {
        var best = -1f
        for (cand in candidates) {
            val score = compareSignatures(enrolledList, cand)
            if (score > best) best = score
        }
        return best
    }

    /**
     * Continuous live front-camera preview session using Camera2 TEMPLATE_PREVIEW so Auto-Exposure
     * converges quickly, live frames render smoothly in Compose UI, and dark frames trigger Fill-Light.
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
                val reader = ImageReader.newInstance(480, 360, ImageFormat.YUV_420_888, 2)
                imageReader = reader
                reader.setOnImageAvailableListener({ ir ->
                    val img = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                    if (stopped.get()) {
                        img.close()
                        return@setOnImageAvailableListener
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastDeliveredMs < 55L || !processing.compareAndSet(false, true)) {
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
                                                    set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, 1)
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
     * (ONLY called on wrong PIN / Pattern / Password attempts — never on face detection failures!).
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
