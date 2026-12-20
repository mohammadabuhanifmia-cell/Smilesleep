package com.example.util

import android.icu.util.IslamicCalendar
import android.os.Build
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerName(
    val key: String,
    val englishName: String,
    val arabicName: String,
    val rakaatInfo: String,
    val reminderReflection: String,
    val isFard: Boolean,
) {
    FAJR(
        key = "FAJR",
        englishName = "Fajr",
        arabicName = "الفجر",
        rakaatInfo = "2 Sunnah • 2 Fard",
        reminderReflection = "Prayer is better than sleep. Begin your dawn with serenity, Wudu, and two Sunnah before Fard.",
        isFard = true,
    ),
    SUNRISE(
        key = "SUNRISE",
        englishName = "Sunrise",
        arabicName = "الشروق",
        rakaatInfo = "End of Fajr window",
        reminderReflection = "The sun is rising — Ishraq / Duha prayer begins shortly after sunrise.",
        isFard = false,
    ),
    DHUHR(
        key = "DHUHR",
        englishName = "Dhuhr",
        arabicName = "الظهر",
        rakaatInfo = "4 Sunnah • 4 Fard • 2 Sunnah",
        reminderReflection = "Pause from the day's busyness to remember Allah and restore calm in your heart.",
        isFard = true,
    ),
    ASR(
        key = "ASR",
        englishName = "Asr",
        arabicName = "العصر",
        rakaatInfo = "4 Fard",
        reminderReflection = "Guard the middle prayer with focus and gratitude as the afternoon softens.",
        isFard = true,
    ),
    MAGHRIB(
        key = "MAGHRIB",
        englishName = "Maghrib",
        arabicName = "المغرب",
        rakaatInfo = "3 Fard • 2 Sunnah",
        reminderReflection = "As sunset settles across the sky, welcome the evening with Salah and evening Adhkar.",
        isFard = true,
    ),
    ISHA(
        key = "ISHA",
        englishName = "Isha",
        arabicName = "العشاء",
        rakaatInfo = "4 Fard • 2 Sunnah • Witr",
        reminderReflection = "Close your night with Isha and Witr so your sleep rests in peace and remembrance.",
        isFard = true,
    ),
    ;

    companion object {
        fun fromKey(key: String?): PrayerName? = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
        val fardPrayers: List<PrayerName> = entries.filter { it.isFard }
    }
}

enum class PrayerCalcMethod(
    val id: String,
    val displayName: String,
    val shortName: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int? = null,
) {
    MWL("MWL", "Muslim World League", "MWL", 18.0, 17.0),
    UMM_AL_QURA("UMM_AL_QURA", "Umm al-Qura (Makkah)", "Makkah", 18.5, null, 90),
    ISNA("ISNA", "ISNA (North America)", "ISNA", 15.0, 15.0),
    EGYPT("EGYPT", "Egyptian General Authority", "Egypt", 19.5, 17.5),
    KARACHI("KARACHI", "Univ. of Islamic Sciences, Karachi", "Karachi", 18.0, 18.0),
    ;

    companion object {
        fun fromId(id: String?): PrayerCalcMethod =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MWL
    }
}

enum class AsrSchool(
    val id: String,
    val displayName: String,
    val shadowFactor: Double,
) {
    SHAFI("SHAFI", "Shafi'i / Standard (1x)", 1.0),
    HANAFI("HANAFI", "Hanafi (2x shadow)", 2.0),
    ;

    companion object {
        fun fromId(id: String?): AsrSchool =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SHAFI
    }
}

data class PrayerCityPreset(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
)

data class PrayerEntry(
    val prayer: PrayerName,
    val hour: Int,
    val minute: Int,
    val triggerMillis: Long,
)

data class HijriDateInfo(
    val day: Int,
    val monthNumber: Int,
    val year: Int,
    val englishMonth: String,
    val arabicMonth: String,
    val formattedEnglish: String,
    val formattedArabic: String,
)

data class DailyPrayerSchedule(
    val locationLabel: String,
    val latitude: Double,
    val longitude: Double,
    val method: PrayerCalcMethod,
    val asrSchool: AsrSchool,
    val hijri: HijriDateInfo,
    val entries: List<PrayerEntry>,
    val currentPrayer: PrayerName,
    val currentStartedMillis: Long,
    val nextPrayer: PrayerEntry,
)

data class FajrTimeResult(
    val hour: Int,
    val minute: Int,
    val timeZoneId: String,
    val cityHint: String,
    val triggerMillis: Long,
)

/**
 * Full astronomical 5-prayer + Sunrise calculator and Hijri date formatter.
 */
object PrayerTimeCalculator {

