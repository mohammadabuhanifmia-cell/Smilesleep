package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.SmilesleepApplication
import com.example.claw.SmileClawTaskScheduler
import com.example.smartcontrols.FocusModePrefs
import com.example.smartcontrols.FocusNotificationHelper
import com.example.smartcontrols.SmartControlsService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val focusCfg = FocusModePrefs.load(context)
            if (focusCfg.isEffectivelyActive()) {
                FocusNotificationHelper.showActiveNotification(context, focusCfg)
            }
            SmartControlsService.syncFromPrefs(context)
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = (context.applicationContext as? SmilesleepApplication)?.repository
                    repo?.getEnabledAlarms()?.forEach { alarm ->
                        AlarmScheduler.scheduleAlarm(context, alarm)
                    }
                    repo?.getEnabledCallReminders()?.forEach { reminder ->
                        AlarmScheduler.scheduleCallReminder(context, reminder)
                    }
                    repo?.getActiveAiTasks()?.forEach { task ->
                        AiTaskScheduler.scheduleTask(context, task)
                    }
                    repo?.getScheduledSmileClawTasks()?.forEach { task ->
                        SmileClawTaskScheduler.scheduleTask(context, task)
                    }
                    repo?.preferencesFlow?.first()?.let { prefs ->
                        ReminderScheduler.scheduleBedtimeReminder(
                            context,
                            enabled = prefs.bedtimeReminderEnabled,
                            hour = prefs.bedtimeHour,
                            minute = prefs.bedtimeMinute,
                        )
                        ReminderScheduler.scheduleFajrReminder(
                            context,
                            enabled = prefs.fajrReminderEnabled,
                        )
                        PrayerAdhanScheduler.syncAll(context, prefs)
                    }
                    repo?.let { JourneyArrivalScheduler.syncOnBootOrTimeChange(context, it) }
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
