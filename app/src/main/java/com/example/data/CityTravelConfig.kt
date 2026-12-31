package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val FUEL_PERCENT_PER_KM = 0.1 // 1% fuel per 10 km
const val HIGHWAY_ROAD_FACTOR = 1.22
const val EARTH_RADIUS_KM = 6371.0
const val MIN_JOURNEY_DURATION_MS = 60_000L

data class CitySpec(
    val name: String,
    val countryCode: String,
    val lat: Double,
    val lon: Double,
    val isCapital: Boolean = false,
    val tagline: String = "",
)

data class TravelCarSpec(
    val id: String,
    val name: String,
    val brand: String,
    val imageUrl: String,
    val sperxPrice: Long,
    val cruisingSpeedKmh: Int,
    val tankLiters: Int,
    val tagline: String,
)

data class TravelFuelSpec(
    val id: String,
    val name: String,
    val imageUrl: String,
    val sperxPer10Pct: Long,
    val subtitle: String,
)

enum class JourneyStatus {
    TRAVELLING,
    STOPPED,
    OUT_OF_FUEL,
    RETURNING,
    ARRIVED,
}

data class JourneyProgressSnapshot(
    val fraction: Float,
    val distanceTravelledKm: Double,
    val remainingDistanceKm: Double,
    val elapsedMs: Long,
    val remainingMs: Long,
    val etaTimestampMs: Long,
    val outOfFuelTimestampMs: Long?,
    val fuelRemainingPct: Double,
    val fuelUsedSoFarPct: Double,
    val hasArrived: Boolean,
    val hasRunOutOfFuel: Boolean,
    val status: JourneyStatus,
)