    val cityPresets: List<PrayerCityPreset> = listOf(
        PrayerCityPreset("Makkah, Saudi Arabia", 21.3891, 39.8579, "Asia/Riyadh"),
        PrayerCityPreset("Madinah, Saudi Arabia", 24.5247, 39.5692, "Asia/Riyadh"),
        PrayerCityPreset("Dhaka, Bangladesh", 23.8103, 90.4125, "Asia/Dhaka"),
        PrayerCityPreset("Cairo, Egypt", 30.0444, 31.2357, "Africa/Cairo"),
        PrayerCityPreset("Istanbul, Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
        PrayerCityPreset("Dubai, UAE", 25.2048, 55.2708, "Asia/Dubai"),
        PrayerCityPreset("Riyadh, Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh"),
        PrayerCityPreset("Doha, Qatar", 25.2854, 51.5310, "Asia/Qatar"),
        PrayerCityPreset("Jerusalem", 31.7683, 35.2137, "Asia/Jerusalem"),
        PrayerCityPreset("Karachi, Pakistan", 24.8607, 67.0011, "Asia/Karachi"),
        PrayerCityPreset("Kolkata, India", 22.5726, 88.3639, "Asia/Kolkata"),
        PrayerCityPreset("Jakarta, Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
        PrayerCityPreset("Kuala Lumpur, Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        PrayerCityPreset("London, UK", 51.5074, -0.1278, "Europe/London"),
        PrayerCityPreset("Paris, France", 48.8566, 2.3522, "Europe/Paris"),
        PrayerCityPreset("New York, USA", 40.7128, -74.0060, "America/New_York"),
        PrayerCityPreset("Toronto, Canada", 43.6532, -79.3832, "America/Toronto"),
        PrayerCityPreset("Los Angeles, USA", 34.0522, -118.2437, "America/Los_Angeles"),
        PrayerCityPreset("Sydney, Australia", -33.8688, 151.2093, "Australia/Sydney"),
        PrayerCityPreset("Tokyo, Japan", 35.6762, 139.6503, "Asia/Tokyo"),
    )

    private data class CityCoord(val lat: Double, val lon: Double, val label: String)

    private val tzCoords = mapOf(
        "Asia/Dhaka" to CityCoord(23.8103, 90.4125, "Dhaka, Bangladesh"),
        "Asia/Dacca" to CityCoord(23.8103, 90.4125, "Dhaka, Bangladesh"),
        "Asia/Kolkata" to CityCoord(22.5726, 88.3639, "Kolkata, India"),
        "Asia/Calcutta" to CityCoord(22.5726, 88.3639, "Kolkata, India"),
        "Asia/Karachi" to CityCoord(24.8607, 67.0011, "Karachi, Pakistan"),
        "Asia/Riyadh" to CityCoord(24.7136, 46.6753, "Riyadh, Saudi Arabia"),
        "Asia/Dubai" to CityCoord(25.2048, 55.2708, "Dubai, UAE"),
        "Asia/Qatar" to CityCoord(25.2854, 51.5310, "Doha, Qatar"),
        "Asia/Kuwait" to CityCoord(29.3759, 47.9774, "Kuwait City"),
        "Asia/Muscat" to CityCoord(23.5880, 58.3829, "Muscat, Oman"),
        "Asia/Jakarta" to CityCoord(-6.2088, 106.8456, "Jakarta, Indonesia"),
        "Asia/Kuala_Lumpur" to CityCoord(3.1390, 101.6869, "Kuala Lumpur, Malaysia"),
        "Asia/Singapore" to CityCoord(1.3521, 103.8198, "Singapore"),
        "Asia/Istanbul" to CityCoord(41.0082, 28.9784, "Istanbul, Turkey"),
        "Europe/Istanbul" to CityCoord(41.0082, 28.9784, "Istanbul, Turkey"),
        "Africa/Cairo" to CityCoord(30.0444, 31.2357, "Cairo, Egypt"),
        "Asia/Jerusalem" to CityCoord(31.7683, 35.2137, "Jerusalem"),
        "Europe/London" to CityCoord(51.5074, -0.1278, "London, UK"),
        "Europe/Paris" to CityCoord(48.8566, 2.3522, "Paris, France"),
        "Europe/Berlin" to CityCoord(52.5200, 13.4050, "Berlin, Germany"),
        "America/New_York" to CityCoord(40.7128, -74.0060, "New York, USA"),
        "America/Chicago" to CityCoord(41.8781, -87.6298, "Chicago, USA"),
        "America/Denver" to CityCoord(39.7392, -104.9903, "Denver, USA"),
        "America/Los_Angeles" to CityCoord(34.0522, -118.2437, "Los Angeles, USA"),
        "America/Toronto" to CityCoord(43.6532, -79.3832, "Toronto, Canada"),
        "Australia/Sydney" to CityCoord(-33.8688, 151.2093, "Sydney, Australia"),
        "Asia/Tokyo" to CityCoord(35.6762, 139.6503, "Tokyo, Japan"),
    )

    private val hijriMonthsEnglish = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah",
    )

    private val hijriMonthsArabic = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun resolveDefaultCoords(tz: TimeZone = TimeZone.getDefault()): Triple<Double, Double, String> {
        tzCoords[tz.id]?.let { return Triple(it.lat, it.lon, it.label) }
        val offsetHours = tz.getOffset(System.currentTimeMillis()) / 3_600_000.0
        val estimatedLon = (offsetHours * 15.0).coerceIn(-180.0, 180.0)
        val fallbackLabel = tz.id.substringAfterLast('/').replace('_', ' ').ifBlank { "Local Timezone" }
        return Triple(25.0, estimatedLon, fallbackLabel)
    }

    fun getHijriDate(nowMs: Long = System.currentTimeMillis(), tz: TimeZone = TimeZone.getDefault()): HijriDateInfo {
        val (hYear, hMonthZero, hDay) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val ic = IslamicCalendar(android.icu.util.TimeZone.getTimeZone(tz.id)).apply {
                calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
                timeInMillis = nowMs
            }
            Triple(
                ic.get(IslamicCalendar.YEAR),
                ic.get(IslamicCalendar.MONTH).coerceIn(0, 11),
                ic.get(IslamicCalendar.DAY_OF_MONTH),
            )
        } else {
            // Simple fallback (minSdk is 24 so API 24+ branch always runs)
            Triple(1448, 0, 1)
        }
        val enMonth = hijriMonthsEnglish[hMonthZero]
        val arMonth = hijriMonthsArabic[hMonthZero]
        val arDay = toArabicDigits(hDay.toString())
        val arYear = toArabicDigits(hYear.toString())
        return HijriDateInfo(
            day = hDay,
            monthNumber = hMonthZero + 1,
            year = hYear,
            englishMonth = enMonth,
            arabicMonth = arMonth,
            formattedEnglish = "$hDay $enMonth $hYear AH",
            formattedArabic = "$arDay $arMonth $arYear هـ",
        )
    }

    private fun toArabicDigits(input: String): String {
        val arabic = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return buildString {
            for (c in input) {
                if (c in '0'..'9') append(arabic[c - '0']) else append(c)
            }
        }
    }

    fun computeSchedule(
        nowMs: Long = System.currentTimeMillis(),
        latitude: Double? = null,
        longitude: Double? = null,
        cityName: String? = null,
        method: PrayerCalcMethod = PrayerCalcMethod.MWL,
        asrSchool: AsrSchool = AsrSchool.SHAFI,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): DailyPrayerSchedule {
        val (defLat, defLon, defLabel) = resolveDefaultCoords(timeZone)
        val lat = latitude ?: defLat
        val lon = longitude ?: defLon
        val label = cityName?.takeIf { it.isNotBlank() } ?: defLabel

        val today = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        val todayEntries = computeDayEntries(today, lat, lon, timeZone, method, asrSchool)

        val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayEntries = computeDayEntries(yesterday, lat, lon, timeZone, method, asrSchool)

        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowEntries = computeDayEntries(tomorrow, lat, lon, timeZone, method, asrSchool)

        // Find the next upcoming entry from todayEntries or tomorrow's Fajr
        val nextEntry = todayEntries.firstOrNull { it.triggerMillis > nowMs } ?: tomorrowEntries.first()

        // Find current active prayer window
        val passedToday = todayEntries.lastOrNull { it.triggerMillis <= nowMs }
        val currentPrayer: PrayerName
        val currentStartMs: Long
        if (passedToday != null) {
            currentPrayer = passedToday.prayer
            currentStartMs = passedToday.triggerMillis
        } else {
            val yestIsha = yesterdayEntries.last()
            currentPrayer = yestIsha.prayer
            currentStartMs = yestIsha.triggerMillis
        }

        return DailyPrayerSchedule(
            locationLabel = label,
            latitude = lat,
            longitude = lon,
            method = method,
            asrSchool = asrSchool,
            hijri = getHijriDate(nowMs, timeZone),
            entries = todayEntries,
            currentPrayer = currentPrayer,
            currentStartedMillis = currentStartMs,
            nextPrayer = nextEntry,
        )
    }

    fun computeNextTriggerForPrayer(
        prayer: PrayerName,
        nowMs: Long = System.currentTimeMillis(),
        latitude: Double? = null,
        longitude: Double? = null,
        method: PrayerCalcMethod = PrayerCalcMethod.MWL,
        asrSchool: AsrSchool = AsrSchool.SHAFI,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): PrayerEntry {
        val (defLat, defLon, _) = resolveDefaultCoords(timeZone)
        val lat = latitude ?: defLat
        val lon = longitude ?: defLon

        val today = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        val todayEntry = computeDayEntries(today, lat, lon, timeZone, method, asrSchool)
            .first { it.prayer == prayer }
        if (todayEntry.triggerMillis > nowMs + 15_000L) {
            return todayEntry
        }
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        return computeDayEntries(tomorrow, lat, lon, timeZone, method, asrSchool)
            .first { it.prayer == prayer }
    }

    fun computeNextFajr(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): FajrTimeResult {
        val (_, _, label) = resolveDefaultCoords(timeZone)
        val next = computeNextTriggerForPrayer(PrayerName.FAJR, nowMs = nowMs, timeZone = timeZone)
        return FajrTimeResult(
            hour = next.hour,
            minute = next.minute,
            timeZoneId = timeZone.id,
            cityHint = label,
            triggerMillis = next.triggerMillis,
        )
    }

    private fun computeDayEntries(
        dateCal: Calendar,
        lat: Double,
        lon: Double,
        tz: TimeZone,
        method: PrayerCalcMethod,
        asrSchool: AsrSchool,
    ): List<PrayerEntry> {
        val year = dateCal.get(Calendar.YEAR)
        val month = dateCal.get(Calendar.MONTH) + 1
        val day = dateCal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = tz.getOffset(dateCal.timeInMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - lon / (15.0 * 24.0)
        val (declRad, eqTimeHours) = sunPosition(jd)

        val dhuhrHours = 12.0 + tzOffsetHours - lon / 15.0 - eqTimeHours

        val sunriseHours = dhuhrHours - hourAngleHours(lat, declRad, 90.833)
        val sunsetHours = dhuhrHours + hourAngleHours(lat, declRad, 90.833)
        val fajrHours = dhuhrHours - hourAngleHours(lat, declRad, 90.0 + method.fajrAngle)

        val asrHours = dhuhrHours + asrHourAngleHours(lat, declRad, asrSchool.shadowFactor)

        val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
            sunsetHours + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            val angle = method.ishaAngle ?: 17.0
            dhuhrHours + hourAngleHours(lat, declRad, 90.0 + angle)
        }

        return listOf(
            buildEntry(PrayerName.FAJR, dateCal, fajrHours),
            buildEntry(PrayerName.SUNRISE, dateCal, sunriseHours),
            buildEntry(PrayerName.DHUHR, dateCal, dhuhrHours + (1.0 / 60.0)), // 1 min safety margin after zenith
            buildEntry(PrayerName.ASR, dateCal, asrHours),
            buildEntry(PrayerName.MAGHRIB, dateCal, sunsetHours + (1.0 / 60.0)),
            buildEntry(PrayerName.ISHA, dateCal, ishaHours),
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = degToRad(fixAngle(357.529 + 0.98560028 * d))
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = degToRad(fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g)))
        val e = degToRad(23.439 - 0.00000036 * d)

        val ra = radToDeg(kotlin.math.atan2(cos(e) * sin(l), cos(l))) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asin(sin(e) * sin(l))
        return decl to eqt
    }

