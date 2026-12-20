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
import com.example.data.AlarmEntity
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import com.example.data.ScheduledAiTaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
        }

        val started = runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
            true
        }.getOrDefault(false)

        if (!started) {
            postFallbackAlarmNotification(context, alarmId, label, snoozeMin, isAiReminder, reminderBody)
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

    private fun postFallbackAlarmNotification(
        context: Context,
        alarmId: Long,
        label: String,
        snoozeMin: Int,
        isAiReminder: Boolean = false,
        reminderBody: String = "",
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
        val reqCode = if (isAiReminder) 610 else 510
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
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, AlarmRingingService.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (isAiReminder) "Smilesleep AI Notice • $label" else "Smilesleep Alarm • $label")
            .setContentText(
                if (isAiReminder && reminderBody.isNotBlank()) reminderBody
                else "Tap to open, stop, or snooze",
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(openPi, true)
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .build()
        val notifId = if (isAiReminder) AlarmRingingService.NOTIF_ID_AI_REMINDER else AlarmRingingService.NOTIF_ID
        runCatching { nm.notify(notifId, notif) }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.example.action.ALARM_TRIGGER"
        const val ACTION_AI_TASK_TRIGGER = "com.example.action.AI_TASK_TRIGGER"
    }
}
