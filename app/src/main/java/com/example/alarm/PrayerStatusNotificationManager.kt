package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.NotificationTarget
import com.example.data.UserPreferences
import com.example.util.AppIconManager
import com.example.util.AsrSchool
import com.example.util.FormatUtils
import com.example.util.PermissionHelper
import com.example.util.PrayerCalcMethod
import com.example.util.PrayerTimeCalculator

object PrayerStatusNotificationManager {
    const val CHANNEL_STATUS_ID = "smilesleep_prayer_status"
    const val NOTIF_ID_STATUS = 9250
    private const val REQ_REFRESH = 9251
    private const val REQ_CLOSE = 9252
    private const val REQ_OPEN = 9253

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_STATUS_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_STATUS_ID,
                    "Prayer Times Bar",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Ongoing prayer times status card with live countdown to the next prayer."
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun sync(context: Context, prefs: UserPreferences) {
        if (!prefs.prayerPersistentNotifEnabled) {
            cancel(context)
            return
        }
        if (!PermissionHelper.hasNotificationsPermission(context)) {
            return
        }
        showOrUpdate(context, prefs)
    }

    fun showOrUpdate(context: Context, prefs: UserPreferences) {
        ensureChannel(context)
        val nowMs = System.currentTimeMillis()
        val method = PrayerCalcMethod.fromId(prefs.prayerCalcMethodId)
        val asrSchool = AsrSchool.fromId(prefs.prayerAsrSchoolId)
        val schedule = PrayerTimeCalculator.computeSchedule(
            nowMs = nowMs,
            latitude = prefs.prayerLatitude,
            longitude = prefs.prayerLongitude,
            cityName = prefs.prayerCityName.takeIf { it.isNotBlank() },
            method = method,
            asrSchool = asrSchool,
        )

        val remainingMs = (schedule.nextPrayer.triggerMillis - nowMs).coerceAtLeast(1_000L)
        val totalWindowMs = (schedule.nextPrayer.triggerMillis - schedule.currentStartedMillis).coerceAtLeast(1L)
        val progressPct = (((nowMs - schedule.currentStartedMillis).toDouble() / totalWindowMs.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)

        val nextTimeText = FormatUtils.formatAlarmTime(schedule.nextPrayer.hour, schedule.nextPrayer.minute)
        val chronoBase = SystemClock.elapsedRealtime() + remainingMs

        val openPi = PendingIntent.getActivity(
            context,
            REQ_OPEN,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ReminderScheduler.EXTRA_OPEN_TARGET, NotificationTarget.PRAYER_ADHAN.name)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val closePi = PendingIntent.getBroadcast(
            context,
            REQ_CLOSE,
            Intent(context, PrayerPreReminderReceiver::class.java).apply {
                action = PrayerPreReminderReceiver.ACTION_CLOSE_STATUS_NOTIF
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val activeIconBitmap = AppIconManager.getActiveIconBitmap(context, sizePx = 96)

        val remoteViews = RemoteViews(context.packageName, R.layout.notif_prayer_status).apply {
            if (activeIconBitmap != null) {
                setImageViewBitmap(R.id.iv_prayer_notif_icon, activeIconBitmap)
            } else {
                setImageViewResource(R.id.iv_prayer_notif_icon, R.drawable.smilesleep_logo)
            }
            setTextViewText(
                R.id.tv_prayer_current_badge,
                "NOW • ${schedule.currentPrayer.englishName.uppercase()} (${schedule.currentPrayer.arabicName})",
            )
            setTextViewText(
                R.id.tv_prayer_next_title,
                "Next: ${schedule.nextPrayer.prayer.englishName} • $nextTimeText",
            )
            setChronometer(R.id.chrono_prayer_countdown, chronoBase, null, true)
            setChronometerCountDown(R.id.chrono_prayer_countdown, true)
            setProgressBar(R.id.pb_prayer_progress, 100, progressPct, false)
            setTextViewText(
                R.id.tv_prayer_location_hijri,
                "${schedule.locationLabel} • ${schedule.hijri.formattedEnglish}",
            )
            setOnClickPendingIntent(R.id.btn_prayer_notif_close, closePi)
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_STATUS_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .apply { if (activeIconBitmap != null) setLargeIcon(activeIconBitmap) }
            .setContentTitle("${schedule.currentPrayer.englishName} • Next: ${schedule.nextPrayer.prayer.englishName} at $nextTimeText")
            .setContentText("${schedule.locationLabel} • ${schedule.hijri.formattedEnglish}")
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_STATUS, notif)
        }

        scheduleNextTransition(context, schedule.nextPrayer.triggerMillis + 4_000L)
    }

    fun cancel(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_STATUS)
        }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerPreReminderReceiver::class.java).apply {
            action = PrayerPreReminderReceiver.ACTION_REFRESH_STATUS_NOTIF
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_REFRESH,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private fun scheduleNextTransition(context: Context, triggerAtMs: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PrayerPreReminderReceiver::class.java).apply {
            action = PrayerPreReminderReceiver.ACTION_REFRESH_STATUS_NOTIF
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_REFRESH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }
}
