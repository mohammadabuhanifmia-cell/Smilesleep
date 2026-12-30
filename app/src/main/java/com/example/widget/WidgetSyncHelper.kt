package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.alarm.AlarmScheduler
import com.example.data.AlarmEntity
import com.example.data.UserPreferences
import com.example.util.FormatUtils

object WidgetSyncHelper {
    private const val PREF_NAME = "smilesleep_widget_bridge"
    private const val KEY_NEXT_ALARM_SUMMARY = "next_alarm_summary"
    private const val KEY_PRAYER_LAT = "prayer_lat"
    private const val KEY_PRAYER_LON = "prayer_lon"
    private const val KEY_PRAYER_LAT_BITS = "prayer_lat_bits"
    private const val KEY_PRAYER_LON_BITS = "prayer_lon_bits"
    private const val KEY_PRAYER_CITY = "prayer_city"
    private const val KEY_PRAYER_METHOD = "prayer_method"
    private const val KEY_PRAYER_ASR = "prayer_asr"

    data class WidgetSnapshot(
        val nextAlarmSummary: String,
        val latitude: Double?,
        val longitude: Double?,
        val cityName: String?,
        val calcMethodId: String,
        val asrSchoolId: String,
    )

    fun saveState(context: Context, prefs: UserPreferences, alarms: List<AlarmEntity>) {
        val nextPair = alarms
            .asSequence()
            .filter { it.enabled }
            .mapNotNull { alarm ->
                AlarmScheduler.computeNextTriggerMillis(alarm)?.let { trigger -> alarm to trigger }
            }
            .minByOrNull { it.second }

        val alarmText = if (nextPair != null) {
            val (alarm, _) = nextPair
            val label = alarm.label.ifBlank { "Wake Up" }
            "$label • ${FormatUtils.formatAlarmTime(alarm.hour, alarm.minute)}"
        } else {
            "No active wake-up alarm"
        }

        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit().apply {
            putString(KEY_NEXT_ALARM_SUMMARY, alarmText)
            if (prefs.prayerLatitude != null && prefs.prayerLongitude != null) {
                putLong(KEY_PRAYER_LAT_BITS, java.lang.Double.doubleToRawLongBits(prefs.prayerLatitude))
                putLong(KEY_PRAYER_LON_BITS, java.lang.Double.doubleToRawLongBits(prefs.prayerLongitude))
                putFloat(KEY_PRAYER_LAT, prefs.prayerLatitude.toFloat())
                putFloat(KEY_PRAYER_LON, prefs.prayerLongitude.toFloat())
            } else {
                remove(KEY_PRAYER_LAT_BITS)
                remove(KEY_PRAYER_LON_BITS)
                remove(KEY_PRAYER_LAT)
                remove(KEY_PRAYER_LON)
            }
            putString(KEY_PRAYER_CITY, prefs.prayerCityName)
            putString(KEY_PRAYER_METHOD, prefs.prayerCalcMethodId)
            putString(KEY_PRAYER_ASR, prefs.prayerAsrSchoolId)
        }.apply()

        refreshAllWidgets(context)
    }

    fun readSnapshot(context: Context): WidgetSnapshot {
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val hasBits = sp.contains(KEY_PRAYER_LAT_BITS) && sp.contains(KEY_PRAYER_LON_BITS)
        val hasFloat = sp.contains(KEY_PRAYER_LAT) && sp.contains(KEY_PRAYER_LON)
        val lat = when {
            hasBits -> java.lang.Double.longBitsToDouble(sp.getLong(KEY_PRAYER_LAT_BITS, 0L))
            hasFloat -> sp.getFloat(KEY_PRAYER_LAT, 0f).toDouble()
            else -> null
        }
        val lon = when {
            hasBits -> java.lang.Double.longBitsToDouble(sp.getLong(KEY_PRAYER_LON_BITS, 0L))
            hasFloat -> sp.getFloat(KEY_PRAYER_LON, 0f).toDouble()
            else -> null
        }
        return WidgetSnapshot(
            nextAlarmSummary = sp.getString(KEY_NEXT_ALARM_SUMMARY, null) ?: "Open Smilesleep for alarms",
            latitude = lat,
            longitude = lon,
            cityName = sp.getString(KEY_PRAYER_CITY, null)?.takeIf { it.isNotBlank() },
            calcMethodId = sp.getString(KEY_PRAYER_METHOD, null) ?: "MWL",
            asrSchoolId = sp.getString(KEY_PRAYER_ASR, null) ?: "SHAFI",
        )
    }

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        listOf(
            PrayerAdhanWidgetProvider::class.java,
            SmilesleepQuickWidgetProvider::class.java,
        ).forEach { cls ->
            val ids = manager.getAppWidgetIds(ComponentName(appContext, cls))
            if (ids.isNotEmpty()) {
                val intent = Intent(appContext, cls).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                appContext.sendBroadcast(intent)
            }
        }
    }

    fun requestPinWidget(
        context: Context,
        providerClass: Class<*>,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, providerClass)
        return runCatching {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}