data class ActiveCityJourney(
    val id: String,
    val countryCode: String,
    val fromCity: String,
    val toCity: String,
    val fromLat: Double,
    val fromLon: Double,
    val toLat: Double,
    val toLon: Double,
    val carId: String,
    val carName: String,
    val carImageUrl: String,
    val cruisingSpeedKmh: Int,
    val totalDistanceKm: Double,
    val fuelUsedPct: Double,
    val startTimeMs: Long,
    val durationMs: Long,
    val arrivalNotified: Boolean = false,
    val outOfFuelNotified: Boolean = false,
    val originCityName: String = fromCity,
    val originLat: Double = fromLat,
    val originLon: Double = fromLon,
    val isReturning: Boolean = false,
    val isStopped: Boolean = false,
    val distanceDoneBeforeSegmentKm: Double = 0.0,
    val fuelAtSegmentStartPct: Double = 100.0,
    val fuelUsedBeforeSegmentPct: Double = 0.0,
    val segmentStartTimeMs: Long = startTimeMs,
    val stoppedAtMs: Long = 0L,
) {
    private val kmPerMs: Double
        get() = totalDistanceKm.coerceAtLeast(0.0) / durationMs.coerceAtLeast(1L).toDouble()

    private val remainingAtSegmentStartKm: Double
        get() = (totalDistanceKm - distanceDoneBeforeSegmentKm).coerceIn(0.0, totalDistanceKm.coerceAtLeast(0.0))

    private val remainingFuelNeededPct: Double
        get() = remainingAtSegmentStartKm * FUEL_PERCENT_PER_KM

    val willRunOutOfFuel: Boolean
        get() = (fuelAtSegmentStartPct.coerceIn(0.0, 100.0) + 0.0001) < remainingFuelNeededPct

    private val maxSegmentDistanceKm: Double
        get() {
            val fuelKm = (fuelAtSegmentStartPct.coerceIn(0.0, 100.0) / FUEL_PERCENT_PER_KM).coerceAtLeast(0.0)
            return if (willRunOutOfFuel) fuelKm.coerceAtMost(remainingAtSegmentStartKm) else remainingAtSegmentStartKm
        }

    private val maxSegmentDurationMs: Long
        get() {
            val rate = kmPerMs
            val dist = maxSegmentDistanceKm
            if (rate <= 0.0 || dist <= 0.0001) return 0L
            return (dist / rate).toLong().coerceAtLeast(1_000L)
        }

    val nextArrivalTimestampMs: Long?
        get() = if (isStopped || willRunOutOfFuel) null else segmentStartTimeMs + maxSegmentDurationMs

    val nextOutOfFuelTimestampMs: Long?
        get() = if (isStopped || !willRunOutOfFuel) null else segmentStartTimeMs + maxSegmentDurationMs

    val endTimeMs: Long
        get() = nextArrivalTimestampMs ?: Long.MAX_VALUE

    fun computeSnapshot(nowMs: Long): JourneyProgressSnapshot {
        val safeTotalKm = totalDistanceKm.coerceAtLeast(0.001)
        val rate = kmPerMs
        if (isStopped) {
            val travelled = distanceDoneBeforeSegmentKm.coerceIn(0.0, totalDistanceKm)
            val remKm = (totalDistanceKm - travelled).coerceAtLeast(0.0)
            val frac = (travelled / safeTotalKm).toFloat().coerceIn(0f, 1f)
            val fuelRem = fuelAtSegmentStartPct.coerceIn(0.0, 100.0)
            val fuelUsed = fuelUsedBeforeSegmentPct.coerceAtLeast(0.0)
            val remMs = if (rate > 0.0) (remKm / rate).toLong().coerceAtLeast(0L) else 0L
            val outOfFuel = fuelRem <= 0.05 && remKm > 0.05
            return JourneyProgressSnapshot(
                fraction = frac,
                distanceTravelledKm = travelled,
                remainingDistanceKm = remKm,
                elapsedMs = (stoppedAtMs - startTimeMs).coerceAtLeast(0L),
                remainingMs = remMs,
                etaTimestampMs = 0L,
                outOfFuelTimestampMs = null,
                fuelRemainingPct = fuelRem,
                fuelUsedSoFarPct = fuelUsed,
                hasArrived = false,
                hasRunOutOfFuel = outOfFuel,
                status = if (outOfFuel) JourneyStatus.OUT_OF_FUEL else JourneyStatus.STOPPED,
            )
        }

        val segDur = maxSegmentDurationMs
        val segLimitEnd = segmentStartTimeMs + segDur
        val elapsedSeg = (nowMs - segmentStartTimeMs).coerceIn(0L, segDur)
        val atLimit = nowMs >= segLimitEnd
        val kmInSeg = if (atLimit) {
            maxSegmentDistanceKm
        } else {
            (elapsedSeg.toDouble() * rate).coerceIn(0.0, maxSegmentDistanceKm)
        }
        val travelled = (distanceDoneBeforeSegmentKm + kmInSeg).coerceIn(0.0, totalDistanceKm)
        val remKm = (totalDistanceKm - travelled).coerceIn(0.0, totalDistanceKm)
        val frac = (travelled / safeTotalKm).toFloat().coerceIn(0f, 1f)
        val fuelBurnedSeg = kmInSeg * FUEL_PERCENT_PER_KM
        val arrived = !willRunOutOfFuel && atLimit
        val outOfFuel = willRunOutOfFuel && atLimit
        val fuelRem = if (outOfFuel) {
            0.0
        } else {
            (fuelAtSegmentStartPct - fuelBurnedSeg).coerceIn(0.0, 100.0)
        }
        val fuelUsed = (fuelUsedBeforeSegmentPct + fuelBurnedSeg).coerceAtLeast(0.0)
        val remMs = if (arrived) {
            0L
        } else if (rate > 0.0) {
            (remKm / rate).toLong().coerceAtLeast(0L)
        } else {
            0L
        }
        val status = when {
            arrived -> JourneyStatus.ARRIVED
            outOfFuel -> JourneyStatus.OUT_OF_FUEL
            isReturning -> JourneyStatus.RETURNING
            else -> JourneyStatus.TRAVELLING
        }
        return JourneyProgressSnapshot(
            fraction = if (arrived) 1f else frac,
            distanceTravelledKm = if (arrived) totalDistanceKm else travelled,
            remainingDistanceKm = if (arrived) 0.0 else remKm,
            elapsedMs = (nowMs - startTimeMs).coerceAtLeast(0L),
            remainingMs = remMs,
            etaTimestampMs = if (!willRunOutOfFuel) segLimitEnd else 0L,
            outOfFuelTimestampMs = if (willRunOutOfFuel) segLimitEnd else null,
            fuelRemainingPct = fuelRem,
            fuelUsedSoFarPct = fuelUsed,
            hasArrived = arrived,
            hasRunOutOfFuel = outOfFuel,
            status = status,
        )
    }

    fun pauseAt(nowMs: Long): ActiveCityJourney {
        val snap = computeSnapshot(nowMs)
        if (snap.hasArrived) return this
        return copy(
            isStopped = true,
            distanceDoneBeforeSegmentKm = snap.distanceTravelledKm,
            fuelAtSegmentStartPct = snap.fuelRemainingPct,
            fuelUsedBeforeSegmentPct = snap.fuelUsedSoFarPct,
            stoppedAtMs = nowMs,
        )
    }

    fun refuelInPlace(addedPct: Double, nowMs: Long): ActiveCityJourney {
        val snap = computeSnapshot(nowMs)
        val newFuel = (snap.fuelRemainingPct + addedPct).coerceIn(0.0, 100.0)
        val freezePaused = isStopped || snap.hasRunOutOfFuel
        return copy(
            isStopped = freezePaused,
            distanceDoneBeforeSegmentKm = snap.distanceTravelledKm,
            fuelAtSegmentStartPct = newFuel,
            fuelUsedBeforeSegmentPct = snap.fuelUsedSoFarPct,
            segmentStartTimeMs = nowMs,
            stoppedAtMs = if (freezePaused) nowMs else 0L,
            outOfFuelNotified = false,
        )
    }

    fun resumeAt(nowMs: Long): ActiveCityJourney {
        val snap = computeSnapshot(nowMs)
        if (snap.hasArrived || snap.fuelRemainingPct <= 0.05) return this
        return copy(
            isStopped = false,
            distanceDoneBeforeSegmentKm = snap.distanceTravelledKm,
            fuelAtSegmentStartPct = snap.fuelRemainingPct,
            fuelUsedBeforeSegmentPct = snap.fuelUsedSoFarPct,
            segmentStartTimeMs = nowMs,
            stoppedAtMs = 0L,
            outOfFuelNotified = false,
        )
    }

    fun reverseToOriginAt(nowMs: Long): ActiveCityJourney {
        val snap = computeSnapshot(nowMs)
        val distToOriginKm = snap.distanceTravelledKm.coerceAtLeast(1.0)
        val interpLat = fromLat + (toLat - fromLat) * snap.fraction.toDouble()
        val interpLon = fromLon + (toLon - fromLon) * snap.fraction.toDouble()
        val returnDurationMs = CityTravelCatalog.estimatedDurationMs(distToOriginKm, cruisingSpeedKmh)
        val returnFuelNeeded = CityTravelCatalog.requiredFuelPercent(distToOriginKm)
        val startPausedOutOfFuel = snap.fuelRemainingPct <= 0.05
        return copy(
            fromCity = "En route ($toCity Rd)",
            toCity = originCityName,
            fromLat = interpLat,
            fromLon = interpLon,
            toLat = originLat,
            toLon = originLon,
            totalDistanceKm = distToOriginKm,
            fuelUsedPct = returnFuelNeeded,
            startTimeMs = nowMs,
            durationMs = returnDurationMs,
            arrivalNotified = false,
            outOfFuelNotified = false,
            isReturning = true,
            isStopped = startPausedOutOfFuel,
            distanceDoneBeforeSegmentKm = 0.0,
            fuelAtSegmentStartPct = snap.fuelRemainingPct,
            fuelUsedBeforeSegmentPct = 0.0,
            segmentStartTimeMs = nowMs,
            stoppedAtMs = if (startPausedOutOfFuel) nowMs else 0L,
        )
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("countryCode", countryCode)
        put("fromCity", fromCity)
        put("toCity", toCity)
        put("fromLat", fromLat)
        put("fromLon", fromLon)
        put("toLat", toLat)
        put("toLon", toLon)
        put("carId", carId)
        put("carName", carName)
        put("carImageUrl", carImageUrl)
        put("cruisingSpeedKmh", cruisingSpeedKmh)
        put("totalDistanceKm", totalDistanceKm)
        put("fuelUsedPct", fuelUsedPct)
        put("startTimeMs", startTimeMs)
        put("durationMs", durationMs)
        put("arrivalNotified", arrivalNotified)
        put("outOfFuelNotified", outOfFuelNotified)
        put("originCityName", originCityName)
        put("originLat", originLat)
        put("originLon", originLon)
        put("isReturning", isReturning)
        put("isStopped", isStopped)
        put("distanceDoneBeforeSegmentKm", distanceDoneBeforeSegmentKm)
        put("fuelAtSegmentStartPct", fuelAtSegmentStartPct)
        put("fuelUsedBeforeSegmentPct", fuelUsedBeforeSegmentPct)
        put("segmentStartTimeMs", segmentStartTimeMs)
        put("stoppedAtMs", stoppedAtMs)
    }

    companion object {
        fun fromJsonString(raw: String): ActiveCityJourney? {
            if (raw.isBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val id = obj.optString("id").trim()
                val toCity = obj.optString("toCity").trim()
                if (id.isEmpty() || toCity.isEmpty()) return null
                val fromCity = obj.optString("fromCity", "").trim()
                val fromLat = obj.optDouble("fromLat", 0.0)
                val fromLon = obj.optDouble("fromLon", 0.0)
                val startMs = obj.optLong("startTimeMs", 0L)
                ActiveCityJourney(
                    id = id,
                    countryCode = obj.optString("countryCode", "US").trim().uppercase(),
                    fromCity = fromCity,
                    toCity = toCity,
                    fromLat = fromLat,
                    fromLon = fromLon,
                    toLat = obj.optDouble("toLat", 0.0),
                    toLon = obj.optDouble("toLon", 0.0),
                    carId = obj.optString("carId", "").trim(),
                    carName = obj.optString("carName", "").trim(),
                    carImageUrl = obj.optString("carImageUrl", "").trim(),
                    cruisingSpeedKmh = obj.optInt("cruisingSpeedKmh", 110).coerceIn(60, 220),
                    totalDistanceKm = obj.optDouble("totalDistanceKm", 50.0).coerceAtLeast(1.0),
                    fuelUsedPct = obj.optDouble("fuelUsedPct", 5.0).coerceIn(0.0, 100.0),
                    startTimeMs = startMs,
                    durationMs = obj.optLong("durationMs", MIN_JOURNEY_DURATION_MS).coerceAtLeast(1_000L),
                    arrivalNotified = obj.optBoolean("arrivalNotified", false),
                    outOfFuelNotified = obj.optBoolean("outOfFuelNotified", false),
                    originCityName = obj.optString("originCityName", fromCity).ifBlank { fromCity },
                    originLat = if (obj.has("originLat")) obj.optDouble("originLat", fromLat) else fromLat,
                    originLon = if (obj.has("originLon")) obj.optDouble("originLon", fromLon) else fromLon,
                    isReturning = obj.optBoolean("isReturning", false),
                    isStopped = obj.optBoolean("isStopped", false),
                    distanceDoneBeforeSegmentKm = obj.optDouble("distanceDoneBeforeSegmentKm", 0.0).coerceAtLeast(0.0),
                    fuelAtSegmentStartPct = obj.optDouble("fuelAtSegmentStartPct", 100.0).coerceIn(0.0, 100.0),
                    fuelUsedBeforeSegmentPct = obj.optDouble("fuelUsedBeforeSegmentPct", 0.0).coerceAtLeast(0.0),
                    segmentStartTimeMs = if (obj.has("segmentStartTimeMs")) obj.optLong("segmentStartTimeMs", startMs) else startMs,
                    stoppedAtMs = obj.optLong("stoppedAtMs", 0L),
                )
            }.getOrNull()
        }
    }
}

