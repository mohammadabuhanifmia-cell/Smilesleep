package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AdhanReciters
import com.example.data.NotificationTarget
import com.example.data.UserPreferences
import com.example.util.AsrSchool
import com.example.util.FormatUtils
import com.example.util.PrayerCalcMethod
import com.example.util.PrayerName
import com.example.util.PrayerTimeCalculator
import java.util.TimeZone

object PrayerAdhanScheduler {

    private fun requestCodeFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> 9101
        PrayerName.DHUHR -> 9102
        PrayerName.ASR -> 9103
        PrayerName.MAGHRIB -> 9104
        PrayerName.ISHA -> 9105
        PrayerName.SUNRISE -> 9106
    }

    private fun preReminderRequestCodeFor(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> 9201
        PrayerName.DHUHR -> 9202
        PrayerName.ASR -> 9203
        PrayerName.MAGHRIB -> 9204
        PrayerName.ISHA -> 9205
        PrayerName.SUNRISE -> 9206
    }

    fun syncAll(context: Context, prefs: UserPreferences) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val method = PrayerCalcMethod.fromId(prefs.prayerCalcMethodId)
        val asrSchool = AsrSchool.fromId(prefs.prayerAsrSchoolId)
        val schedule = PrayerTimeCalculator.computeSchedule(
            latitude = prefs.prayerLatitude,
            longitude = prefs.prayerLongitude,
            cityName = prefs.prayerCityName.takeIf { it.isNotBlank() },
            method = method,
            asrSchool = asrSchool,
        )
        val soundUri = AdhanReciters.resolvePlaybackUri(
            context = context,
            reciterId = prefs.prayerReciterId,
            customAudioPath = prefs.prayerCustomAudioPath,
        )
        val reciterName = AdhanReciters.displayNameFor(prefs.prayerReciterId, prefs.prayerCustomAudioTitle)
        val preMinutes = prefs.prayerPreReminderMinutes.coerceIn(1, 60)
        val nowMs = System.currentTimeMillis()

        for (prayer in PrayerName.fardPrayers) {
            val enabled = prefs.prayerMasterEnabled && (prayer.key in prefs.prayerAdhanEnabledSet)
            val reqCode = requestCodeFor(prayer)
            val preReqCode = preReminderRequestCodeFor(prayer)
            if (!enabled) {
                cancelPrayer(context, am, reqCode)
                cancelPreReminder(context, am, preReqCode)
                continue
            }

            val nextEntry = PrayerTimeCalculator.computeNextTriggerForPrayer(
                prayer = prayer,
                latitude = prefs.prayerLatitude,
                longitude = prefs.prayerLongitude,
                method = method,
                asrSchool = asrSchool,
                timeZone = TimeZone.getDefault(),
            )
            val timeStr = FormatUtils.formatAlarmTime(nextEntry.hour, nextEntry.minute)
            val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_PRAYER_ADHAN_TRIGGER
                putExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, true)
                putExtra(AlarmScheduler.EXTRA_PRAYER_KEY, prayer.key)
                putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT, timeStr)
                putExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION, schedule.locationLabel)
                putExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI, schedule.hijri.formattedEnglish)
                putExtra(AlarmScheduler.EXTRA_RECITER_NAME, reciterName)
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, -(3000L + reqCode))
                putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, "${prayer.englishName} Adhan")
                putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, soundUri)
                putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 4)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 5)
                putExtra(AlarmScheduler.EXTRA_VIBRATE, prefs.prayerVibrate)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                receiverIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val showPi = PendingIntent.getActivity(
                context,
                reqCode + 1000,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(ReminderScheduler.EXTRA_OPEN_TARGET, NotificationTarget.PRAYER_ADHAN.name)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else {
                true
            }
            runCatching {
                if (canExact) {
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(nextEntry.triggerMillis, showPi), pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextEntry.triggerMillis, pi)
                }
            }

            // Pre-prayer TTS voice reminder
            if (prefs.prayerPreReminderEnabled) {
                val preTrigger = nextEntry.triggerMillis - (preMinutes * 60_000L)
                if (preTrigger > nowMs + 10_000L) {
                    val preIntent = Intent(context, PrayerPreReminderReceiver::class.java).apply {
                        action = PrayerPreReminderReceiver.ACTION_PRE_PRAYER_TTS
                        putExtra(PrayerPreReminderReceiver.EXTRA_PRAYER_KEY, prayer.key)
                        putExtra(PrayerPreReminderReceiver.EXTRA_MINUTES_BEFORE, preMinutes)
                        putExtra(PrayerPreReminderReceiver.EXTRA_LOCATION_LABEL, schedule.locationLabel)
                        putExtra(PrayerPreReminderReceiver.EXTRA_LANG_PREF, prefs.prayerPreReminderLang)
                    }
                    val prePi = PendingIntent.getBroadcast(
                        context,
                        preReqCode,
                        preIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    runCatching {
                        if (canExact) {
                            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preTrigger, prePi)
                        } else {
                            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, preTrigger, prePi)
                        }
                    }
                } else {
                    cancelPreReminder(context, am, preReqCode)
                }
            } else {
                cancelPreReminder(context, am, preReqCode)
            }
        }

        PrayerStatusNotificationManager.sync(context, prefs)
    }

    private fun cancelPrayer(context: Context, am: AlarmManager, reqCode: Int) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_PRAYER_ADHAN_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private fun cancelPreReminder(context: Context, am: AlarmManager, reqCode: Int) {
        val intent = Intent(context, PrayerPreReminderReceiver::class.java).apply {
            action = PrayerPreReminderReceiver.ACTION_PRE_PRAYER_TTS
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }
}
