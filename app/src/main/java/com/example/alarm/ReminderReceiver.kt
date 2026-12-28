package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.SmilesleepApplication
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import com.example.audio.PlaybackBridge
import com.example.audio.PlaybackCommand
import com.example.util.FormatUtils
import com.example.util.PrayerTimeCalculator
import com.example.util.SleepActivityMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as? SmilesleepApplication)?.repository ?: return@launch
                val prefs = repo.preferencesFlow.first()
                when (action) {
                    ReminderScheduler.ACTION_SLEEP_WAKE_UP -> {
                        val activeAlarm = AlarmRingingService.activeAlarmState.value
                        if (activeAlarm != null && !activeAlarm.hasChallenge) {
                            AlarmRingingService.stopRinging(context)
                        }
                        PlaybackBridge.dispatch(PlaybackCommand.ClosePlayer)
                        ReminderScheduler.cancelSleepModeOngoingNotification(context)
                        SleepActivityMonitor.finalizeSleepModeIfActive(
                            context = context,
                            repository = repo,
                            endedByAlarm = false,
                        )
                    }

                    ReminderScheduler.ACTION_BEDTIME_REMINDER -> {
                        if (prefs.bedtimeReminderEnabled) {
                            val title = "Time to Rest"
                            val body = "It's ${FormatUtils.formatAlarmTime(prefs.bedtimeHour, prefs.bedtimeMinute)} — unwind with gentle rain or sleep sounds on Smilesleep."
                            ReminderScheduler.postSystemNotification(
                                context = context,
                                notificationId = ReminderScheduler.NOTIF_ID_BEDTIME,
                                title = title,
                                body = body,
                                target = NotificationTarget.EXPLORE,
                            )
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = title,
                                    body = body,
                                    type = "BEDTIME",
                                    targetScreen = NotificationTarget.EXPLORE.name,
                                ),
                            )
                            ReminderScheduler.scheduleBedtimeReminder(
                                context,
                                enabled = true,
                                hour = prefs.bedtimeHour,
                                minute = prefs.bedtimeMinute,
                            )
                        }
                    }

                    ReminderScheduler.ACTION_FAJR_REMINDER -> {
                        if (prefs.fajrReminderEnabled) {
                            val next = PrayerTimeCalculator.computeNextFajr()
                            val title = "Time for Fajr"
                            val body = "Rise gently for Fajr prayer (${next.cityHint}). May your morning be peaceful."
                            ReminderScheduler.postSystemNotification(
                                context = context,
                                notificationId = ReminderScheduler.NOTIF_ID_FAJR,
                                title = title,
                                body = body,
                                target = NotificationTarget.ALARMS,
                                silent = true,
                            )
                            repo.insertNotification(
                                AppNotificationEntity(
                                    title = title,
                                    body = body,
                                    type = "FAJR",
                                    targetScreen = NotificationTarget.ALARMS.name,
                                ),
                            )
                            ReminderScheduler.scheduleFajrReminder(context, enabled = true)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