object CityTravelCatalog {

    val cars: List<TravelCarSpec> = listOf(
        TravelCarSpec(
            id = "mercedes_s_class",
            name = "Mercedes-Benz S-Class",
            brand = "Mercedes-Benz",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq4COrHeEucslIMYBngkedJvZUCrDw8t3hjWfG",
            sperxPrice = 40L,
            cruisingSpeedKmh = 115,
            tankLiters = 76,
            tagline = "Whisper-quiet flagship sedan for smooth night cruising",
        ),
        TravelCarSpec(
            id = "lexus_lc500",
            name = "Lexus LC 500",
            brand = "Lexus",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqoicuz2DI9gpPCKZY2vnb3oVdhOiW7LmEeGQj",
            sperxPrice = 50L,
            cruisingSpeedKmh = 120,
            tankLiters = 82,
            tagline = "Grand tourer coupe balanced for scenic coastal highways",
        ),
        TravelCarSpec(
            id = "bmw_7_series",
            name = "BMW 7 Series",
            brand = "BMW",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqxSzkyGhDGXkdZWhfYC5gvsIyuQJOteT7SFj6",
            sperxPrice = 65L,
            cruisingSpeedKmh = 118,
            tankLiters = 78,
            tagline = "Executive long-distance comfort with composed highway poise",
        ),
        TravelCarSpec(
            id = "range_rover",
            name = "Range Rover",
            brand = "Land Rover",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq6JCL6l0ctDLClpg57WVnIzUFZSmRX9Oajwfq",
            sperxPrice = 80L,
            cruisingSpeedKmh = 110,
            tankLiters = 90,
            tagline = "Commanding luxury SUV built for desert and mountain roads",
        ),
        TravelCarSpec(
            id = "audi_rs7",
            name = "Audi RS7",
            brand = "Audi",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq2Svtxz3gtomPyehYG7OfDUERSZA2CsvMW53q",
            sperxPrice = 95L,
            cruisingSpeedKmh = 126,
            tankLiters = 73,
            tagline = "Fastback twin-turbo tourer for rapid city-to-city runs",
        ),
        TravelCarSpec(
            id = "porsche_911_turbo",
            name = "Porsche 911 Turbo",
            brand = "Porsche",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqpNmtOOEi5kjaZFgAD3XJVqr4eKtNBEMGOzlT",
            sperxPrice = 120L,
            cruisingSpeedKmh = 132,
            tankLiters = 67,
            tagline = "Iconic precision sports coupe for swift intercity highways",
        ),
        TravelCarSpec(
            id = "ferrari_296_gtb",
            name = "Ferrari 296 GTB",
            brand = "Ferrari",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqagV2PsZ1Gdx5QDvLTCMYPIBz2pknZ4h9gRFw",
            sperxPrice = 150L,
            cruisingSpeedKmh = 135,
            tankLiters = 65,
            tagline = "V6 hybrid berlinetta engineered for effortless open-road flow",
        ),
        TravelCarSpec(
            id = "bentley_continental_gt",
            name = "Bentley Continental GT",
            brand = "Bentley",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqp7YK0I4Ei5kjaZFgAD3XJVqr4eKtNBEMGOzl",
            sperxPrice = 175L,
            cruisingSpeedKmh = 124,
            tankLiters = 90,
            tagline = "Handcrafted grand tourer with sweeping continental range",
        ),
        TravelCarSpec(
            id = "rolls_royce_ghost",
            name = "Rolls-Royce Ghost",
            brand = "Rolls-Royce",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqk2eFHRVwyGmVh1Sq9JjR3P6oKxNLlF2BeXgY",
            sperxPrice = 210L,
            cruisingSpeedKmh = 112,
            tankLiters = 82,
            tagline = "Magic-carpet serenity across midnight boulevards",
        ),
        TravelCarSpec(
            id = "lamborghini_huracan",
            name = "Lamborghini Huracán",
            brand = "Lamborghini",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqTZGczLK6rA3Vtv4Q8Hdjb0qeEpwNPfFRxzCa",
            sperxPrice = 250L,
            cruisingSpeedKmh = 140,
            tankLiters = 80,
            tagline = "Flagship V10 supercar for the fastest highway arrivals",
        ),
    )

