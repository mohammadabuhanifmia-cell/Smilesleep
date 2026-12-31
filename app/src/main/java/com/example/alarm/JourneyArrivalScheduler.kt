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
    const val ACTION_CITY_JOURNEY_OUT_OF_FUEL = "com.example.action.CITY_JOURNEY_OUT_OF_FUEL"
    const val EXTRA_JOURNEY_ID = "extra_journey_id"
    const val EXTRA_TO_CITY = "extra_to_city"
    const val NOTIF_ID_ARRIVAL = 9301
    const val NOTIF_ID_OUT_OF_FUEL = 9302

    private const val REQ_ARRIVAL = 93010
    private const val REQ_OUT_OF_FUEL = 93011

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_CITY_TRAVEL) == null) {
            val ch = NotificationChannel(
                CHANNEL_CITY_TRAVEL,
                "City Travel Updates",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Notifies you on city arrival or when your car runs out of fuel"
                enableVibration(true)
            }
            nm.createNotificationChannel(ch)
        }
    }

    fun scheduleArrival(context: Context, journey: ActiveCityJourney) {
        syncJourneyAlarm(context, journey)
    }

    fun syncJourneyAlarm(context: Context, journey: ActiveCityJourney) {
        cancelArrival(context)
        if (journey.isStopped) return
        val now = System.currentTimeMillis()
        val outOfFuelAt = journey.nextOutOfFuelTimestampMs
        val arrivalAt = journey.nextArrivalTimestampMs

        when {
            outOfFuelAt != null -> {
                scheduleExactTrigger(
                    context = context,
                    action = ACTION_CITY_JOURNEY_OUT_OF_FUEL,
                    reqCode = REQ_OUT_OF_FUEL,
                    journey = journey,
                    triggerAtMs = outOfFuelAt.coerceAtLeast(now + 1_000L),
                )
            }
            arrivalAt != null -> {
                scheduleExactTrigger(
                    context = context,
                    action = ACTION_CITY_JOURNEY_ARRIVED,
                    reqCode = REQ_ARRIVAL,
                    journey = journey,
                    triggerAtMs = arrivalAt.coerceAtLeast(now + 1_000L),
                )
            }
        }
    }

    private fun scheduleExactTrigger(
        context: Context,
        action: String,
        reqCode: Int,
        journey: ActiveCityJourney,
        triggerAtMs: Long,
    ) {
        ensureChannel(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, JourneyArrivalReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_JOURNEY_ID, journey.id)
            putExtra(EXTRA_TO_CITY, journey.toCity)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                runCatching { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi) }
                    .onFailure { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi) }
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }

    fun cancelArrival(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val arrIntent = Intent(context, JourneyArrivalReceiver::class.java).apply {
            action = ACTION_CITY_JOURNEY_ARRIVED
        }
        val arrPi = PendingIntent.getBroadcast(
            context,
            REQ_ARRIVAL,
            arrIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(arrPi)

        val fuelIntent = Intent(context, JourneyArrivalReceiver::class.java).apply {
            action = ACTION_CITY_JOURNEY_OUT_OF_FUEL
        }
        val fuelPi = PendingIntent.getBroadcast(
            context,
            REQ_OUT_OF_FUEL,
            fuelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(fuelPi)
    }

    fun postArrivalNotification(context: Context, journey: ActiveCityJourney) {
        ensureChannel(context)
        if (!hasPostNotificationPermission(context)) return
        val tapPi = buildLaunchPendingIntent(context, NOTIF_ID_ARRIVAL)
        val distStr = String.format(Locale.US, "%.1f km", journey.totalDistanceKm)
        val title = if (journey.isReturning) {
            "Returned to ${journey.toCity}!"
        } else {
            "You arrived in ${journey.toCity}!"
        }
        val body = if (journey.isReturning) {
            "Your return trip to ${journey.toCity} ($distStr) in ${journey.carName} is complete."
        } else {
            "${journey.fromCity} → ${journey.toCity} ($distStr) in your ${journey.carName} is complete."
        }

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

    fun postOutOfFuelNotification(context: Context, journey: ActiveCityJourney) {
        ensureChannel(context)
        if (!hasPostNotificationPermission(context)) return
        val tapPi = buildLaunchPendingIntent(context, NOTIF_ID_OUT_OF_FUEL)
        val title = "${journey.carName} ran out of fuel"
        val body = "Your car stopped on the road to ${journey.toCity}. Open City Travel to refuel and continue."

        val notif = NotificationCompat.Builder(context, CHANNEL_CITY_TRAVEL)
            .setSmallIcon(R.drawable.ic_stat_smilesleep)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_OUT_OF_FUEL, notif)
    }

    private fun hasPostNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun buildLaunchPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("notif_target", NotificationTarget.HOME.name)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    suspend fun syncOnBootOrTimeChange(context: Context, repo: SmilesleepRepository) {
        val prefs = repo.preferencesFlow.first()
        val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return
        val now = System.currentTimeMillis()
        val snap = journey.computeSnapshot(now)
        when {
            snap.hasArrived -> {
                repo.preferencesStore.setCurrentCityForCountry(journey.countryCode, journey.toCity)
                repo.preferencesStore.setCarFuelPercent(journey.carId, snap.fuelRemainingPct)
                if (!journey.arrivalNotified) {
                    postArrivalNotification(context, journey)
                    repo.preferencesStore.markActiveJourneyArrivalNotified(journey.id)
                    repo.insertNotification(
                        AppNotificationEntity(
                            title = if (journey.isReturning) "Returned to ${journey.toCity}!" else "You arrived in ${journey.toCity}!",
                            body = "${journey.fromCity} → ${journey.toCity} in ${journey.carName} has arrived.",
                            type = "CITY_TRAVEL",
                            targetScreen = NotificationTarget.HOME.name,
                        ),
                    )
                }
                cancelArrival(context)
            }
            snap.hasRunOutOfFuel -> {
                repo.preferencesStore.setCarFuelPercent(journey.carId, 0.0)
                val paused = journey.pauseAt(now).copy(outOfFuelNotified = true)
                repo.preferencesStore.setActiveCityJourney(paused)
                if (!journey.outOfFuelNotified) {
                    postOutOfFuelNotification(context, paused)
                    repo.insertNotification(
                        AppNotificationEntity(
                            title = "${journey.carName} ran out of fuel",
                            body = "Stopped on the way to ${journey.toCity}. Tap to refuel and continue.",
                            type = "CITY_TRAVEL",
                            targetScreen = NotificationTarget.HOME.name,
                        ),
                    )
                }
                cancelArrival(context)
            }
            !journey.isStopped -> {
                syncJourneyAlarm(context, journey)
            }
            else -> cancelArrival(context)
        }
    }
}
