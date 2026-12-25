package com.example.update

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.SmilesleepApplication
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
import java.util.concurrent.TimeUnit

/**
 * Resilient foreground download service that keeps downloading Smilesleep APK updates
 * even if the user minimizes or closes the app. Verifies APK integrity before marking ready.
 */
class AppUpdateDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                downloadJob?.cancel()
                downloadJob = null
                _state.value = UpdateDownloadState.Idle
                AppUpdateNotificationHelper.cancelDownloadNotification(this)
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val apkUrl = intent.getStringExtra(EXTRA_APK_URL).orEmpty()
                val versionName = intent.getStringExtra(EXTRA_VERSION_NAME).orEmpty()
                val releaseTag = intent.getStringExtra(EXTRA_RELEASE_TAG).orEmpty().ifBlank { versionName }
                val versionCode = intent.getIntExtra(EXTRA_VERSION_CODE, 0)
                val expectedSize = intent.getLongExtra(EXTRA_EXPECTED_SIZE, 0L)

                if (!ReleaseTextSanitizer.isSafePublicHttpsUrl(apkUrl)) {
                    _state.value = UpdateDownloadState.Failed(
                        errorMessage = "Invalid update link.",
                        versionName = versionName,
                        versionCode = versionCode,
                        releaseTag = releaseTag,
                        apkUrl = apkUrl,
                    )
                    stopSelf()
                    return START_NOT_STICKY
                }

                val versionLabel = VersionHelper.formatDisplayVersion(releaseTag, versionCode)
                val initialNotif = AppUpdateNotificationHelper.buildDownloadProgressNotification(
                    context = this,
                    versionLabel = versionLabel,
                    progressPct = 0,
                    downloadedBytes = 0L,
                    totalBytes = expectedSize,
                    speedBytesPerSec = 0L,
                )
                startForegroundCompat(initialNotif)

                downloadJob?.cancel()
                downloadJob = scope.launch {
                    runDownload(
                        apkUrl = apkUrl,
                        versionName = versionName,
                        releaseTag = releaseTag,
                        versionCode = versionCode,
                        expectedSizeBytes = expectedSize,
                    )
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun runDownload(
        apkUrl: String,
        versionName: String,
        releaseTag: String,
        versionCode: Int,
        expectedSizeBytes: Long,
    ) {
        val versionLabel = VersionHelper.formatDisplayVersion(releaseTag, versionCode)
        val dir = AppUpdateInstaller.updatesDir(this)
        val safeName = "Smilesleep_${versionCode.takeIf { it > 0 } ?: "latest"}.apk"
        val finalFile = File(dir, safeName)
        val partFile = File(dir, "$safeName.part")

        try {
            // Re-use already verified file if complete
            if (AppUpdateInstaller.isValidApkFile(finalFile, expectedSizeBytes)) {
                markDownloadReady(finalFile, versionName, versionCode, releaseTag, versionLabel)
                return
            }

            if (partFile.exists()) partFile.delete()
            AppUpdateInstaller.cleanupOldApks(this, keepPath = partFile.absolutePath)

            _state.value = UpdateDownloadState.Downloading(
                progressPct = 0,
                downloadedBytes = 0L,
                totalBytes = expectedSizeBytes,
                speedBytesPerSec = 0L,
                versionName = versionName,
                versionCode = versionCode,
                releaseTag = releaseTag,
                apkUrl = apkUrl,
            )

            val request = Request.Builder()
                .url(apkUrl)
                .header("User-Agent", "Smilesleep-Android/${VersionHelper.currentInstalledName()}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Server returned HTTP ${response.code}. Please retry.")
                }
                val body = response.body ?: throw IllegalStateException("Empty download response.")
                val contentLength = body.contentLength()
                val totalBytes = when {
                    contentLength > 0L -> contentLength
                    expectedSizeBytes > 0L -> expectedSizeBytes
                    else -> -1L
                }

                var downloaded = 0L
                var lastEmitMs = 0L
                var lastSampleBytes = 0L
                var lastSampleMs = System.currentTimeMillis()
                var speed = 0L
                val buffer = ByteArray(32 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            if (!scope.isActive) throw CancellationException("Cancelled")
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 260L) {
                                val elapsed = (now - lastSampleMs).coerceAtLeast(1L)
                                if (elapsed >= 500L) {
                                    speed = ((downloaded - lastSampleBytes) * 1000L) / elapsed
                                    lastSampleBytes = downloaded
                                    lastSampleMs = now
                                }
                                val pct = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                } else {
                                    0
                                }
                                _state.value = UpdateDownloadState.Downloading(
                                    progressPct = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes.coerceAtLeast(0L),
                                    speedBytesPerSec = speed.coerceAtLeast(0L),
                                    versionName = versionName,
                                    versionCode = versionCode,
                                    releaseTag = releaseTag,
                                    apkUrl = apkUrl,
                                )
                                val notif = AppUpdateNotificationHelper.buildDownloadProgressNotification(
                                    context = this,
                                    versionLabel = versionLabel,
                                    progressPct = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes.coerceAtLeast(0L),
                                    speedBytesPerSec = speed.coerceAtLeast(0L),
                                )
                                runCatching {
                                    NotificationManagerCompat.from(this)
                                        .notify(AppUpdateNotificationHelper.NOTIF_ID_DOWNLOAD, notif)
                                }
                                lastEmitMs = now
                            }
                        }
                        output.flush()
                    }
                }

                if (contentLength > 0L && downloaded != contentLength) {
                    throw IllegalStateException("Download was interrupted. Please tap Retry.")
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            if (!AppUpdateInstaller.isValidApkFile(finalFile)) {
                finalFile.delete()
                throw IllegalStateException("Downloaded APK appears incomplete or corrupted. Please retry.")
            }

            markDownloadReady(finalFile, versionName, versionCode, releaseTag, versionLabel)
        } catch (ce: CancellationException) {
            runCatching { partFile.delete() }
            _state.value = UpdateDownloadState.Idle
            AppUpdateNotificationHelper.cancelDownloadNotification(this)
            throw ce
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            val raw = e.message?.takeIf { it.isNotBlank() }.orEmpty()
            val msg = if (e is java.io.IOException ||
                raw.contains("failed to connect", ignoreCase = true) ||
                raw.contains("resolve host", ignoreCase = true) ||
                raw.contains("timed out", ignoreCase = true) ||
                raw.contains("timeout", ignoreCase = true)
            ) {
                GitHubReleasesClient.friendlyNetworkError(e, this)
            } else {
                raw.ifBlank { "No connection" }
            }
            _state.value = UpdateDownloadState.Failed(
                errorMessage = msg,
                versionName = versionName,
                versionCode = versionCode,
                releaseTag = releaseTag,
                apkUrl = apkUrl,
                expectedSizeBytes = expectedSizeBytes,
            )
            AppUpdateNotificationHelper.cancelDownloadNotification(this)
            AppUpdateNotificationHelper.postDownloadFailedNotification(this, versionLabel, msg)
        } finally {
            stopForegroundCompat()
            stopSelf()
        }
    }

    private suspend fun markDownloadReady(
        apkFile: File,
        versionName: String,
        versionCode: Int,
        releaseTag: String,
        versionLabel: String,
    ) {
        val size = apkFile.length()
        val app = applicationContext as? SmilesleepApplication
        app?.repository?.preferencesStore?.saveDownloadedUpdate(
            versionCode = versionCode,
            versionName = versionName,
            releaseTag = releaseTag,
            apkPath = apkFile.absolutePath,
            sizeBytes = size,
        )
        _state.value = UpdateDownloadState.ReadyToInstall(
            apkPath = apkFile.absolutePath,
            versionName = versionName,
            versionCode = versionCode,
            releaseTag = releaseTag,
            fileSizeBytes = size,
        )
        AppUpdateNotificationHelper.cancelDownloadNotification(this)
        AppUpdateNotificationHelper.postReadyToInstallNotification(
            context = this,
            versionLabel = versionLabel,
            apkPath = apkFile.absolutePath,
            isReminder = false,
        )
        AppUpdateReminderReceiver.schedule(
            context = this,
            apkPath = apkFile.absolutePath,
            versionLabel = versionLabel,
            versionCode = versionCode,
        )
    }

    private fun startForegroundCompat(notification: android.app.Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    AppUpdateNotificationHelper.NOTIF_ID_DOWNLOAD,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(AppUpdateNotificationHelper.NOTIF_ID_DOWNLOAD, notification)
            }
        }.onFailure {
            runCatching {
                startForeground(AppUpdateNotificationHelper.NOTIF_ID_DOWNLOAD, notification)
            }
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.update.ACTION_START"
        const val ACTION_CANCEL = "com.example.update.ACTION_CANCEL"

        const val EXTRA_APK_URL = "extra_apk_url"
        const val EXTRA_VERSION_NAME = "extra_version_name"
        const val EXTRA_RELEASE_TAG = "extra_release_tag"
        const val EXTRA_VERSION_CODE = "extra_version_code"
        const val EXTRA_EXPECTED_SIZE = "extra_expected_size"

        private val _state = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
        val state: StateFlow<UpdateDownloadState> = _state.asStateFlow()

        fun restorePersistedReadyState(
            apkPath: String,
            versionName: String,
            versionCode: Int,
            releaseTag: String,
            sizeBytes: Long,
        ) {
            if (_state.value is UpdateDownloadState.Downloading) return
            val file = File(apkPath)
            if (AppUpdateInstaller.isValidApkFile(file)) {
                _state.value = UpdateDownloadState.ReadyToInstall(
                    apkPath = apkPath,
                    versionName = versionName,
                    versionCode = versionCode,
                    releaseTag = releaseTag,
                    fileSizeBytes = file.length().takeIf { it > 0L } ?: sizeBytes,
                )
            }
        }

        fun resetToIdle() {
            if (_state.value !is UpdateDownloadState.Downloading) {
                _state.value = UpdateDownloadState.Idle
            }
        }

        fun startDownload(context: Context, release: AppUpdateRelease) {
            val intent = Intent(context, AppUpdateDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_APK_URL, release.apkUrl)
                putExtra(EXTRA_VERSION_NAME, release.versionName.ifBlank { release.releaseTag })
                putExtra(EXTRA_RELEASE_TAG, release.releaseTag.ifBlank { release.versionName })
                putExtra(EXTRA_VERSION_CODE, release.versionCode)
                putExtra(EXTRA_EXPECTED_SIZE, release.apkSizeBytes)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun retryDownload(context: Context, failed: UpdateDownloadState.Failed) {
            val intent = Intent(context, AppUpdateDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_APK_URL, failed.apkUrl)
                putExtra(EXTRA_VERSION_NAME, failed.versionName)
                putExtra(EXTRA_RELEASE_TAG, failed.releaseTag)
                putExtra(EXTRA_VERSION_CODE, failed.versionCode)
                putExtra(EXTRA_EXPECTED_SIZE, failed.expectedSizeBytes)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelDownload(context: Context) {
            val intent = Intent(context, AppUpdateDownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
            runCatching { context.startService(intent) }
        }
    }
}