    val fuels: List<TravelFuelSpec> = listOf(
        TravelFuelSpec(
            id = "fuel_lpg",
            name = "LPG",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqbXE931rgIYXwRCu39mrqzvDc2GH4TPMJS8al",
            sperxPer10Pct = 2L,
            subtitle = "Clean-burning economical autogas",
        ),
        TravelFuelSpec(
            id = "fuel_gasoline",
            name = "Gasoline",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq0uPGZWCnd5jorZ9esaYGluc4JEPVk8Btf0q6",
            sperxPer10Pct = 3L,
            subtitle = "High-octane smooth highway blend",
        ),
        TravelFuelSpec(
            id = "fuel_diesel",
            name = "Diesel",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqlSXdJuxI3fgxJQPycpVWqMn0XFYb2AUuNjDG",
            sperxPer10Pct = 3L,
            subtitle = "Steady long-haul touring torque",
        ),
        TravelFuelSpec(
            id = "fuel_biofuel",
            name = "Biofuel",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq5pUnShTRAUYQn3NjteXk5DLO9f7v6Icpihlz",
            sperxPer10Pct = 4L,
            subtitle = "Renewable plant-refined fuel",
        ),
        TravelFuelSpec(
            id = "fuel_hydrogen",
            name = "Hydrogen",
            imageUrl = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqKTQgC8WoCEGlIqpBDW032wed1JrahNzXTO9m",
            sperxPer10Pct = 5L,
            subtitle = "Zero-emission next-gen propulsion",
        ),
    )

