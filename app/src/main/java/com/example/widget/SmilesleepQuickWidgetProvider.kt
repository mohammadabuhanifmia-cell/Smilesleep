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

class SmilesleepQuickWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = WidgetSyncHelper.readSnapshot(context)

        fun pendingOpenTarget(target: NotificationTarget, reqCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(ReminderScheduler.EXTRA_OPEN_TARGET, target.name)
            }
            return PendingIntent.getActivity(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val openHome = pendingOpenTarget(NotificationTarget.HOME, 9301)
        val openAlarms = pendingOpenTarget(NotificationTarget.ALARMS, 9302)
        val openExplore = pendingOpenTarget(NotificationTarget.EXPLORE, 9303)
        val openAi = pendingOpenTarget(NotificationTarget.AI_ASSISTANT, 9304)

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_sleep)
            views.setTextViewText(R.id.widget_alarm_summary, "Alarm: ${snapshot.nextAlarmSummary}")
            views.setOnClickPendingIntent(R.id.widget_quick_root, openHome)
            views.setOnClickPendingIntent(R.id.widget_btn_alarms, openAlarms)
            views.setOnClickPendingIntent(R.id.widget_btn_explore, openExplore)
            views.setOnClickPendingIntent(R.id.widget_btn_ai, openAi)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
