package com.example.util

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

data class FajrTimeResult(
    val hour: Int,
    val minute: Int,
    val timeZoneId: String,
    val cityHint: String,
    val triggerMillis: Long,
)

/**
 * Offline astronomical Fajr calculator (18-degree solar depression angle, Muslim World League).
 * Uses device TimeZone ID (zero location permission required) with safe UTC-offset fallback.
 */
object PrayerTimeCalculator {

    private data class CityCoord(val lat: Double, val lon: Double, val label: String)

    private val tzCoords = mapOf(
        "Asia/Dhaka" to CityCoord(23.8103, 90.4125, "Dhaka, BD"),
        "Asia/Dacca" to CityCoord(23.8103, 90.4125, "Dhaka, BD"),
        "Asia/Kolkata" to CityCoord(22.5726, 88.3639, "Kolkata, IN"),
        "Asia/Calcutta" to CityCoord(22.5726, 88.3639, "Kolkata, IN"),
        "Asia/Karachi" to CityCoord(24.8607, 67.0011, "Karachi, PK"),
        "Asia/Riyadh" to CityCoord(24.7136, 46.6753, "Riyadh, SA"),
        "Asia/Dubai" to CityCoord(25.2048, 55.2708, "Dubai, AE"),
        "Asia/Qatar" to CityCoord(25.2854, 51.5310, "Doha, QA"),
        "Asia/Kuwait" to CityCoord(29.3759, 47.9774, "Kuwait"),
        "Asia/Muscat" to CityCoord(23.5880, 58.3829, "Muscat, OM"),
        "Asia/Jakarta" to CityCoord(-6.2088, 106.8456, "Jakarta, ID"),
        "Asia/Kuala_Lumpur" to CityCoord(3.1390, 101.6869, "Kuala Lumpur"),
        "Asia/Singapore" to CityCoord(1.3521, 103.8198, "Singapore"),
        "Asia/Istanbul" to CityCoord(41.0082, 28.9784, "Istanbul, TR"),
        "Europe/Istanbul" to CityCoord(41.0082, 28.9784, "Istanbul, TR"),
        "Africa/Cairo" to CityCoord(30.0444, 31.2357, "Cairo, EG"),
        "Europe/London" to CityCoord(51.5074, -0.1278, "London, UK"),
        "Europe/Paris" to CityCoord(48.8566, 2.3522, "Paris, FR"),
        "Europe/Berlin" to CityCoord(52.5200, 13.4050, "Berlin, DE"),
        "America/New_York" to CityCoord(40.7128, -74.0060, "New York, US"),
        "America/Chicago" to CityCoord(41.8781, -87.6298, "Chicago, US"),
        "America/Denver" to CityCoord(39.7392, -104.9903, "Denver, US"),
        "America/Los_Angeles" to CityCoord(34.0522, -118.2437, "Los Angeles, US"),
        "America/Toronto" to CityCoord(43.6532, -79.3832, "Toronto, CA"),
        "Australia/Sydney" to CityCoord(-33.8688, 151.2093, "Sydney, AU"),
        "Asia/Tokyo" to CityCoord(35.6762, 139.6503, "Tokyo, JP"),
    )

    fun computeNextFajr(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): FajrTimeResult {
        val coord = resolveCoords(timeZone)
        val today = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        val todayFajr = computeFajrForDate(today, coord, timeZone)
        if (todayFajr.timeInMillis > nowMs + 60_000L) {
            return FajrTimeResult(
                hour = todayFajr.get(Calendar.HOUR_OF_DAY),
                minute = todayFajr.get(Calendar.MINUTE),
                timeZoneId = timeZone.id,
                cityHint = coord.label,
                triggerMillis = todayFajr.timeInMillis,
            )
        }
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomFajr = computeFajrForDate(tomorrow, coord, timeZone)
        return FajrTimeResult(
            hour = tomFajr.get(Calendar.HOUR_OF_DAY),
            minute = tomFajr.get(Calendar.MINUTE),
            timeZoneId = timeZone.id,
            cityHint = coord.label,
            triggerMillis = tomFajr.timeInMillis,
        )
    }

    private fun resolveCoords(tz: TimeZone): CityCoord {
        tzCoords[tz.id]?.let { return it }
        val offsetHours = tz.getOffset(System.currentTimeMillis()) / 3_600_000.0
        val estimatedLon = (offsetHours * 15.0).coerceIn(-180.0, 180.0)
        return CityCoord(lat = 25.0, lon = estimatedLon, label = tz.id.substringAfterLast('/').replace('_', ' '))
    }

    private fun computeFajrForDate(dateCal: Calendar, coord: CityCoord, tz: TimeZone): Calendar {
        val dayOfYear = dateCal.get(Calendar.DAY_OF_YEAR)
        val tzOffsetHours = tz.getOffset(dateCal.timeInMillis) / 3_600_000.0

        // NOAA solar declination & equation of time approximations
        val gamma = (2.0 * PI / 365.0) * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)

        val latRad = coord.lat * PI / 180.0
        // Fajr solar depression angle = 18° (zenith = 108°)
        val zenithRad = 108.0 * PI / 180.0
        val cosH = ((cos(zenithRad) - sin(latRad) * sin(decl)) / (cos(latRad) * cos(decl)))
            .coerceIn(-1.0, 1.0)
        val haDeg = acos(cosH) * 180.0 / PI

        // Solar noon in local minutes
        val solarNoonMin = 720.0 - 4.0 * coord.lon - eqTime + tzOffsetHours * 60.0
        val fajrMin = (solarNoonMin - 4.0 * haDeg).coerceIn(180.0, 480.0) // sanity bounds 3:00–8:00 AM

        val hour = (fajrMin / 60.0).toInt().coerceIn(0, 23)
        val minute = (fajrMin % 60.0).toInt().coerceIn(0, 59)

        return (dateCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
}