    private val presetCitiesByCountry: Map<String, List<CitySpec>> = mapOf(
        "EG" to listOf(
            CitySpec("Cairo", "EG", 30.0444, 31.2357, isCapital = true, tagline = "Timeless Nile capital of domes and night breezes"),
            CitySpec("Alexandria", "EG", 31.2001, 29.9187, tagline = "Mediterranean corniche and historic harbor"),
            CitySpec("Giza", "EG", 30.0131, 31.2089, tagline = "Plateau of the Great Pyramids"),
            CitySpec("Port Said", "EG", 31.2653, 32.3019, tagline = "Where the Suez Canal meets the sea"),
            CitySpec("Suez", "EG", 29.9668, 32.5498, tagline = "Southern gateway along the Red Sea"),
            CitySpec("Hurghada", "EG", 27.2579, 33.8116, tagline = "Warm turquoise reefs and coastal calm"),
            CitySpec("Sharm El Sheikh", "EG", 27.9158, 34.3300, tagline = "Sinai peninsula bays beneath starlit cliffs"),
            CitySpec("Luxor", "EG", 25.6872, 32.6396, tagline = "Ancient Karnak temples along the Nile"),
            CitySpec("Aswan", "EG", 24.0889, 32.8998, tagline = "Tranquil granite islands and felucca sails"),
        ),
        "BD" to listOf(
            CitySpec("Dhaka", "BD", 23.8103, 90.4125, isCapital = true, tagline = "Vibrant riverfront capital of mosques and lakes"),
            CitySpec("Chattogram", "BD", 22.3569, 91.7832, tagline = "Hill-framed Bay of Bengal seaport"),
            CitySpec("Sylhet", "BD", 24.8949, 91.8687, tagline = "Misty emerald tea valleys and shrines"),
            CitySpec("Rajshahi", "BD", 24.3745, 88.6042, tagline = "Padma riverside silk city"),
            CitySpec("Khulna", "BD", 22.8456, 89.5403, tagline = "Quiet southern gateway to the Sundarbans"),
            CitySpec("Cox's Bazar", "BD", 21.4272, 92.0058, tagline = "Endless sea breeze along golden sands"),
            CitySpec("Barishal", "BD", 22.7010, 90.3535, tagline = "Calm waterways and floating orchards"),
            CitySpec("Rangpur", "BD", 25.7439, 89.2752, tagline = "Breezy northern plains under open skies"),
        ),
        "SA" to listOf(
            CitySpec("Riyadh", "SA", 24.7136, 46.6753, isCapital = true, tagline = "Modern desert oasis capital glowing after dusk"),
            CitySpec("Jeddah", "SA", 21.4858, 39.1925, tagline = "Red Sea port and historic Al-Balad"),
            CitySpec("Makkah", "SA", 21.3891, 39.8579, tagline = "Sacred valley city of prayer and serenity"),
            CitySpec("Madinah", "SA", 24.5247, 39.5692, tagline = "City of peace and palm-lined avenues"),
            CitySpec("Taif", "SA", 21.2854, 40.4262, tagline = "Cool highland rose gardens above the clouds"),
            CitySpec("Dammam", "SA", 26.4207, 50.0888, tagline = "Arabian Gulf waterfront promenade"),
            CitySpec("Khobar", "SA", 26.2172, 50.1971, tagline = "Corniche breezes along eastern waters"),
            CitySpec("Abha", "SA", 18.2164, 42.5053, tagline = "Asir mountain mist and cedar ridges"),
            CitySpec("Tabuk", "SA", 28.3835, 36.5662, tagline = "Northern desert dunes and sandstone canyons"),
        ),
        "IN" to listOf(
            CitySpec("New Delhi", "IN", 28.6139, 77.2090, isCapital = true, tagline = "Tree-lined boulevards of the historic capital"),
            CitySpec("Mumbai", "IN", 19.0760, 72.8777, tagline = "Arabian Sea Queen's Necklace at twilight"),
            CitySpec("Bengaluru", "IN", 12.9716, 77.5946, tagline = "Crisp evening garden city on the Deccan plateau"),
            CitySpec("Hyderabad", "IN", 17.3850, 78.4867, tagline = "Charminar pearls and shimmering lakes"),
            CitySpec("Chennai", "IN", 13.0827, 80.2707, tagline = "Marina surf along the Coromandel coast"),
            CitySpec("Kolkata", "IN", 22.5726, 88.3639, tagline = "Hooghly bridges and literary calm"),
            CitySpec("Jaipur", "IN", 26.9124, 75.7873, tagline = "Pink stone palaces beneath Aravalli hills"),
            CitySpec("Ahmedabad", "IN", 23.0225, 72.5714, tagline = "Sabarmati riverfront and heritage stepwells"),
            CitySpec("Pune", "IN", 18.5204, 73.8567, tagline = "Sahyadri foothill breezes and quiet campuses"),
        ),
    )

