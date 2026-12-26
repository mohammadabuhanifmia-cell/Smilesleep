package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.NotificationTarget
import com.example.util.AppIconManager
import com.example.util.PermissionHelper
import com.example.util.PrayerTimeCalculator
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_REMINDERS = "smilesleep_reminders"
    const val CHANNEL_PRAYER_SILENT = "smilesleep_prayer_silent"
    const val ACTION_BEDTIME_REMINDER = "com.example.smilesleep.ACTION_BEDTIME_REMINDER"
    const val ACTION_FAJR_REMINDER = "com.example.smilesleep.ACTION_FAJR_REMINDER"
    const val EXTRA_OPEN_TARGET = "extra_open_target"

    private const val REQ_BEDTIME = 7101
    private const val REQ_FAJR = 7102
    const val NOTIF_ID_WELCOME = 8100
    const val NOTIF_ID_BEDTIME = 8101
    const val NOTIF_ID_FAJR = 8102

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_REMINDERS) == null) {
                val ch = NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Sleep Reminders & Updates",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Daily bedtime reminders, welcome alerts, and app updates."
                    enableVibration(true)
                }
                nm.createNotificationChannel(ch)
            }
            if (nm.getNotificationChannel(CHANNEL_PRAYER_SILENT) == null) {
                val silentCh = NotificationChannel(
                    CHANNEL_PRAYER_SILENT,
                    "Silent Prayer Notices",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Quiet Fajr and prayer reminders shown without sound or badge alerts."
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(silentCh)
            }
        }
    }

    fun postSystemNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        target: NotificationTarget,
        @DrawableRes imageRes: Int? = null,
        silent: Boolean = false,
    ) {
        ensureChannel(context)
        if (!PermissionHelper.hasNotificationsPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TARGET, target.name)
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channelId = if (silent) CHANNEL_PRAYER_SILENT else CHANNEL_REMINDERS
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(if (silent) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setSilent(silent)
            .setAutoCancel(true)
            .setContentIntent(pi)

        val bannerBitmap = if (imageRes != null) {
            runCatching { BitmapFactory.decodeResource(context.resources, imageRes) }.getOrNull()
        } else {
            null
        }
        if (bannerBitmap != null) {
            builder.setLargeIcon(bannerBitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bannerBitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(body),
            )
        } else {
            AppIconManager.getActiveIconBitmap(context)?.let { builder.setLargeIcon(it) }
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun scheduleBedtimeReminder(context: Context, enabled: Boolean, hour: Int = 22, minute: Int = 0) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_BEDTIME_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_BEDTIME,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            am.cancel(pi)
            return
        }

        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 15_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleExactOrAllowIdle(am, cal.timeInMillis, pi)
    }

    fun scheduleFajrReminder(context: Context, enabled: Boolean) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FAJR_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_FAJR,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!enabled) {
            am.cancel(pi)
            return
        }

        val nextFajr = PrayerTimeCalculator.computeNextFajr()
        scheduleExactOrAllowIdle(am, nextFajr.triggerMillis, pi)
    }

    private fun scheduleExactOrAllowIdle(am: AlarmManager, triggerAt: Long, pi: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }
}
