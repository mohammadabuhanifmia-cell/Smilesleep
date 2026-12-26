package com.example.claw

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.util.PermissionHelper

object SmileClawNotificationHelper {
    const val CHANNEL_DOWNLOAD = "smile_claw_download_channel"
    const val CHANNEL_AI_ALERTS = "smile_claw_ai_alerts_channel"

    const val DOWNLOAD_NOTIFICATION_ID = 4401
    const val INFERENCE_NOTIFICATION_ID = 4402
    const val REPLY_COMPLETE_NOTIFICATION_ID = 4403
    const val TASK_NOTIFICATION_BASE_ID = 4500

    const val EXTRA_OPEN_SMILE_CLAW = "extra_open_smile_claw"
    const val EXTRA_OPEN_SESSION_ID = "extra_open_smile_claw_session_id"
    const val EXTRA_OPEN_SCHEDULE_TAB = "extra_open_smile_claw_schedule_tab"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val downloadChannel = NotificationChannel(
            CHANNEL_DOWNLOAD,
            "Smile Offline Assistant Downloads",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Offline AI model download progress and completion status"
            setShowBadge(false)
        }

        val aiAlertsChannel = NotificationChannel(
            CHANNEL_AI_ALERTS,
            "Smile Offline Assistant Alerts",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Background AI reply previews and scheduled assistant alerts"
            enableVibration(true)
        }

        manager.createNotificationChannel(downloadChannel)
        manager.createNotificationChannel(aiAlertsChannel)
    }

    fun buildOpenAppIntent(
        context: Context,
        sessionId: Long = -1L,
        openScheduleTab: Boolean = false,
        requestCode: Int = 4400,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_SMILE_CLAW, true)
            if (sessionId > 0L) {
                putExtra(EXTRA_OPEN_SESSION_ID, sessionId)
            }
            if (openScheduleTab) {
                putExtra(EXTRA_OPEN_SCHEDULE_TAB, true)
            }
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
        fileName: String,
        downloadedBytes: Long,
        totalBytes: Long,
        paused: Boolean,
        waitingForNetwork: Boolean,
    ): Notification {
        ensureChannels(context)
        val percent = if (totalBytes > 0L) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
        val progressText = if (totalBytes > 0L) {
            "${formatByteSize(downloadedBytes)} / ${formatByteSize(totalBytes)} ($percent%)"
        } else {
            formatByteSize(downloadedBytes)
        }
        val title = when {
            waitingForNetwork -> "Waiting for network — $fileName"
            paused -> "Download paused — $fileName"
            else -> "Downloading $fileName"
        }

        val pauseOrResumeActionIntent = Intent(context, SmileClawDownloadService::class.java).apply {
            action = if (paused) SmileClawDownloadService.ACTION_RESUME else SmileClawDownloadService.ACTION_PAUSE
        }
        val pauseOrResumePending = PendingIntent.getService(
            context,
            4410,
            pauseOrResumeActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cancelIntent = Intent(context, SmileClawDownloadService::class.java).apply {
            action = SmileClawDownloadService.ACTION_CANCEL
        }
        val cancelPending = PendingIntent.getService(
            context,
            4411,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, CHANNEL_DOWNLOAD)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(progressText)
            .setOnlyAlertOnce(true)
            .setOngoing(!paused)
            .setContentIntent(buildOpenAppIntent(context))
            .setProgress(100, percent, totalBytes <= 0L && !paused)
            .addAction(0, if (paused) "Resume" else "Pause", pauseOrResumePending)
            .addAction(0, "Cancel", cancelPending)
            .build()
    }

    fun notifyDownloadComplete(context: Context, fileName: String, totalBytes: Long) {
        if (!PermissionHelper.hasNotificationsPermission(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_AI_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Download Complete")
            .setContentText("$fileName (${formatByteSize(totalBytes)}) is ready for offline AI")
            .setAutoCancel(true)
            .setContentIntent(buildOpenAppIntent(context))
            .build()
        NotificationManagerCompat.from(context).notify(DOWNLOAD_NOTIFICATION_ID + 10, notification)
    }

    fun buildInferenceRunningNotification(context: Context, modelName: String): Notification {
        ensureChannels(context)
        return NotificationCompat.Builder(context, CHANNEL_DOWNLOAD)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Smile Offline Assistant is thinking...")
            .setContentText("Running $modelName offline")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(0, 0, true)
            .setContentIntent(buildOpenAppIntent(context))
            .build()
    }

    fun notifyBackgroundReplyPreview(
        context: Context,
        sessionId: Long,
        previewText: String,
    ) {
        if (!PermissionHelper.hasNotificationsPermission(context)) return
        ensureChannels(context)
        val cleanPreview = previewText.trim().take(240).ifBlank { "Your offline AI reply is ready." }
        val notification = NotificationCompat.Builder(context, CHANNEL_AI_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Smile Offline Assistant replied")
            .setContentText(cleanPreview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanPreview))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(buildOpenAppIntent(context, sessionId = sessionId, requestCode = 4420))
            .build()
        NotificationManagerCompat.from(context).notify(REPLY_COMPLETE_NOTIFICATION_ID, notification)
    }

    fun notifyScheduledTask(
        context: Context,
        taskId: Long,
        title: String,
        body: String,
    ) {
        if (!PermissionHelper.hasNotificationsPermission(context)) return
        ensureChannels(context)
        val cleanBody = body.trim().take(280).ifBlank { title }
        val notification = NotificationCompat.Builder(context, CHANNEL_AI_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { "Smile Offline Assistant Reminder" })
            .setContentText(cleanBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanBody))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(
                buildOpenAppIntent(
                    context = context,
                    openScheduleTab = true,
                    requestCode = TASK_NOTIFICATION_BASE_ID + (taskId.toInt() and 0xFF),
                ),
            )
            .build()
        NotificationManagerCompat.from(context)
            .notify(TASK_NOTIFICATION_BASE_ID + (taskId.toInt() and 0x0FFF), notification)
    }
}
