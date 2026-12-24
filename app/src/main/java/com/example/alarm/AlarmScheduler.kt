package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmEntity
import com.example.data.CallReminderEntity
import java.util.Calendar

object AlarmScheduler {

    fun computeNextTriggerMillis(alarm: AlarmEntity, nowMs: Long = System.currentTimeMillis()): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMs }
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.repeatDaysMask == 0) {
            if (candidate.timeInMillis <= now.timeInMillis + 1000L) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val test = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dow = test.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
            val bitIndex = when (dow) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            val matchesDay = (alarm.repeatDaysMask and (1 shl bitIndex)) != 0
            if (matchesDay && test.timeInMillis > now.timeInMillis + 1000L) {
                return test.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun scheduleAlarm(context: Context, alarm: AlarmEntity): Long? {
        if (!alarm.enabled) {
            cancelAlarm(context, alarm.id)
            return null
        }
        val triggerAt = computeNextTriggerMillis(alarm)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(EXTRA_FADE_IN_SEC, alarm.fadeInSeconds)
            putExtra(EXTRA_SNOOZE_MIN, alarm.snoozeMinutes)
            putExtra(EXTRA_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_HOUR, alarm.hour)
            putExtra(EXTRA_MINUTE, alarm.minute)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val showIntent = Intent(context, MainActivity::class.java)
        val showPi = PendingIntent.getActivity(
            context,
            alarm.id.toInt() + 10000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }

        runCatching {
            if (canExact) {
                val info = AlarmManager.AlarmClockInfo(triggerAt, showPi)
                am.setAlarmClock(info, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
        return triggerAt
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Long,
        label: String,
        ringtoneUri: String,
        fadeInSeconds: Int,
        snoozeMinutes: Int,
        vibrate: Boolean,
        isAiReminder: Boolean = false,
        reminderBody: String? = null,
        isPrayerAdhan: Boolean = false,
        prayerKey: String? = null,
        prayerTimeText: String? = null,
        prayerLocation: String? = null,
        prayerHijri: String? = null,
        reciterName: String? = null,
    ) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cleanLabel = if (label.endsWith("(Snoozed)")) label else "$label (Snoozed)"
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, cleanLabel)
            putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(EXTRA_FADE_IN_SEC, fadeInSeconds)
            putExtra(EXTRA_SNOOZE_MIN, snoozeMinutes)
            putExtra(EXTRA_VIBRATE, vibrate)
            putExtra(EXTRA_IS_AI_REMINDER, isAiReminder)
            if (!reminderBody.isNullOrBlank()) {
                putExtra(EXTRA_REMINDER_BODY, reminderBody)
            }
            putExtra(EXTRA_IS_PRAYER_ADHAN, isPrayerAdhan)
            if (!prayerKey.isNullOrBlank()) putExtra(EXTRA_PRAYER_KEY, prayerKey)
            if (!prayerTimeText.isNullOrBlank()) putExtra(EXTRA_PRAYER_TIME_TEXT, prayerTimeText)
            if (!prayerLocation.isNullOrBlank()) putExtra(EXTRA_PRAYER_LOCATION, prayerLocation)
            if (!prayerHijri.isNullOrBlank()) putExtra(EXTRA_PRAYER_HIJRI, prayerHijri)
            if (!reciterName.isNullOrBlank()) putExtra(EXTRA_RECITER_NAME, reciterName)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt() + 20000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                val showPi = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun computeNextCallReminderTriggerMillis(
        reminder: CallReminderEntity,
        nowMs: Long = System.currentTimeMillis(),
    ): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMs }
        if (reminder.repeatDaysMask == 0) {
            val baseDate = Calendar.getInstance().apply {
                timeInMillis = reminder.scheduledDateMillis.takeIf { it > 0L } ?: nowMs
                set(Calendar.HOUR_OF_DAY, reminder.hour)
                set(Calendar.MINUTE, reminder.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (baseDate.timeInMillis <= now.timeInMillis + 1000L) {
                val todayCandidate = Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    set(Calendar.HOUR_OF_DAY, reminder.hour)
                    set(Calendar.MINUTE, reminder.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (todayCandidate.timeInMillis <= now.timeInMillis + 1000L) {
                    todayCandidate.add(Calendar.DAY_OF_YEAR, 1)
                }
                return todayCandidate.timeInMillis
            }
            return baseDate.timeInMillis
        }

        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, reminder.hour)
            set(Calendar.MINUTE, reminder.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (offset in 0..7) {
            val test = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dow = test.get(Calendar.DAY_OF_WEEK)
            val bitIndex = when (dow) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            val matchesDay = (reminder.repeatDaysMask and (1 shl bitIndex)) != 0
            if (matchesDay && test.timeInMillis > now.timeInMillis + 1000L) {
                return test.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun scheduleCallReminder(context: Context, reminder: CallReminderEntity): Long? {
        if (!reminder.enabled) {
            cancelCallReminder(context, reminder.id)
            return null
        }
        val triggerAt = computeNextCallReminderTriggerMillis(reminder)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_CALL_REMINDER_TRIGGER
            putExtra(EXTRA_CALL_REMINDER_ID, reminder.id)
            putExtra(EXTRA_ALARM_LABEL, reminder.callerName.ifBlank { "Sleep Call Reminder" })
            putExtra(EXTRA_CALL_CONTENT_TYPE, reminder.contentType)
            putExtra(EXTRA_CALL_MESSAGE_TEXT, reminder.messageText)
            putExtra(EXTRA_CALL_VOICE_PATH, reminder.voiceFilePath)
            putExtra(EXTRA_CALL_VOICE_SEC, reminder.voiceDurationSec)
            putExtra(EXTRA_HOUR, reminder.hour)
            putExtra(EXTRA_MINUTE, reminder.minute)
        }
        val reqCode = 300_000 + reminder.id.toInt()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val showPi = PendingIntent.getActivity(
            context,
            reqCode + 10_000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        runCatching {
            if (canExact) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
        return triggerAt
    }

    fun cancelCallReminder(context: Context, reminderId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_CALL_REMINDER_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            300_000 + reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"
    const val EXTRA_FADE_IN_SEC = "extra_fade_in_sec"
    const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"
    const val EXTRA_IS_AI_REMINDER = "extra_is_ai_reminder"
    const val EXTRA_REMINDER_BODY = "extra_reminder_body"
    const val EXTRA_IS_PRAYER_ADHAN = "extra_is_prayer_adhan"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_PRAYER_TIME_TEXT = "extra_prayer_time_text"
    const val EXTRA_PRAYER_LOCATION = "extra_prayer_location"
    const val EXTRA_PRAYER_HIJRI = "extra_prayer_hijri"
    const val EXTRA_RECITER_NAME = "extra_reciter_name"
    const val EXTRA_IS_CALL_REMINDER = "extra_is_call_reminder"
    const val EXTRA_CALL_REMINDER_ID = "extra_call_reminder_id"
    const val EXTRA_CALL_CONTENT_TYPE = "extra_call_content_type"
    const val EXTRA_CALL_MESSAGE_TEXT = "extra_call_message_text"
    const val EXTRA_CALL_VOICE_PATH = "extra_call_voice_path"
    const val EXTRA_CALL_VOICE_SEC = "extra_call_voice_sec"
    const val EXTRA_ALARM_CHALLENGE_JSON = "extra_alarm_challenge_json"
}
