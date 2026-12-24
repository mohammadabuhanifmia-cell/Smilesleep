package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.RandomAccessFile

object AppUpdateInstaller {

    const val UPDATES_DIR_NAME = "updates"
    private const val MIN_VALID_APK_BYTES = 512L * 1024L // 512 KB sanity floor

    fun updatesDir(context: Context): File =
        File(context.filesDir, UPDATES_DIR_NAME).apply { mkdirs() }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun openUnknownAppsSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
                .onFailure {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                        )
                    }
                }
        }
    }

    fun isValidApkFile(file: File, expectedSizeBytes: Long = 0L): Boolean {
        if (!file.exists() || !file.isFile) return false
        val len = file.length()
        if (len < MIN_VALID_APK_BYTES) return false
        if (expectedSizeBytes > MIN_VALID_APK_BYTES && len != expectedSizeBytes) {
            return false
        }
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(4)
                val read = raf.read(header)
                // Standard ZIP / APK local file header signature: 0x50 0x4B 0x03 0x04
                read == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent? {
        if (!apkFile.exists()) return null
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }

    /**
     * Launches Android's package installer via FileProvider.
     * Returns false and redirects to settings if "Install unknown apps" isn't granted yet.
     */
    fun launchInstall(context: Context, apkPath: String): InstallLaunchResult {
        val file = File(apkPath)
        if (!isValidApkFile(file)) {
            return InstallLaunchResult.InvalidFile
        }
        if (!canRequestPackageInstalls(context)) {
            openUnknownAppsSettings(context)
            return InstallLaunchResult.NeedsInstallPermission
        }
        val intent = buildInstallIntent(context, file) ?: return InstallLaunchResult.Failed
        return runCatching {
            context.startActivity(intent)
            InstallLaunchResult.Launched
        }.getOrElse {
            InstallLaunchResult.Failed
        }
    }

    fun cleanupOldApks(context: Context, keepPath: String? = null) {
        val dir = updatesDir(context)
        dir.listFiles()?.forEach { f ->
            if (keepPath == null || f.absolutePath != keepPath) {
                runCatching { f.delete() }
            }
        }
    }
}

sealed interface InstallLaunchResult {
    data object Launched : InstallLaunchResult
    data object NeedsInstallPermission : InstallLaunchResult
    data object InvalidFile : InstallLaunchResult
    data object Failed : InstallLaunchResult
}