    fun carById(id: String): TravelCarSpec? = cars.firstOrNull { it.id == id }

    fun fuelById(id: String): TravelFuelSpec? = fuels.firstOrNull { it.id == id }

    fun hasPresetCountry(countryCode: String): Boolean =
        presetCitiesByCountry.containsKey(countryCode.trim().uppercase())

    fun presetCitiesForCountry(countryCode: String): List<CitySpec> =
        presetCitiesByCountry[countryCode.trim().uppercase()].orEmpty()

    fun resolveCitiesForCountry(
        countryCode: String,
        cachedJson: String,
    ): List<CitySpec> {
        val code = countryCode.trim().uppercase()
        val preset = presetCitiesByCountry[code]
        if (!preset.isNullOrEmpty()) return preset
        return parseCityCacheMap(cachedJson)[code].orEmpty()
    }

    fun roadDistanceKm(from: CitySpec, to: CitySpec): Double {
        if (from.name.equals(to.name, ignoreCase = true) &&
            from.countryCode.equals(to.countryCode, ignoreCase = true)
        ) {
            return 0.0
        }
        val dLat = Math.toRadians(to.lat - from.lat)
        val dLon = Math.toRadians(to.lon - from.lon)
        val lat1 = Math.toRadians(from.lat)
        val lat2 = Math.toRadians(to.lat)
        val a = sin(dLat / 2.0).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2.0).pow(2)
        val c = 2.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        val straightKm = EARTH_RADIUS_KM * c
        val roadKm = (straightKm * HIGHWAY_ROAD_FACTOR).coerceAtLeast(12.0)
        return ((roadKm * 10.0).roundToInt() / 10.0)
    }

    fun requiredFuelPercent(distanceKm: Double): Double {
        val raw = (distanceKm.coerceAtLeast(0.0) * FUEL_PERCENT_PER_KM).coerceIn(0.0, 100.0)
        return ((raw * 10.0).roundToInt() / 10.0)
    }

    fun estimatedDurationMs(distanceKm: Double, cruisingSpeedKmh: Int): Long {
        val safeSpeed = cruisingSpeedKmh.coerceIn(60, 220).toDouble()
        val hours = distanceKm.coerceAtLeast(1.0) / safeSpeed
        return (hours * 3_600_000.0).toLong().coerceAtLeast(MIN_JOURNEY_DURATION_MS)
    }

    fun computeFuelCostSperx(fuel: TravelFuelSpec, percentToAdd: Double): Long {
        if (percentToAdd <= 0.0) return 0L
        return ceil((percentToAdd / 10.0) * fuel.sperxPer10Pct.toDouble()).toLong().coerceAtLeast(1L)
    }

    fun formatDurationHuman(durationMs: Long): String {
        val totalMinutes = (durationMs.coerceAtLeast(0L) / 60_000L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        val secs = ((durationMs.coerceAtLeast(0L) % 60_000L) / 1000L)
        return when {
            hours > 0L -> "${hours}h ${mins}m"
            mins > 0L -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }

    fun parseCityCacheMap(json: String): Map<String, List<CitySpec>> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val code = keys.next().trim().uppercase()
                    val arr = root.optJSONArray(code) ?: continue
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val name = o.optString("name").trim()
                            if (name.isEmpty()) continue
                            add(
                                CitySpec(
                                    name = name,
                                    countryCode = code,
                                    lat = o.optDouble("lat", 0.0),
                                    lon = o.optDouble("lon", 0.0),
                                    isCapital = o.optBoolean("isCapital", i == 0),
                                    tagline = o.optString("tagline", "").trim(),
                                ),
                            )
                        }
                    }
                    if (list.isNotEmpty()) put(code, list)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeCityCacheMap(map: Map<String, List<CitySpec>>): String {
        val root = JSONObject()
        map.entries.take(40).forEach { (code, cities) ->
            val arr = JSONArray()
            cities.forEach { city ->
                arr.put(
                    JSONObject().apply {
                        put("name", city.name)
                        put("countryCode", code)
                        put("lat", city.lat)
                        put("lon", city.lon)
                        put("isCapital", city.isCapital)
                        put("tagline", city.tagline)
                    },
                )
            }
            root.put(code.trim().uppercase(), arr)
        }
        return root.toString()
    }

    fun parseCurrentCityByCountry(json: String): Map<String, String> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().trim().uppercase()
                    val v = obj.optString(k).trim()
                    if (k.isNotEmpty() && v.isNotEmpty()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeCurrentCityByCountry(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) obj.put(k.trim().uppercase(), v.trim())
        }
        return obj.toString()
    }

    fun parseCarFuelMap(json: String): Map<String, Double> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().trim()
                    val v = obj.optDouble(k, 0.0).coerceIn(0.0, 100.0)
                    if (k.isNotEmpty()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeCarFuelMap(map: Map<String, Double>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            if (k.isNotBlank()) {
                val rounded = ((v.coerceIn(0.0, 100.0) * 10.0).roundToInt() / 10.0)
                obj.put(k.trim(), rounded)
            }
        }
        return obj.toString()
    }
}