    private fun hourAngleHours(latDeg: Double, declRad: Double, zenithDeg: Double): Double {
        val latRad = degToRad(latDeg.coerceIn(-65.0, 65.0))
        val cosH = ((cos(degToRad(zenithDeg)) - sin(latRad) * sin(declRad)) /
            (cos(latRad) * cos(declRad))).coerceIn(-0.9999, 0.9999)
        return radToDeg(acos(cosH)) / 15.0
    }

    private fun asrHourAngleHours(latDeg: Double, declRad: Double, shadowFactor: Double): Double {
        val latRad = degToRad(latDeg.coerceIn(-65.0, 65.0))
        val targetAlt = atan(1.0 / (shadowFactor + tan(abs(latRad - declRad))))
        val cosH = ((sin(targetAlt) - sin(latRad) * sin(declRad)) /
            (cos(latRad) * cos(declRad))).coerceIn(-0.9999, 0.9999)
        return radToDeg(acos(cosH)) / 15.0
    }

    private fun degToRad(deg: Double): Double = deg * PI / 180.0
    private fun radToDeg(rad: Double): Double = rad * 180.0 / PI

    private fun fixAngle(a: Double): Double {
        var r = a % 360.0
        if (r < 0) r += 360.0
        return r
    }

    private fun fixHour(h: Double): Double {
        var r = h % 24.0
        if (r < 0) r += 24.0
        return r
    }

    private fun buildEntry(prayer: PrayerName, dateCal: Calendar, rawHours: Double): PrayerEntry {
        val totalMinutes = ((fixHour(rawHours) * 60.0) + 0.5).toInt().coerceIn(0, 23 * 60 + 59)
        val hour = totalMinutes / 60
        val minute = totalMinutes % 60
        val cal = (dateCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return PrayerEntry(
            prayer = prayer,
            hour = hour,
            minute = minute,
            triggerMillis = cal.timeInMillis,
        )
    }
}
