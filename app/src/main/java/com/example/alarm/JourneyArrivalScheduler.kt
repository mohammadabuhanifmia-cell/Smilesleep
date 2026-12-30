package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ActiveCityJourney
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import com.example.data.SmilesleepRepository
import kotlinx.coroutines.flow.first
import java.util.Locale

object JourneyArrivalScheduler {
    const val CHANNEL_CITY_TRAVEL = "smilesleep_city_travel"
    const val ACTION_CITY_JOURNEY_ARRIVED = "com.example.action.CITY_JOURNEY_ARRIVED"
    const val EXTRA_JOURNEY_ID = "extra_journey_id"
    const val EXTRA_TO_CITY = "extra_to_city"
    const val NOTIF_ID_ARRIVAL = 9301

    private const val REQ_ARRIVAL = 93010

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_CITY_TRAVEL) == null) {
            val ch = NotificationChannel(
                CHANNEL_CITY_TRAVEL,
                "City Travel Arrivals",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Notifies you when your car arrives in a new city"
                enableVibration(true)
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun scheduleArrival(context: Context, journey: ActiveCityJourney) {
        ensureChannel(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, JourneyArrivalReceiver::class.java).apply {
            action = ACTION_CITY_JOURNEY_ARRIVED
            putExtra(EXTRA_JOURNEY_ID, journey.id)
            putExtra(EXTRA_TO_CITY, journey.toCity)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_ARRIVAL,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val triggerAt = journey.endTimeMs.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                runCatching { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
                    .onFailure { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelArrival(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, JourneyArrivalReceiver::class.java).apply {
            action = ACTION_CITY_JOURNEY_ARRIVED
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_ARRIVAL,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pi)
    }

    fun postArrivalNotification(context: Context, journey: ActiveCityJourney) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("notif_target", NotificationTarget.HOME.name)
        }
        val tapPi = PendingIntent.getActivity(
            context,
            NOTIF_ID_ARRIVAL,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val distStr = String.format(Locale.US, "%.1f km", journey.totalDistanceKm)
        val title = "You arrived in ${journey.toCity}!"
        val body = "${journey.fromCity} → ${journey.toCity} ($distStr) in your ${journey.carName} is complete."

        val notif = NotificationCompat.Builder(context, CHANNEL_CITY_TRAVEL)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_ARRIVAL, notif)
    }

    suspend fun syncOnBootOrTimeChange(context: Context, repo: SmilesleepRepository) {
        val prefs = repo.preferencesFlow.first()
        val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return
        val now = System.currentTimeMillis()
        if (now >= journey.endTimeMs) {
            repo.preferencesStore.setCurrentCityForCountry(journey.countryCode, journey.toCity)
            if (!journey.arrivalNotified) {
                postArrivalNotification(context, journey)
                repo.preferencesStore.markActiveJourneyArrivalNotified(journey.id)
                repo.insertNotification(
                    AppNotificationEntity(
                        title = "You arrived in ${journey.toCity}!",
                        body = "${journey.fromCity} → ${journey.toCity} in ${journey.carName} has arrived.",
                        type = "CITY_TRAVEL",
                        targetScreen = NotificationTarget.HOME.name,
                    ),
                )
            }
            cancelArrival(context)
        } else {
            scheduleArrival(context, journey)
        }
    }
}
