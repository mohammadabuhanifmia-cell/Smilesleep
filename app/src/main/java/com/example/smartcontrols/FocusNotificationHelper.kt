package com.example.smartcontrols

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FocusNotificationHelper {
    const val CHANNEL_ID = "smart_controls_focus_channel"
    const val NOTIFICATION_ID = 9410

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Focus Mode",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Ongoing status and quick Turn Off button while Focus Mode is active"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun showActiveNotification(context: Context, cfg: FocusModeConfig) {
        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            9412,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val turnOffIntent = Intent(context, FocusModeReceiver::class.java).apply {
            action = FocusModeReceiver.ACTION_TURN_OFF_FOCUS
        }
        val turnOffPending = PendingIntent.getBroadcast(
            context,
            9413,
            turnOffIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val timeText = if (cfg.loopUntilTurnedOff || cfg.endEpochMs <= 0L) {
            "Active until you turn it off"
        } else {
            val fmt = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(cfg.endEpochMs))
            "Active until $fmt"
        }
        val allowText = buildList {
            if (cfg.allowSimCalls) add("SIM calls")
            if (cfg.allowSimSms) add("SIM SMS")
        }.joinToString(" & ")
        val contentText = if (allowText.isNotEmpty()) {
            "$timeText • Only $allowText allowed"
        } else {
            timeText
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Focus Mode Active: ${cfg.sessionTitle}")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Turn Off",
                turnOffPending,
            )
            .build()

        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    fun cancelNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(NOTIFICATION_ID) }
    }
}
