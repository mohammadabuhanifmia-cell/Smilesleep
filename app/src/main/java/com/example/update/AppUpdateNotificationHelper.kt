package com.example.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.util.AppIconManager
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object AppUpdateNotificationHelper {
    const val CHANNEL_UPDATES_ALERT = "smilesleep_app_updates_alert"
    const val CHANNEL_UPDATES_PROGRESS = "smilesleep_app_updates_progress"

    const val NOTIF_ID_NEW_UPDATE = 9401
    const val NOTIF_ID_DOWNLOAD = 9402
    const val NOTIF_ID_READY_INSTALL = 9403
    const val NOTIF_ID_REMINDER = 9404

    const val EXTRA_OPEN_APP_UPDATE = "open_app_update_sheet"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alertChannel = NotificationChannel(
            CHANNEL_UPDATES_ALERT,
            "App Updates",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alerts when a new Smilesleep version is published or ready to install"
        }

        val progressChannel = NotificationChannel(
            CHANNEL_UPDATES_PROGRESS,
            "Update Downloads",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Live progress while downloading a Smilesleep update"
            setShowBadge(false)
        }

        nm.createNotificationChannel(alertChannel)
        nm.createNotificationChannel(progressChannel)
    }

    fun openAppUpdatePendingIntent(context: Context, requestCode: Int = 9400): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_APP_UPDATE, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun buildDownloadProgressNotification(
        context: Context,
        versionLabel: String,
        progressPct: Int,
        downloadedBytes: Long,
        totalBytes: Long,
        speedBytesPerSec: Long,
    ): Notification {
        ensureChannels(context)
        val cancelIntent = Intent(context, AppUpdateDownloadService::class.java).apply {
            action = AppUpdateDownloadService.ACTION_CANCEL
        }
        val cancelPending = PendingIntent.getService(
            context,
            9410,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val sizeText = if (totalBytes > 0L) {
            "${FormatUtils.formatBytes(downloadedBytes)} / ${FormatUtils.formatBytes(totalBytes)}"
        } else {
            FormatUtils.formatBytes(downloadedBytes)
        }
        val speedText = if (speedBytesPerSec > 0L) {
            " • ${FormatUtils.formatBytes(speedBytesPerSec)}/s"
        } else {
            ""
        }

        val clampedPct = progressPct.coerceIn(0, 100)
        return NotificationCompat.Builder(context, CHANNEL_UPDATES_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setLargeIcon(AppIconManager.getActiveIconBitmap(context))
            .setContentTitle("Downloading Smilesleep $versionLabel • $clampedPct%")
            .setContentText("$sizeText$speedText")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, clampedPct, totalBytes <= 0L && downloadedBytes == 0L)
            .setContentIntent(openAppUpdatePendingIntent(context, 9402))
            .addAction(0, "Cancel", cancelPending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    suspend fun postNewUpdateNotification(context: Context, release: AppUpdateRelease) {
        ensureChannels(context)
        val coverBitmap = release.effectiveCoverImageUrl()
            .takeIf { ReleaseTextSanitizer.isSafePublicHttpsUrl(it) }
            ?.let { fetchBitmap(it) }

        val builder = NotificationCompat.Builder(context, CHANNEL_UPDATES_ALERT)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle(release.effectiveTitle())
            .setContentText(release.effectiveDescription().lineSequence().firstOrNull().orEmpty())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppUpdatePendingIntent(context, 9401))
            .addAction(0, "Update Now", openAppUpdatePendingIntent(context, 9411))

        if (coverBitmap != null) {
            builder.setLargeIcon(coverBitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(coverBitmap)
                    .setSummaryText(release.effectiveDescription().take(180)),
            )
        } else {
            AppIconManager.getActiveIconBitmap(context)?.let { builder.setLargeIcon(it) }
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(release.effectiveDescription().take(360)),
            )
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_NEW_UPDATE, builder.build())
        }
    }

    fun postReadyToInstallNotification(
        context: Context,
        versionLabel: String,
        apkPath: String,
        isReminder: Boolean = false,
    ) {
        ensureChannels(context)
        val contentPending = openAppUpdatePendingIntent(context, if (isReminder) 9421 else 9420)
        val directInstallIntent = if (AppUpdateInstaller.canRequestPackageInstalls(context)) {
            AppUpdateInstaller.buildInstallIntent(context, File(apkPath))
        } else {
            null
        }
        val installPending = if (directInstallIntent != null) {
            PendingIntent.getActivity(
                context,
                if (isReminder) 9423 else 9422,
                directInstallIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        } else {
            contentPending
        }

        val title = if (isReminder) {
            "Finish installing Smilesleep $versionLabel"
        } else {
            "Smilesleep $versionLabel ready to install"
        }
        val body = if (isReminder) {
            "The update is already downloaded. Tap Install to get the latest improvements."
        } else {
            "Download complete. Tap Install to update Smilesleep."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES_ALERT)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setLargeIcon(AppIconManager.getActiveIconBitmap(context))
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPending)
            .addAction(0, "Install", installPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                if (isReminder) NOTIF_ID_REMINDER else NOTIF_ID_READY_INSTALL,
                notification,
            )
        }
    }

    fun postDownloadFailedNotification(context: Context, versionLabel: String, reason: String) {
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES_ALERT)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setLargeIcon(AppIconManager.getActiveIconBitmap(context))
            .setContentTitle("Update download paused ($versionLabel)")
            .setContentText(reason)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppUpdatePendingIntent(context, 9405))
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DOWNLOAD, notification)
        }
    }

    fun cancelDownloadNotification(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_ID_DOWNLOAD) }
    }

    fun cancelInstallNotifications(context: Context) {
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(NOTIF_ID_READY_INSTALL)
            nm.cancel(NOTIF_ID_REMINDER)
            nm.cancel(NOTIF_ID_NEW_UPDATE)
        }
    }

    private suspend fun fetchBitmap(urlStr: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                doInput = true
            }
            conn.connect()
            conn.inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
}
