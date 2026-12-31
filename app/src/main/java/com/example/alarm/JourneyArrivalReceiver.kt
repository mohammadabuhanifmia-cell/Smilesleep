package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.SmilesleepApplication
import com.example.data.ActiveCityJourney
import com.example.data.AppNotificationEntity
import com.example.data.NotificationTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class JourneyArrivalReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != JourneyArrivalScheduler.ACTION_CITY_JOURNEY_ARRIVED &&
            action != JourneyArrivalScheduler.ACTION_CITY_JOURNEY_OUT_OF_FUEL
        ) {
            return
        }
        val expectedId = intent.getStringExtra(JourneyArrivalScheduler.EXTRA_JOURNEY_ID).orEmpty()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as? SmilesleepApplication)?.repository ?: return@launch
                val prefs = repo.preferencesFlow.first()
                val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return@launch
                if (expectedId.isNotBlank() && journey.id != expectedId) return@launch
                if (journey.isStopped) return@launch

                val now = System.currentTimeMillis()
                val snap = journey.computeSnapshot(now)

                if (action == JourneyArrivalScheduler.ACTION_CITY_JOURNEY_OUT_OF_FUEL || snap.hasRunOutOfFuel) {
                    repo.preferencesStore.setCarFuelPercent(journey.carId, 0.0)
                    val paused = journey.pauseAt(now).copy(
                        fuelAtSegmentStartPct = 0.0,
                        outOfFuelNotified = true,
                    )
                    repo.preferencesStore.setActiveCityJourney(paused)
                    if (!journey.outOfFuelNotified) {
                        JourneyArrivalScheduler.postOutOfFuelNotification(context, paused)
                        repo.insertNotification(
                            AppNotificationEntity(
                                title = "${journey.carName} ran out of fuel",
                                body = "Stopped on the road to ${journey.toCity}. Open City Travel to refuel and continue.",
                                type = "CITY_TRAVEL",
                                targetScreen = NotificationTarget.HOME.name,
                            ),
                        )
                    }
                } else if (action == JourneyArrivalScheduler.ACTION_CITY_JOURNEY_ARRIVED) {
                    val effectiveFuel = if (snap.hasArrived) {
                        snap.fuelRemainingPct
                    } else {
                        (journey.fuelAtSegmentStartPct - ((journey.totalDistanceKm - journey.distanceDoneBeforeSegmentKm) * com.example.data.FUEL_PERCENT_PER_KM)).coerceIn(0.0, 100.0)
                    }
                    repo.preferencesStore.setCurrentCityForCountry(journey.countryCode, journey.toCity)
                    repo.preferencesStore.setCarFuelPercent(journey.carId, effectiveFuel)
                    if (!journey.arrivalNotified) {
                        JourneyArrivalScheduler.postArrivalNotification(context, journey)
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
                }
            } finally {
                pending.finish()
            }
        }
    }
}
