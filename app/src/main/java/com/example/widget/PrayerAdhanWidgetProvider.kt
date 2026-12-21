package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.alarm.ReminderScheduler
import com.example.data.NotificationTarget
import com.example.util.AsrSchool
import com.example.util.FormatUtils
import com.example.util.PrayerCalcMethod
import com.example.util.PrayerName
import com.example.util.PrayerTimeCalculator

class PrayerAdhanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = WidgetSyncHelper.readSnapshot(context)
        val schedule = PrayerTimeCalculator.computeSchedule(
            latitude = snapshot.latitude,
            longitude = snapshot.longitude,
            cityName = snapshot.cityName,
            method = PrayerCalcMethod.fromId(snapshot.calcMethodId),
            asrSchool = AsrSchool.fromId(snapshot.asrSchoolId),
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderScheduler.EXTRA_OPEN_TARGET, NotificationTarget.PRAYER_ADHAN.name)
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            9201,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun timeFor(p: PrayerName): String {
            val e = schedule.entries.firstOrNull { it.prayer == p } ?: return "--"
            val hour12 = ((e.hour + 11) % 12) + 1
            val amPm = if (e.hour < 12) "a" else "p"
            return "$hour12:${e.minute.toString().padStart(2, '0')}$amPm"
        }

        val nextEntry = schedule.nextPrayer
        val nextCountdown = FormatUtils.timeUntilMillisText(nextEntry.triggerMillis)

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_adhan)
            views.setTextViewText(R.id.widget_prayer_city, schedule.locationLabel)
            views.setTextViewText(R.id.widget_prayer_hijri, schedule.hijri.formattedEnglish)
            views.setTextViewText(
                R.id.widget_prayer_next_label,
                "Next: ${nextEntry.prayer.englishName} ($nextCountdown)",
            )
            views.setTextViewText(
                R.id.widget_prayer_next_time,
                FormatUtils.formatAlarmTime(nextEntry.hour, nextEntry.minute),
            )
            views.setTextViewText(R.id.widget_t_fajr, timeFor(PrayerName.FAJR))
            views.setTextViewText(R.id.widget_t_dhuhr, timeFor(PrayerName.DHUHR))
            views.setTextViewText(R.id.widget_t_asr, timeFor(PrayerName.ASR))
            views.setTextViewText(R.id.widget_t_maghrib, timeFor(PrayerName.MAGHRIB))
            views.setTextViewText(R.id.widget_t_isha, timeFor(PrayerName.ISHA))
            views.setOnClickPendingIntent(R.id.widget_prayer_root, pendingOpen)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
