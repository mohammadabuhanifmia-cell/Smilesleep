package com.example.smartcontrols

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sqrt

/**
 * Lightweight Camera2 front-camera helper (API 24+, zero extra Gradle dependencies).
 * Supports:
 * 1. Silent headless Intruder Selfie capture to internal storage.
 * 2. On-device 16x16 normalized grayscale signature vector extraction for Smart Face Unlock.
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

    fun extractFaceSignature(bitmap: Bitmap): FloatArray {
        val size = 16
        val side = minOf(bitmap.width, bitmap.height)
        val cropSize = (side * 0.68f).toInt().coerceAtLeast(16)
        val startX = ((bitmap.width - cropSize) / 2).coerceAtLeast(0)
        val startY = ((bitmap.height - cropSize) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(bitmap, startX, startY, cropSize, cropSize)
        val scaled = Bitmap.createScaledBitmap(cropped, size, size, true)

        val vec = FloatArray(size * size)
        var mean = 0f
        var idx = 0
        for (y in 0 until size) {
            for (x in 0 until size) {
                val pixel = scaled.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                vec[idx++] = luma
                mean += luma
            }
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

        if (cropped !== bitmap) cropped.recycle()
        if (scaled !== cropped && scaled !== bitmap) scaled.recycle()
        return vec
    }

    fun compareSignatures(enrolled: FloatArray, candidate: FloatArray): Float {
        if (enrolled.size != candidate.size || enrolled.isEmpty()) return 0f
        var dot = 0f
        for (i in enrolled.indices) {
            dot += enrolled[i] * candidate[i]
        }
        return dot.coerceIn(-1f, 1f)
    }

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

        val thread = HandlerThread("app_lock_cam_${System.currentTimeMillis()}").apply { start() }
        val handler = Handler(thread.looper)
        var finished = false
        var cameraDevice: CameraDevice? = null
        var reader: ImageReader? = null

        fun cleanup() {
            runCatching { cameraDevice?.close() }
            runCatching { reader?.close() }
            runCatching { thread.quitSafely() }
        }

        fun deliver(bitmap: Bitmap?, file: File?) {
            if (finished) return
            finished = true
            cleanup()
            onResult(bitmap, file)
        }

        // Safety timeout so UI never hangs on slow/absent camera hardware
        handler.postDelayed({ deliver(null, null) }, 6_000L)

        runCatching {
            val sensorOrientation = runCatching {
                manager.getCameraCharacteristics(cameraId).get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 270
            }.getOrDefault(270)

            reader = ImageReader.newInstance(640, 480, ImageFormat.JPEG, 2)
            reader?.setOnImageAvailableListener({ ir ->
                val img = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    val buf = img.planes[0].buffer
                    val bytes = ByteArray(buf.remaining())
                    buf.get(bytes)
                    val rawBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    val rotated = if (rawBmp != null) {
                        val m = Matrix().apply {
                            postRotate(sensorOrientation.toFloat())
                            // Mirror front camera so selfies look natural
                            postScale(-1f, 1f)
                        }
                        val out = Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
                        if (out !== rawBmp) rawBmp.recycle()
                        out
                    } else null

                    var savedFile: File? = null
                    if (saveToIntruders && rotated != null) {
                        runCatching {
                            val dir = AppLockPrefs.intrudersDir(context)
                            val f = File(dir, "intruder_${System.currentTimeMillis()}.jpg")
                            FileOutputStream(f).use { fos ->
                                rotated.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                            }
                            savedFile = f
                        }
                    }
                    deliver(rotated, savedFile)
                } finally {
                    img.close()
                }
            }, handler)

            manager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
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
                                        runCatching {
                                            val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                                addTarget(targetSurface)
                                                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                                                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                                            }
                                            // Slight delay gives AE a moment to settle without flash
                                            handler.postDelayed({
                                                runCatching {
                                                    session.capture(req.build(), null, handler)
                                                }.onFailure { deliver(null, null) }
                                            }, 220L)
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
