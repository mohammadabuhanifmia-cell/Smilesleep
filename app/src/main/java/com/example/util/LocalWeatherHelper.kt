package com.example.util

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherMood {
    SNOW_WINTER,
    RAIN,
    STORM,
    FOG_MIST,
    HOT_SUN,
    CLEAR_SUN,
    CLEAR_NIGHT,
    CLOUDY,
}

@Immutable
data class LocalWeatherSnapshot(
    val cityName: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val conditionLabel: String,
    val mood: WeatherMood,
    val updatedAtMs: Long,
    val fromGps: Boolean,
    val sunriseLabel: String = "",
    val sunsetLabel: String = "",
    val sunriseHour: Float = 6.5f,
    val sunsetHour: Float = 18.0f,
)

object LocalWeatherHelper {
    private const val PREFS_NAME = "smilesleep_weather_cache"
    private const val KEY_JSON = "last_weather_json"
    private const val CACHE_TTL_MS = 20 * 60 * 1000L // 20 minutes

    fun readCached(context: Context): LocalWeatherSnapshot? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val code = o.getInt("weatherCode")
            val temp = o.getDouble("temperatureC")
            val isDay = o.optBoolean("isDay", true)
            LocalWeatherSnapshot(
                cityName = o.optString("cityName", "Local Area"),
                temperatureC = temp,
                feelsLikeC = o.optDouble("feelsLikeC", temp),
                humidityPercent = o.optInt("humidityPercent", 0),
                windKmh = o.optDouble("windKmh", 0.0),
                weatherCode = code,
                isDay = isDay,
                conditionLabel = describeWmoCode(code),
                mood = classifyMood(code, temp, isDay),
                updatedAtMs = o.optLong("updatedAtMs", 0L),
                fromGps = o.optBoolean("fromGps", false),
                sunriseLabel = o.optString("sunriseLabel", ""),
                sunsetLabel = o.optString("sunsetLabel", ""),
                sunriseHour = o.optDouble("sunriseHour", 6.5).toFloat(),
                sunsetHour = o.optDouble("sunsetHour", 18.0).toFloat(),
            )
        }.getOrNull()
    }

    private fun saveCache(context: Context, snap: LocalWeatherSnapshot) {
        val o = JSONObject().apply {
            put("cityName", snap.cityName)
            put("temperatureC", snap.temperatureC)
            put("feelsLikeC", snap.feelsLikeC)
            put("humidityPercent", snap.humidityPercent)
            put("windKmh", snap.windKmh)
            put("weatherCode", snap.weatherCode)
            put("isDay", snap.isDay)
            put("updatedAtMs", snap.updatedAtMs)
            put("fromGps", snap.fromGps)
            put("sunriseLabel", snap.sunriseLabel)
            put("sunsetLabel", snap.sunsetLabel)
            put("sunriseHour", snap.sunriseHour.toDouble())
            put("sunsetHour", snap.sunsetHour.toDouble())
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, o.toString())
            .apply()
    }

    /**
     * Fetches accurate live local weather using the zero-key Open-Meteo HTTPS API.
     * Reuses PrayerLocationHelper when location permission is granted; otherwise falls
     * back cleanly to the user's saved Prayer city coordinates if configured.
     */
    suspend fun fetchLocalWeather(
        context: Context,
        fallbackLat: Double?,
        fallbackLon: Double?,
        fallbackCity: String?,
        forceRefresh: Boolean = false,
    ): Result<LocalWeatherSnapshot> = withContext(Dispatchers.IO) {
        val cached = readCached(context)
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && now - cached.updatedAtMs < CACHE_TTL_MS) {
            return@withContext Result.success(cached)
        }

        val hasPerm = PrayerLocationHelper.hasLocationPermission(context)
        val place = when {
            hasPerm -> PrayerLocationHelper.detectCurrentPlace(context)
            fallbackLat != null && fallbackLon != null && !fallbackCity.isNullOrBlank() ->
                DetectedPrayerPlace(fallbackLat, fallbackLon, fallbackCity, fromGps = false)
            else -> return@withContext if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(IllegalStateException("Location permission needed for local weather."))
            }
        }

        runCatching {
            val latStr = String.format(Locale.US, "%.4f", place.latitude)
            val lonStr = String.format(Locale.US, "%.4f", place.longitude)
            val url = URL(
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$latStr&longitude=$lonStr" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                    "&daily=sunrise,sunset&forecast_days=1" +
                    "&timezone=auto",
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    error("Weather service returned HTTP ${conn.responseCode}")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val current = root.getJSONObject("current")
                val temp = current.getDouble("temperature_2m")
                val feelsLike = current.optDouble("apparent_temperature", temp)
                val humidity = current.optInt("relative_humidity_2m", 0)
                val wind = current.optDouble("wind_speed_10m", 0.0)
                val code = current.optInt("weather_code", 0)
                val isDay = current.optInt("is_day", 1) == 1

                val daily = root.optJSONObject("daily")
                val sunriseIso = daily?.optJSONArray("sunrise")?.optString(0).orEmpty()
                val sunsetIso = daily?.optJSONArray("sunset")?.optString(0).orEmpty()
                val sunrisePair = parseIsoTime(sunriseIso, 6.5f)
                val sunsetPair = parseIsoTime(sunsetIso, 18.0f)

                val snap = LocalWeatherSnapshot(
                    cityName = place.cityName,
                    temperatureC = temp,
                    feelsLikeC = feelsLike,
                    humidityPercent = humidity,
                    windKmh = wind,
                    weatherCode = code,
                    isDay = isDay,
                    conditionLabel = describeWmoCode(code),
                    mood = classifyMood(code, temp, isDay),
                    updatedAtMs = now,
                    fromGps = place.fromGps,
                    sunriseLabel = sunrisePair.first,
                    sunsetLabel = sunsetPair.first,
                    sunriseHour = sunrisePair.second,
                    sunsetHour = sunsetPair.second,
                )
                saveCache(context, snap)
                snap
            } finally {
                conn.disconnect()
            }
        }.recoverCatching { err ->
            cached ?: throw err
        }
    }

    fun formatTempC(tempC: Double): String = "${tempC.roundToInt()}°C"

    private fun isWinterMonth(): Boolean {
        val month = Calendar.getInstance().get(Calendar.MONTH)
        return month == Calendar.DECEMBER || month == Calendar.JANUARY || month == Calendar.FEBRUARY
    }

    fun describeWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mostly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy & Misty"
        51, 53, 55 -> "Light Drizzle"
        56, 57 -> "Freezing Drizzle"
        61, 63, 65 -> "Rainy"
        66, 67 -> "Freezing Rain"
        71, 73, 75, 77 -> "Snowfall"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Calm Sky"
    }

    private fun parseIsoTime(iso: String, fallbackHour: Float): Pair<String, Float> {
        val timePart = iso.substringAfter('T', "")
        val hm = timePart.split(":")
        if (hm.size >= 2) {
            val h = hm[0].toIntOrNull()
            val m = hm[1].toIntOrNull()
            if (h != null && m != null && h in 0..23 && m in 0..59) {
                val ampm = if (h >= 12) "PM" else "AM"
                val h12 = when {
                    h == 0 -> 12
                    h > 12 -> h - 12
                    else -> h
                }
                val label = String.format(Locale.US, "%d:%02d %s", h12, m, ampm)
                return label to (h + m / 60f)
            }
        }
        val fh = fallbackHour.toInt()
        val fm = ((fallbackHour - fh) * 60f).roundToInt()
        val ampm = if (fh >= 12) "PM" else "AM"
        val h12 = if (fh == 0) 12 else if (fh > 12) fh - 12 else fh
        return String.format(Locale.US, "%d:%02d %s", h12, fm, ampm) to fallbackHour
    }

    /**
     * Gentle seasonal atmosphere used ONLY for HomeScreen visual ambiance when live
     * weather has not yet been fetched (never displayed as fake city/temp data).
     */
    fun seasonalFallbackMood(): WeatherMood {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return when {
            isWinterMonth() -> WeatherMood.SNOW_WINTER
            hour !in 6..17 -> WeatherMood.CLEAR_NIGHT
            cal.get(Calendar.MONTH) in Calendar.JUNE..Calendar.AUGUST && hour in 11..16 -> WeatherMood.HOT_SUN
            else -> WeatherMood.CLEAR_SUN
        }
    }

    fun classifyMood(code: Int, tempC: Double, isDay: Boolean): WeatherMood = when {
        code in listOf(71, 73, 75, 77, 85, 86, 56, 57, 66, 67) -> WeatherMood.SNOW_WINTER
        code in listOf(95, 96, 99) -> WeatherMood.STORM
        code in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82) -> WeatherMood.RAIN
        code in listOf(45, 48) -> WeatherMood.FOG_MIST
        tempC >= 30.0 -> WeatherMood.HOT_SUN
        tempC <= 12.0 || (isWinterMonth() && tempC <= 22.0) -> WeatherMood.SNOW_WINTER
        code in listOf(0, 1) && isDay -> WeatherMood.CLEAR_SUN
        code in listOf(0, 1) && !isDay -> WeatherMood.CLEAR_NIGHT
        else -> WeatherMood.CLOUDY
    }
}
