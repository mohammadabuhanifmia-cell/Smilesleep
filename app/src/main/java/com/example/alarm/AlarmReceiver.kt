package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.SmilesleepApplication
import com.example.audio.PlaybackBridge
import com.example.audio.PlaybackCommand
import com.example.data.AdhanReciters
import com.example.data.AlarmEntity
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import com.example.data.ScheduledAiTaskEntity
import com.example.util.AppIconManager
import com.example.util.AsrSchool
import com.example.util.FormatUtils
import com.example.util.PrayerCalcMethod
import com.example.util.PrayerName
import com.example.util.PrayerTimeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Smilesleep::AlarmReceiverLock")?.apply {
            setReferenceCounted(false)
            acquire(20_000L)
        }

        if (intent?.action == ACTION_AI_TASK_TRIGGER) {
            handleAiTaskTrigger(context, intent, wakeLock)
            return
        }
        if (intent?.action == ACTION_PRAYER_ADHAN_TRIGGER) {
            handlePrayerAdhanTrigger(context, intent, wakeLock)
            return
        }
        if (intent?.action == ACTION_CALL_REMINDER_TRIGGER) {
            handleCallReminderTrigger(context, intent, wakeLock)
            return
        }

        // Immediately silence any playing sleep music/ambient audio before launching alarm UI
        PlaybackBridge.dispatch(PlaybackCommand.StopAll)

        val alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        val label = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Wake Up"
        val ringtoneUri = intent?.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: "chime:sunrise"
        val fadeInSec = intent?.getIntExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 30) ?: 30
        val snoozeMin = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 9) ?: 9
        val vibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) ?: true
        val isAiReminder = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, false) ?: false
        val reminderBody = intent?.getStringExtra(AlarmScheduler.EXTRA_REMINDER_BODY).orEmpty()
        val isPrayerAdhan = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, false) ?: false
        val prayerKey = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY).orEmpty()
        val prayerTimeText = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT).orEmpty()
        val prayerLocation = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION).orEmpty()
        val prayerHijri = intent?.getStringExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI).orEmpty()
        val reciterName = intent?.getStringExtra(AlarmScheduler.EXTRA_RECITER_NAME).orEmpty()

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, fadeInSec)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, snoozeMin)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, isAiReminder)
            if (reminderBody.isNotBlank()) {
                putExtra(AlarmScheduler.EXTRA_REMINDER_BODY, reminderBody)
            }
            putExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, isPrayerAdhan)
            if (prayerKey.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_KEY, prayerKey)
            if (prayerTimeText.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT, prayerTimeText)
            if (prayerLocation.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION, prayerLocation)
            if (prayerHijri.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI, prayerHijri)
            if (reciterName.isNotBlank()) putExtra(AlarmScheduler.EXTRA_RECITER_NAME, reciterName)
        }

        val started = runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
            true
        }.getOrDefault(false)

        if (!started) {
            postFallbackAlarmNotification(
                context = context,
                alarmId = alarmId,
                label = label,
                snoozeMin = snoozeMin,
                isAiReminder = isAiReminder,
                reminderBody = reminderBody,
                isPrayerAdhan = isPrayerAdhan,
                prayerKey = prayerKey,
                prayerTimeText = prayerTimeText,
                prayerLocation = prayerLocation,
                prayerHijri = prayerHijri,
                reciterName = reciterName,
            )
        }

        // Also reschedule repeating alarm or disable one-shot alarm
        if (alarmId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as? SmilesleepApplication)?.repository
                    val alarm = repo?.getAlarmById(alarmId)
                    if (alarm != null) {
                        if (alarm.repeatDaysMask == 0) {
                            repo.setAlarmEnabled(alarm.id, false)
                        } else if (alarm.enabled) {
                            AlarmScheduler.scheduleAlarm(context, alarm)
                        }
                    }
                    repo?.insertNotification(
                        AppNotificationEntity(
                            title = "Alarm Ringing • $label",
                            body = "Wake-up alarm triggered right on time.",
                            type = "ALARM",
                            targetScreen = NotificationTarget.ALARMS.name,
                        ),
                    )
                } finally {
                    runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                    pendingResult.finish()
                }
            }
        } else {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
        }
    }

    private fun handleAiTaskTrigger(
        context: Context,
        intent: Intent,
        wakeLock: PowerManager.WakeLock?,
    ) {
        val taskId = intent.getLongExtra(AiTaskScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as? SmilesleepApplication)?.repository ?: return@launch
                val task = repo.getAiTaskById(taskId) ?: return@launch
                if (task.status != "ACTIVE") return@launch

                val now = System.currentTimeMillis()
                val summary = executeAiScheduledTask(context, task)

                if (task.repeatDaily) {
                    val nextCal = Calendar.getInstance().apply {
                        timeInMillis = task.scheduledAtMs
                        while (timeInMillis <= now + 5_000L) add(Calendar.DAY_OF_YEAR, 1)
                    }
                    val updated = task.copy(scheduledAtMs = nextCal.timeInMillis, lastRunAtMs = now)
                    repo.updateAiTask(updated)
                    AiTaskScheduler.scheduleTask(context, updated)
                } else {
                    repo.updateAiTaskStatus(task.id, "COMPLETED", now)
                }

                val notifTitle = if (task.actionType.uppercase() == "REMINDER") {
                    "AI Notice: ${task.title}"
                } else {
                    "Scheduled Task Done: ${task.title}"
                }
                val notifBody = summary.ifBlank { task.description }.ifBlank { task.title }
                repo.insertNotification(
                    AppNotificationEntity(
                        title = notifTitle,
                        body = notifBody,
                        type = "AI_TASK",
                        targetScreen = NotificationTarget.AI_ASSISTANT.name,
                    ),
                )

                if (task.actionType.uppercase() == "REMINDER") {
                    val reminderAlarmId = -(2000L + task.id)
                    val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                        action = AlarmRingingService.ACTION_START_RINGING
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, reminderAlarmId)
                        putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, task.title)
                        putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, "chime:bell")
                        putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 5)
                        putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 10)
                        putExtra(AlarmScheduler.EXTRA_VIBRATE, true)
                        putExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, true)
                        putExtra(AlarmScheduler.EXTRA_REMINDER_BODY, notifBody)
                    }
                    val started = runCatching {
                        ContextCompat.startForegroundService(context, serviceIntent)
                        true
                    }.getOrDefault(false)
                    if (!started) {
                        postFallbackAlarmNotification(
                            context = context,
                            alarmId = reminderAlarmId,
                            label = task.title,
                            snoozeMin = 10,
                            isAiReminder = true,
                            reminderBody = notifBody,
                        )
                    }
                } else {
                    ReminderScheduler.postSystemNotification(
                        context = context,
                        notificationId = 8600 + (task.id.toInt() and 0xFF),
                        title = notifTitle,
                        body = notifBody,
                        target = NotificationTarget.AI_ASSISTANT,
                        imageRes = R.drawable.img_ai_reminder_hero,
                    )
                }
            } finally {
                runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                pendingResult.finish()
            }
        }
    }

    private suspend fun executeAiScheduledTask(
        context: Context,
        task: ScheduledAiTaskEntity,
    ): String {
        val json = runCatching { JSONObject(task.actionPayloadJson) }.getOrNull() ?: JSONObject()
        return when (task.actionType.uppercase()) {
            "PLAY_AMBIENT" -> {
                val soundId = json.optString("sound_id", "rain").ifBlank { "rain" }
                val level = json.optDouble("level", 0.65).toFloat().coerceIn(0.1f, 1f)
                PlaybackBridge.dispatch(PlaybackCommand.SetAmbientLevels(mapOf(soundId to level), autoStart = true))
                "Started $soundId sound at ${(level * 100).toInt()}%."
            }
            "STOP_AUDIO" -> {
                PlaybackBridge.dispatch(PlaybackCommand.StopAll)
                "Paused Smilesleep audio as scheduled."
            }
            "START_TIMER" -> {
                val minutes = json.optInt("minutes", 30).coerceIn(1, 240)
                PlaybackBridge.dispatch(PlaybackCommand.StartSleepTimer(minutes, 60, false))
                "Started a $minutes-minute sleep timer."
            }
            "SET_ALARM" -> {
                val hour = json.optInt("hour", 7).coerceIn(0, 23)
                val minute = json.optInt("minute", 0).coerceIn(0, 59)
                val label = json.optString("label", "AI Wake-Up")
                val repo = (context.applicationContext as? SmilesleepApplication)?.repository
                if (repo != null) {
                    val entity = AlarmEntity(label = label, hour = hour, minute = minute, enabled = true)
                    val id = repo.upsertAlarm(entity)
                    AlarmScheduler.scheduleAlarm(context, entity.copy(id = id))
                }
                "Scheduled wake-up alarm \"$label\"."
            }
            else -> json.optString("message", task.description).ifBlank { task.title }
        }
    }

    private fun handlePrayerAdhanTrigger(
        context: Context,
        intent: Intent,
        wakeLock: PowerManager.WakeLock?,
    ) {
        val prayerKey = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_KEY).orEmpty()
        val prayer = PrayerName.fromKey(prayerKey)
        if (prayer == null) {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as? SmilesleepApplication)?.repository ?: return@launch
                val prefs = repo.preferencesFlow.first()
                if (!prefs.prayerMasterEnabled || prayer.key !in prefs.prayerAdhanEnabledSet) {
                    return@launch
                }

                // Pause any playing sleep music immediately so the Adhan rings clearly
                PlaybackBridge.dispatch(PlaybackCommand.StopAll)

                val schedule = PrayerTimeCalculator.computeSchedule(
                    latitude = prefs.prayerLatitude,
                    longitude = prefs.prayerLongitude,
                    cityName = prefs.prayerCityName.takeIf { it.isNotBlank() },
                    method = PrayerCalcMethod.fromId(prefs.prayerCalcMethodId),
                    asrSchool = AsrSchool.fromId(prefs.prayerAsrSchoolId),
                )
                val todayEntry = schedule.entries.firstOrNull { it.prayer == prayer }
                val timeText = todayEntry?.let { FormatUtils.formatAlarmTime(it.hour, it.minute) }
                    ?: intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT).orEmpty()
                val locationLabel = schedule.locationLabel
                val hijriText = schedule.hijri.formattedEnglish
                val soundUri = AdhanReciters.resolvePlaybackUri(context, prefs.prayerReciterId, prefs.prayerCustomAudioPath)
                val reciterName = AdhanReciters.displayNameFor(prefs.prayerReciterId, prefs.prayerCustomAudioTitle)
                val alarmId = -(3000L + prayer.ordinal)

                val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                    action = AlarmRingingService.ACTION_START_RINGING
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, "${prayer.englishName} Adhan")
                    putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, soundUri)
                    putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 4)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 5)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE, prefs.prayerVibrate)
                    putExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, true)
                    putExtra(AlarmScheduler.EXTRA_PRAYER_KEY, prayer.key)
                    putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT, timeText)
                    putExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION, locationLabel)
                    putExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI, hijriText)
                    putExtra(AlarmScheduler.EXTRA_RECITER_NAME, reciterName)
                }

                val started = runCatching {
                    ContextCompat.startForegroundService(context, serviceIntent)
                    true
                }.getOrDefault(false)

                if (!started) {
                    postFallbackAlarmNotification(
                        context = context,
                        alarmId = alarmId,
                        label = "${prayer.englishName} Adhan",
                        snoozeMin = 5,
                        isPrayerAdhan = true,
                        prayerKey = prayer.key,
                        prayerTimeText = timeText,
                        prayerLocation = locationLabel,
                        prayerHijri = hijriText,
                        reciterName = reciterName,
                    )
                }

                repo.insertNotification(
                    AppNotificationEntity(
                        title = "${prayer.englishName} (${prayer.arabicName}) Adhan",
                        body = "$timeText in $locationLabel • Reciter: $reciterName",
                        type = "PRAYER_ADHAN",
                        targetScreen = NotificationTarget.PRAYER_ADHAN.name,
                    ),
                )

                // Schedule tomorrow's Adhan automatically
                PrayerAdhanScheduler.syncAll(context, prefs)
            } finally {
                runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                pendingResult.finish()
            }
        }
    }

    private fun handleCallReminderTrigger(
        context: Context,
        intent: Intent,
        wakeLock: PowerManager.WakeLock?,
    ) {
        PlaybackBridge.dispatch(PlaybackCommand.StopAll)
        val reminderId = intent.getLongExtra(AlarmScheduler.EXTRA_CALL_REMINDER_ID, -1L)
        val callerName = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL)
            ?.takeIf { it.isNotBlank() } ?: "Sleep Call Reminder"
        val contentType = intent.getStringExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE) ?: "TEXT"
        val messageText = intent.getStringExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT).orEmpty()
        val voicePath = intent.getStringExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH).orEmpty()
        val voiceSec = intent.getIntExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, 0)
        val ringtoneUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
            ?.toString() ?: "chime:marimba"

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, -(4000L + reminderId.coerceAtLeast(1L)))
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, callerName)
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 3)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 5)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, true)
            putExtra(AlarmScheduler.EXTRA_IS_CALL_REMINDER, true)
            putExtra(AlarmScheduler.EXTRA_CALL_REMINDER_ID, reminderId)
            putExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE, contentType)
            putExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT, messageText)
            putExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH, voicePath)
            putExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, voiceSec)
        }

        val started = runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
            true
        }.getOrDefault(false)

        if (!started) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    AlarmRingingService.CHANNEL_ID,
                    "Wake-Up Alarms",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    setBypassDnd(true)
                    enableVibration(true)
                }
                nm.createNotificationChannel(ch)
            }
            val openPi = PendingIntent.getActivity(
                context,
                810 + (reminderId.toInt() and 0xFF),
                Intent(context, AlarmRingingActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, callerName)
                    putExtra(AlarmScheduler.EXTRA_IS_CALL_REMINDER, true)
                    putExtra(AlarmScheduler.EXTRA_CALL_REMINDER_ID, reminderId)
                    putExtra(AlarmScheduler.EXTRA_CALL_CONTENT_TYPE, contentType)
                    putExtra(AlarmScheduler.EXTRA_CALL_MESSAGE_TEXT, messageText)
                    putExtra(AlarmScheduler.EXTRA_CALL_VOICE_PATH, voicePath)
                    putExtra(AlarmScheduler.EXTRA_CALL_VOICE_SEC, voiceSec)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(context, AlarmRingingService.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_smilesleep)
                .setLargeIcon(AppIconManager.getActiveIconBitmap(context))
                .setContentTitle("Incoming Call • $callerName")
                .setContentText(
                    if (contentType == "VOICE") "Tap to answer your voice reminder call"
                    else messageText.ifBlank { "Tap to answer your call reminder" },
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(openPi, true)
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify(AlarmRingingService.NOTIF_ID_CALL_REMINDER, notif) }
        }

        if (reminderId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as? SmilesleepApplication)?.repository
                    val reminder = repo?.getCallReminderById(reminderId)
                    if (reminder != null) {
                        if (reminder.repeatDaysMask == 0) {
                            repo.setCallReminderEnabled(reminder.id, false)
                        } else if (reminder.enabled) {
                            AlarmScheduler.scheduleCallReminder(context, reminder)
                        }
                    }
                    repo?.insertNotification(
                        AppNotificationEntity(
                            title = "Call Reminder • $callerName",
                            body = if (contentType == "VOICE") "Voice call reminder triggered" else messageText.ifBlank { "Scheduled call reminder" },
                            type = "CALL_REMINDER",
                            targetScreen = NotificationTarget.ALARMS.name,
                        ),
                    )
                } finally {
                    runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
                    pendingResult.finish()
                }
            }
        } else {
            runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
        }
    }

    private fun postFallbackAlarmNotification(
        context: Context,
        alarmId: Long,
        label: String,
        snoozeMin: Int,
        isAiReminder: Boolean = false,
        reminderBody: String = "",
        isPrayerAdhan: Boolean = false,
        prayerKey: String = "",
        prayerTimeText: String = "",
        prayerLocation: String = "",
        prayerHijri: String = "",
        reciterName: String = "",
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                AlarmRingingService.CHANNEL_ID,
                "Wake-Up Alarms",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                setBypassDnd(true)
                enableVibration(true)
            }
            nm.createNotificationChannel(ch)
        }
        val reqCode = when {
            isPrayerAdhan -> 710
            isAiReminder -> 610
            else -> 510
        }
        val openPi = PendingIntent.getActivity(
            context,
            reqCode,
            Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, snoozeMin)
                putExtra(AlarmScheduler.EXTRA_IS_AI_REMINDER, isAiReminder)
                if (reminderBody.isNotBlank()) {
                    putExtra(AlarmScheduler.EXTRA_REMINDER_BODY, reminderBody)
                }
                putExtra(AlarmScheduler.EXTRA_IS_PRAYER_ADHAN, isPrayerAdhan)
                if (prayerKey.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_KEY, prayerKey)
                if (prayerTimeText.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_TIME_TEXT, prayerTimeText)
                if (prayerLocation.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_LOCATION, prayerLocation)
                if (prayerHijri.isNotBlank()) putExtra(AlarmScheduler.EXTRA_PRAYER_HIJRI, prayerHijri)
                if (reciterName.isNotBlank()) putExtra(AlarmScheduler.EXTRA_RECITER_NAME, reciterName)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, AlarmRingingService.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setLargeIcon(AppIconManager.getActiveIconBitmap(context))
            .setContentTitle(
                when {
                    isPrayerAdhan -> "Adhan • $label"
                    isAiReminder -> "Smilesleep AI Notice • $label"
                    else -> "Smilesleep Alarm • $label"
                },
            )
            .setContentText(
                when {
                    isPrayerAdhan -> "$prayerTimeText • $prayerLocation"
                    isAiReminder && reminderBody.isNotBlank() -> reminderBody
                    else -> "Tap to open, stop, or snooze"
                },
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(openPi, true)
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .build()
        val notifId = when {
            isPrayerAdhan -> AlarmRingingService.NOTIF_ID_PRAYER_ADHAN
            isAiReminder -> AlarmRingingService.NOTIF_ID_AI_REMINDER
            else -> AlarmRingingService.NOTIF_ID
        }
        runCatching { nm.notify(notifId, notif) }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.example.action.ALARM_TRIGGER"
        const val ACTION_AI_TASK_TRIGGER = "com.example.action.AI_TASK_TRIGGER"
        const val ACTION_PRAYER_ADHAN_TRIGGER = "com.example.action.PRAYER_ADHAN_TRIGGER"
        const val ACTION_CALL_REMINDER_TRIGGER = "com.example.action.CALL_REMINDER_TRIGGER"
    }
}
