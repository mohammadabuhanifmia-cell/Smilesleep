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
        if (intent?.action != JourneyArrivalScheduler.ACTION_CITY_JOURNEY_ARRIVED) return
        val expectedId = intent.getStringExtra(JourneyArrivalScheduler.EXTRA_JOURNEY_ID).orEmpty()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (context.applicationContext as? SmilesleepApplication)?.repository ?: return@launch
                val prefs = repo.preferencesFlow.first()
                val journey = ActiveCityJourney.fromJsonString(prefs.travelActiveJourneyJson) ?: return@launch
                if (expectedId.isNotBlank() && journey.id != expectedId) return@launch
                repo.preferencesStore.setCurrentCityForCountry(journey.countryCode, journey.toCity)
                if (!journey.arrivalNotified) {
                    JourneyArrivalScheduler.postArrivalNotification(context, journey)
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
            } finally {
                pending.finish()
            }
        }
    }
}
