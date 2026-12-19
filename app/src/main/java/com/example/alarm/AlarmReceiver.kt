package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.SmilesleepApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        val label = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Wake Up"
        val ringtoneUri = intent?.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: "chime:sunrise"
        val fadeInSec = intent?.getIntExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, 30) ?: 30
        val snoozeMin = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, 9) ?: 9
        val vibrate = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE, true) ?: true

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_FADE_IN_SEC, fadeInSec)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MIN, snoozeMin)
            putExtra(AlarmScheduler.EXTRA_VIBRATE, vibrate)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Reschedule repeating alarm or turn off one-shot alarm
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
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.example.action.ALARM_TRIGGER"
    }
}
