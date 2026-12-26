package com.example.claw

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.OpenableColumns
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.util.PermissionHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class SmileClawDownloadService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var activeVariant: SmileClawModelVariant? = null
    private var userPaused: Boolean = false
    private var waitingForNetwork: Boolean = false

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    override fun onCreate() {
        super.onCreate()
        SmileClawNotificationHelper.ensureChannels(this)
        registerNetworkMonitor()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val modelId = intent.getStringExtra(EXTRA_MODEL_ID) ?: SmileClawPrefs.DEFAULT_MODEL_ID
                val variant = LFM3_DEFAULT_CATALOG.firstOrNull { it.id == modelId } ?: return START_NOT_STICKY
                activeVariant = variant
                userPaused = false
                waitingForNetwork = false
                startForegroundWithNotification(variant, 0L, variant.approxSizeBytes, paused = false, waiting = false)
                launchDownload(variant)
            }

            ACTION_PAUSE -> {
                userPaused = true
                waitingForNetwork = false
                downloadJob?.cancel()
                val variant = activeVariant
                if (variant != null) {
                    val partLen = variant.resolvePartFile(this).takeIf { it.exists() }?.length() ?: 0L
                    val total = variant.approxSizeBytes
                    _state.value = ModelDownloadState.Paused(
                        modelId = variant.id,
                        fileName = variant.fileName,
                        bytesDownloaded = partLen,
                        totalBytes = total,
                        waitingForNetwork = false,
                        reason = "Paused by user",
                    )
                    updateNotification(variant.fileName, partLen, total, paused = true, waiting = false)
                }
                stopForegroundCompat(removeNotification = false)
            }

            ACTION_RESUME -> {
                val variant = activeVariant ?: LFM3_DEFAULT_CATALOG.firstOrNull {
                    it.id == (intent.getStringExtra(EXTRA_MODEL_ID) ?: "")
                }
                if (variant != null) {
                    activeVariant = variant
                    userPaused = false
                    waitingForNetwork = false
                    val partLen = variant.resolvePartFile(this).takeIf { it.exists() }?.length() ?: 0L
                    startForegroundWithNotification(variant, partLen, variant.approxSizeBytes, paused = false, waiting = false)
                    launchDownload(variant)
                }
            }

            ACTION_CANCEL -> {
                userPaused = false
                waitingForNetwork = false
                downloadJob?.cancel()
                activeVariant?.let { variant ->
                    runCatching { variant.resolvePartFile(this).delete() }
                }
                activeVariant = null
                _state.value = ModelDownloadState.Idle
                stopForegroundCompat(removeNotification = true)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithNotification(
        variant: SmileClawModelVariant,
        downloadedBytes: Long,
        totalBytes: Long,
        paused: Boolean,
        waiting: Boolean,
    ) {
        val notification = SmileClawNotificationHelper.buildDownloadProgressNotification(
            context = this,
            fileName = variant.fileName,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            paused = paused,
            waitingForNetwork = waiting,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                SmileClawNotificationHelper.DOWNLOAD_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(SmileClawNotificationHelper.DOWNLOAD_NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(
        fileName: String,
        downloadedBytes: Long,
        totalBytes: Long,
        paused: Boolean,
        waiting: Boolean,
    ) {
        if (!PermissionHelper.hasNotificationsPermission(this)) return
        val notification = SmileClawNotificationHelper.buildDownloadProgressNotification(
            context = this,
            fileName = fileName,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            paused = paused,
            waitingForNetwork = waiting,
        )
        NotificationManagerCompat.from(this)
            .notify(SmileClawNotificationHelper.DOWNLOAD_NOTIFICATION_ID, notification)
    }

    private fun launchDownload(variant: SmileClawModelVariant) {
        downloadJob?.cancel()
        downloadJob = serviceScope.launch {
            val modelsDir = File(filesDir, MODELS_DIR_NAME).apply { mkdirs() }
            val targetFile = File(modelsDir, variant.fileName)
            val partFile = File(modelsDir, "${variant.fileName}.part")

            if (isValidCompleteModelFile(targetFile, variant)) {
                _state.value = ModelDownloadState.Completed(
                    modelId = variant.id,
                    fileName = variant.fileName,
                    filePath = targetFile.absolutePath,
                    totalBytes = targetFile.length(),
                )
                stopForegroundCompat(removeNotification = true)
                stopSelf()
                return@launch
            } else if (targetFile.exists()) {
                // Clean up any partial or corrupt final file left from an interrupted run
                runCatching { targetFile.delete() }
            }

            try {
                var existingBytes = if (partFile.exists()) partFile.length() else 0L
                val requestBuilder = Request.Builder()
                    .url(variant.downloadUrl)
                    .header("User-Agent", "Smilesleep-SmileClaw/1.0 (Android)")
                    .header("Accept-Encoding", "identity")
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (response.code == 416) {
                        // Partial file might already be complete or mismatched
                        runCatching { partFile.delete() }
                        existingBytes = 0L
                        throw IOException("Range mismatch; retrying download cleanly")
                    }

                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}: ${response.message}")
                    }

                    val body = response.body ?: throw IOException("Empty download response")
                    val isResumed = response.code == 206
                    if (!isResumed && existingBytes > 0L) {
                        // Server ignored Range header; reset partial file cleanly
                        runCatching { partFile.delete() }
                        existingBytes = 0L
                    }

                    val responseContentLength = body.contentLength()
                    val serverTotalBytes = resolveServerTotalBytes(
                        contentRange = response.header("Content-Range"),
                        contentLength = responseContentLength,
                        existingBytes = existingBytes,
                    )
                    val totalBytes = serverTotalBytes ?: variant.approxSizeBytes
                    var downloadedBytes = existingBytes
                    var lastReportTime = System.currentTimeMillis()
                    var lastReportBytes = downloadedBytes
                    var lastSpeed = 0L

                    _state.value = ModelDownloadState.Downloading(
                        modelId = variant.id,
                        fileName = variant.fileName,
                        bytesDownloaded = downloadedBytes,
                        totalBytes = totalBytes,
                        bytesPerSec = 0L,
                    )

                    val buffer = ByteArray(64 * 1024)
                    body.byteStream().use { input ->
                        FileOutputStream(partFile, isResumed).use { output ->
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read

                                val now = System.currentTimeMillis()
                                val elapsed = now - lastReportTime
                                if (elapsed >= 300L) {
                                    lastSpeed = (((downloadedBytes - lastReportBytes) * 1000L) / elapsed.coerceAtLeast(1L)).coerceAtLeast(0L)
                                    lastReportTime = now
                                    lastReportBytes = downloadedBytes
                                    _state.value = ModelDownloadState.Downloading(
                                        modelId = variant.id,
                                        fileName = variant.fileName,
                                        bytesDownloaded = downloadedBytes,
                                        totalBytes = totalBytes,
                                        bytesPerSec = lastSpeed,
                                    )
                                    updateNotification(
                                        fileName = variant.fileName,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes,
                                        paused = false,
                                        waiting = false,
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!isActive) return@use

                    // Verify stream did not hit premature EOF before expected size
                    if (serverTotalBytes != null && downloadedBytes < serverTotalBytes) {
                        throw IOException("Connection ended early ($downloadedBytes / $serverTotalBytes bytes)")
                    }

                    if (!isValidGgufHeader(partFile) || partFile.length() < 1024L * 1024L) {
                        runCatching { partFile.delete() }
                        throw IOException("Downloaded file is not a valid GGUF model archive")
                    }

                    if (targetFile.exists()) {
                        targetFile.delete()
                    }
                    val renamed = partFile.renameTo(targetFile)
                    if (!renamed) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }

                    val finalSize = targetFile.length()
                    _state.value = ModelDownloadState.Completed(
                        modelId = variant.id,
                        fileName = variant.fileName,
                        filePath = targetFile.absolutePath,
                        totalBytes = finalSize,
                    )
                    SmileClawNotificationHelper.notifyDownloadComplete(
                        context = this@SmileClawDownloadService,
                        fileName = variant.fileName,
                        totalBytes = finalSize,
                    )
                    stopForegroundCompat(removeNotification = true)
                    stopSelf()
                }
            } catch (_: CancellationException) {
                // Handled by ACTION_PAUSE or ACTION_CANCEL
            } catch (err: Throwable) {
                val partLen = if (partFile.exists()) partFile.length() else 0L
                if (!hasNetworkConnectivity() || err is IOException) {
                    waitingForNetwork = true
                    _state.value = ModelDownloadState.Paused(
                        modelId = variant.id,
                        fileName = variant.fileName,
                        bytesDownloaded = partLen,
                        totalBytes = variant.approxSizeBytes,
                        waitingForNetwork = true,
                        reason = err.message ?: "Connection interrupted. Waiting for network...",
                    )
                    updateNotification(
                        fileName = variant.fileName,
                        downloadedBytes = partLen,
                        totalBytes = variant.approxSizeBytes,
                        paused = true,
                        waiting = true,
                    )
                } else {
                    _state.value = ModelDownloadState.Error(
                        modelId = variant.id,
                        fileName = variant.fileName,
                        message = err.message ?: "Download failed",
                    )
                    stopForegroundCompat(removeNotification = true)
                    stopSelf()
                }
            }
        }
    }

    private fun resolveServerTotalBytes(
        contentRange: String?,
        contentLength: Long,
        existingBytes: Long,
    ): Long? {
        if (!contentRange.isNullOrBlank()) {
            val slashIdx = contentRange.lastIndexOf('/')
            if (slashIdx != -1) {
                val parsedTotal = contentRange.substring(slashIdx + 1).trim().toLongOrNull()
                if (parsedTotal != null && parsedTotal > 0L) return parsedTotal
            }
        }
        if (contentLength > 0L) return existingBytes + contentLength
        return null
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val variant = activeVariant ?: return
                if (!userPaused && waitingForNetwork && downloadJob?.isActive != true) {
                    waitingForNetwork = false
                    val partLen = variant.resolvePartFile(this@SmileClawDownloadService)
                        .takeIf { it.exists() }?.length() ?: 0L
                    startForegroundWithNotification(
                        variant = variant,
                        downloadedBytes = partLen,
                        totalBytes = variant.approxSizeBytes,
                        paused = false,
                        waiting = false,
                    )
                    launchDownload(variant)
                }
            }
        }
        networkCallback = callback
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(request, callback) }
    }

    private fun hasNetworkConnectivity(): Boolean {
        val cm = connectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun stopForegroundCompat(removeNotification: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(removeNotification)
        }
    }

    override fun onDestroy() {
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        downloadJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.claw.download.START"
        const val ACTION_PAUSE = "com.example.claw.download.PAUSE"
        const val ACTION_RESUME = "com.example.claw.download.RESUME"
        const val ACTION_CANCEL = "com.example.claw.download.CANCEL"
        const val EXTRA_MODEL_ID = "extra_model_id"

        private val _state = MutableStateFlow<ModelDownloadState>(ModelDownloadState.Idle)
        val state: StateFlow<ModelDownloadState> = _state.asStateFlow()

        fun startDownload(context: Context, variant: SmileClawModelVariant) {
            val intent = Intent(context, SmileClawDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MODEL_ID, variant.id)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pauseDownload(context: Context) {
            val intent = Intent(context, SmileClawDownloadService::class.java).apply {
                action = ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun resumeDownload(context: Context, modelId: String? = null) {
            val intent = Intent(context, SmileClawDownloadService::class.java).apply {
                action = ACTION_RESUME
                if (!modelId.isNullOrBlank()) {
                    putExtra(EXTRA_MODEL_ID, modelId)
                }
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelDownload(context: Context) {
            val intent = Intent(context, SmileClawDownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
            context.startService(intent)
        }

        fun resetCompletedOrError() {
            if (_state.value is ModelDownloadState.Completed || _state.value is ModelDownloadState.Error) {
                _state.value = ModelDownloadState.Idle
            }
        }

        fun isValidCompleteModelFile(file: File, variant: SmileClawModelVariant? = null): Boolean {
            if (!isValidGgufHeader(file)) return false
            val minExpected = if (variant != null && !variant.isImported && variant.approxSizeBytes > 50_000_000L) {
                (variant.approxSizeBytes * 0.75).toLong()
            } else {
                1024L * 1024L
            }
            return file.length() >= minExpected
        }

        fun isValidGgufHeader(file: File): Boolean {
            if (!file.exists() || file.length() < 16L) return false
            return runCatching {
                file.inputStream().use { input ->
                    val magic = ByteArray(4)
                    if (input.read(magic) < 4) return false
                    magic[0] == 0x47.toByte() && // 'G'
                        magic[1] == 0x47.toByte() && // 'G'
                        magic[2] == 0x55.toByte() && // 'U'
                        magic[3] == 0x46.toByte() // 'F'
                }
            }.getOrDefault(false)
        }

        fun importGgufFromUri(context: Context, uri: Uri): Result<ImportedGgufModel> {
            return runCatching {
                val resolver = context.contentResolver
                val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
                    ?.trim()
                    ?.ifBlank { "imported_model.gguf" }
                    ?: "imported_model.gguf"

                val normalizedName = if (displayName.endsWith(".gguf", ignoreCase = true)) {
                    displayName
                } else {
                    "$displayName.gguf"
                }

                val modelsDir = File(context.filesDir, MODELS_DIR_NAME).apply { mkdirs() }
                val destFile = File(modelsDir, normalizedName)

                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile, false).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                } ?: throw IOException("Could not open selected file")

                if (!isValidGgufHeader(destFile)) {
                    destFile.delete()
                    throw IllegalArgumentException("Selected file is not a valid GGUF model")
                }

                ImportedGgufModel(
                    id = "imported_${normalizedName}",
                    fileName = normalizedName,
                    filePath = destFile.absolutePath,
                    sizeBytes = destFile.length(),
                )
            }
        }
    }
}
