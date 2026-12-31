package com.example

import com.example.data.ActiveCityJourney
import com.example.data.CitySpec
import com.example.data.CityTravelCatalog
import com.example.data.JourneyStatus
import com.example.data.MIN_JOURNEY_DURATION_MS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CityTravelEngineTest {

    @Test
    fun `preset countries have capitals first and at least 8 real cities`() {
        val expectedCapitals = mapOf(
            "EG" to "Cairo",
            "BD" to "Dhaka",
            "SA" to "Riyadh",
            "IN" to "New Delhi",
        )
        expectedCapitals.forEach { (code, capitalName) ->
            assertTrue("Expected preset country $code", CityTravelCatalog.hasPresetCountry(code))
            val cities = CityTravelCatalog.presetCitiesForCountry(code)
            assertTrue("Expected at least 8 cities for $code", cities.size >= 8)
            assertEquals(capitalName, cities.first().name)
            assertTrue(cities.first().isCapital)
            cities.forEach { city ->
                assertEquals(code, city.countryCode)
                assertTrue("Valid latitude for ${city.name}", city.lat in -90.0..90.0)
                assertTrue("Valid longitude for ${city.name}", city.lon in -180.0..180.0)
            }
        }
    }

    @Test
    fun `catalog contains all 10 cars and 5 fuels with valid prices and URLs`() {
        assertEquals(10, CityTravelCatalog.cars.size)
        assertEquals(5, CityTravelCatalog.fuels.size)
        CityTravelCatalog.cars.forEach { car ->
            assertTrue(car.sperxPrice in 40L..250L)
            assertTrue(car.cruisingSpeedKmh in 100..150)
            assertTrue(car.imageUrl.startsWith("https://"))
        }
        CityTravelCatalog.fuels.forEach { fuel ->
            assertTrue(fuel.sperxPer10Pct >= 1L)
            assertTrue(fuel.imageUrl.startsWith("https://"))
        }
    }

    @Test
    fun `road distance, fuel rate 1 pct per 10 km, and fuel cost calculations`() {
        val cairo = CityTravelCatalog.presetCitiesForCountry("EG").first { it.name == "Cairo" }
        val alex = CityTravelCatalog.presetCitiesForCountry("EG").first { it.name == "Alexandria" }

        assertEquals(0.0, CityTravelCatalog.roadDistanceKm(cairo, cairo), 0.01)

        val distanceKm = CityTravelCatalog.roadDistanceKm(cairo, alex)
        // Cairo to Alexandria straight line is ~179 km -> * 1.22 highway factor ~= 218 km
        assertTrue("Expected realistic road distance ~190-260 km, got $distanceKm", distanceKm in 190.0..260.0)

        val fuelPct = CityTravelCatalog.requiredFuelPercent(distanceKm)
        // 1% per 10 km => 0.1% per km
        assertEquals(distanceKm * 0.1, fuelPct, 0.2)

        assertEquals(20.0, CityTravelCatalog.requiredFuelPercent(200.0), 0.01)
        assertEquals(100.0, CityTravelCatalog.requiredFuelPercent(1500.0), 0.01)

        val gasoline = CityTravelCatalog.fuelById("fuel_gasoline")!!
        // 10% at 3 SPX/10% => 3 SPX; 25% capped at 3 * 2.5 = 7.5 -> ceil 8 SPX
        assertEquals(3L, CityTravelCatalog.computeFuelCostSperx(gasoline, 10.0))
        assertEquals(8L, CityTravelCatalog.computeFuelCostSperx(gasoline, 25.0))
        assertEquals(0L, CityTravelCatalog.computeFuelCostSperx(gasoline, 0.0))
    }

    @Test
    fun `estimated duration respects physical cruising speed and minimum duration`() {
        val car = CityTravelCatalog.carById("lexus_lc500")!! // 120 km/h
        val twoHourTripMs = CityTravelCatalog.estimatedDurationMs(distanceKm = 240.0, cruisingSpeedKmh = car.cruisingSpeedKmh)
        assertEquals(7_200_000L, twoHourTripMs)

        val shortTripMs = CityTravelCatalog.estimatedDurationMs(distanceKm = 1.0, cruisingSpeedKmh = car.cruisingSpeedKmh)
        assertEquals(MIN_JOURNEY_DURATION_MS, shortTripMs)
    }

    @Test
    fun `active journey snapshot tracks progress, gradual fuel usage, and finalizes cleanly`() {
        val startMs = 1_700_000_000_000L
        val durationMs = 3_600_000L // 1 hour
        val journey = ActiveCityJourney(
            id = "j_1",
            countryCode = "EG",
            fromCity = "Cairo",
            toCity = "Alexandria",
            fromLat = 30.0444,
            fromLon = 31.2357,
            toLat = 31.2001,
            toLon = 29.9187,
            carId = "mercedes_s_class",
            carName = "Mercedes-Benz S-Class",
            carImageUrl = "https://example.com/car.png",
            cruisingSpeedKmh = 115,
            totalDistanceKm = 220.0,
            fuelUsedPct = 22.0,
            startTimeMs = startMs,
            durationMs = durationMs,
            fuelAtSegmentStartPct = 80.0,
        )

        val beforeStart = journey.computeSnapshot(startMs - 5_000L)
        assertEquals(0f, beforeStart.fraction, 0.0001f)
        assertEquals(0.0, beforeStart.distanceTravelledKm, 0.01)
        assertEquals(80.0, beforeStart.fuelRemainingPct, 0.01)
        assertEquals(0.0, beforeStart.fuelUsedSoFarPct, 0.01)
        assertFalse(beforeStart.hasArrived)

        val midpoint = journey.computeSnapshot(startMs + durationMs / 2L)
        assertEquals(0.5f, midpoint.fraction, 0.001f)
        assertEquals(110.0, midpoint.distanceTravelledKm, 0.1)
        assertEquals(110.0, midpoint.remainingDistanceKm, 0.1)
        assertEquals(1_800_000L, midpoint.remainingMs)
        assertEquals(69.0, midpoint.fuelRemainingPct, 0.05) // 80 - 11
        assertEquals(11.0, midpoint.fuelUsedSoFarPct, 0.05)
        assertEquals(JourneyStatus.TRAVELLING, midpoint.status)
        assertFalse(midpoint.hasArrived)

        val arrived = journey.computeSnapshot(startMs + durationMs + 10_000L)
        assertTrue(arrived.hasArrived)
        assertEquals(JourneyStatus.ARRIVED, arrived.status)
        assertEquals(1f, arrived.fraction, 0.0001f)
        assertEquals(220.0, arrived.distanceTravelledKm, 0.01)
        assertEquals(58.0, arrived.fuelRemainingPct, 0.05) // 80 - 22
        assertEquals(22.0, arrived.fuelUsedSoFarPct, 0.05)
        assertEquals(0.0, arrived.remainingDistanceKm, 0.01)
        assertEquals(0L, arrived.remainingMs)
    }

    @Test
    fun `insufficient fuel journey stops at exact outage point and resumes after refuel`() {
        val startMs = 1_700_000_000_000L
        val durationMs = 7_200_000L // 2 hours for 240 km -> 120 km/h
        val journey = ActiveCityJourney(
            id = "j_low_fuel",
            countryCode = "EG",
            fromCity = "Cairo",
            toCity = "Alexandria",
            fromLat = 30.0444,
            fromLon = 31.2357,
            toLat = 31.2001,
            toLon = 29.9187,
            carId = "lexus_lc500",
            carName = "Lexus LC 500",
            carImageUrl = "https://example.com/lexus.png",
            cruisingSpeedKmh = 120,
            totalDistanceKm = 240.0,
            fuelUsedPct = 24.0,
            startTimeMs = startMs,
            durationMs = durationMs,
            fuelAtSegmentStartPct = 6.0, // only covers 60 km (30 minutes)
        )

        assertTrue(journey.willRunOutOfFuel)
        assertNull(journey.nextArrivalTimestampMs)
        assertEquals(startMs + 1_800_000L, journey.nextOutOfFuelTimestampMs)

        // Halfway to outage (15 min -> 30 km, 3% used -> 3% left)
        val moving = journey.computeSnapshot(startMs + 900_000L)
        assertEquals(JourneyStatus.TRAVELLING, moving.status)
        assertEquals(30.0, moving.distanceTravelledKm, 0.1)
        assertEquals(3.0, moving.fuelRemainingPct, 0.05)

        // 1 hour after outage time: must still stay stopped at 60 km with 0% fuel!
        val outSnap = journey.computeSnapshot(startMs + 5_400_000L)
        assertTrue(outSnap.hasRunOutOfFuel)
        assertFalse(outSnap.hasArrived)
        assertEquals(JourneyStatus.OUT_OF_FUEL, outSnap.status)
        assertEquals(60.0, outSnap.distanceTravelledKm, 0.1)
        assertEquals(0.0, outSnap.fuelRemainingPct, 0.01)

        // Refuel +30% in place, then resume at t1: needs 180 km more (18% fuel, 90 min)
        val t1 = startMs + 6_000_000L
        val refueled = journey.refuelInPlace(30.0, t1)
        assertTrue(refueled.isStopped) // waits for Continue tap
        assertFalse(refueled.willRunOutOfFuel)

        val resumed = refueled.resumeAt(t1)
        assertFalse(resumed.isStopped)
        val midAfterResume = resumed.computeSnapshot(t1 + 2_700_000L) // +45 min (+90 km -> 150 km total)
        assertEquals(150.0, midAfterResume.distanceTravelledKm, 0.5)
        assertEquals(21.0, midAfterResume.fuelRemainingPct, 0.1) // 30 - 9
        assertEquals(15.0, midAfterResume.fuelUsedSoFarPct, 0.1) // 6 + 9
    }

    @Test
    fun `stop pauses progress without advancing time and return reverses back to origin`() {
        val startMs = 1_700_000_000_000L
        val journey = ActiveCityJourney(
            id = "j_stop_ret",
            countryCode = "BD",
            fromCity = "Dhaka",
            toCity = "Chattogram",
            fromLat = 23.8103,
            fromLon = 90.4125,
            toLat = 22.3569,
            toLon = 91.7832,
            carId = "bmw_7_series",
            carName = "BMW 7 Series",
            carImageUrl = "https://example.com/bmw.png",
            cruisingSpeedKmh = 120,
            totalDistanceKm = 240.0,
            fuelUsedPct = 24.0,
            startTimeMs = startMs,
            durationMs = 7_200_000L, // 2h -> 2 km/min
            fuelAtSegmentStartPct = 50.0,
        )

        // Drive 30 min -> 60 km done, 44% left. Press Stop.
        val stopMs = startMs + 1_800_000L
        val paused = journey.pauseAt(stopMs)
        assertTrue(paused.isStopped)
        val waitSnap = paused.computeSnapshot(stopMs + 10_000_000L)
        assertEquals(JourneyStatus.STOPPED, waitSnap.status)
        assertEquals(60.0, waitSnap.distanceTravelledKm, 0.1)
        assertEquals(44.0, waitSnap.fuelRemainingPct, 0.05)

        // Tap Return while 60 km away from Dhaka
        val retStartMs = stopMs + 10_000_000L
        val returning = paused.reverseToOriginAt(retStartMs)
        assertTrue(returning.isReturning)
        assertEquals("Dhaka", returning.toCity)
        assertEquals(60.0, returning.totalDistanceKm, 0.2)
        assertEquals(44.0, returning.fuelAtSegmentStartPct, 0.05)
        // Return duration = 60 km / 120 km/h = 30 min (1,800,000 ms)
        val halfwayBack = returning.computeSnapshot(retStartMs + 900_000L)
        assertEquals(JourneyStatus.RETURNING, halfwayBack.status)
        assertEquals(30.0, halfwayBack.distanceTravelledKm, 0.2)
        assertEquals(41.0, halfwayBack.fuelRemainingPct, 0.1)

        val arrivedHome = returning.computeSnapshot(retStartMs + 1_800_000L)
        assertTrue(arrivedHome.hasArrived)
        assertEquals(38.0, arrivedHome.fuelRemainingPct, 0.1)
    }

    @Test
    fun `json round trip codecs preserve city cache, fuel map clamps, and active journey`() {
        val sampleCache = mapOf(
            "JP" to listOf(
                CitySpec("Tokyo", "JP", 35.6762, 139.6503, isCapital = true, tagline = "Neon skyline"),
                CitySpec("Osaka", "JP", 34.6937, 135.5023, isCapital = false, tagline = "Canal evenings"),
            ),
        )
        val encodedCache = CityTravelCatalog.encodeCityCacheMap(sampleCache)
        val decodedCache = CityTravelCatalog.parseCityCacheMap(encodedCache)
        assertEquals(2, decodedCache["JP"]?.size)
        assertEquals("Tokyo", decodedCache["JP"]?.first()?.name)
        assertTrue(decodedCache["JP"]?.first()?.isCapital == true)
        // Preset resolution ignores cache when preset exists
        assertEquals("Cairo", CityTravelCatalog.resolveCitiesForCountry("EG", encodedCache).first().name)
        assertEquals("Tokyo", CityTravelCatalog.resolveCitiesForCountry("JP", encodedCache).first().name)

        // Fuel map clamps cleanly within 0.0..100.0
        val encodedFuel = CityTravelCatalog.encodeCarFuelMap(mapOf("ferrari_296_gtb" to 125.0, "bmw_7_series" to -5.0, "audi_rs7" to 47.46))
        val parsedFuel = CityTravelCatalog.parseCarFuelMap(encodedFuel)
        assertEquals(100.0, parsedFuel["ferrari_296_gtb"] ?: -1.0, 0.01)
        assertEquals(0.0, parsedFuel["bmw_7_series"] ?: -1.0, 0.01)
        assertEquals(47.5, parsedFuel["audi_rs7"] ?: -1.0, 0.01)

        // Current city map
        val encodedCity = CityTravelCatalog.encodeCurrentCityByCountry(mapOf("eg" to "Alexandria"))
        assertEquals("Alexandria", CityTravelCatalog.parseCurrentCityByCountry(encodedCity)["EG"])

        // ActiveCityJourney round-trip including new fields
        val journey = ActiveCityJourney(
            id = "trip_99",
            countryCode = "SA",
            fromCity = "Riyadh",
            toCity = "Jeddah",
            fromLat = 24.7136,
            fromLon = 46.6753,
            toLat = 21.4858,
            toLon = 39.1925,
            carId = "lamborghini_huracan",
            carName = "Lamborghini Huracán",
            carImageUrl = "https://example.com/huracan.png",
            cruisingSpeedKmh = 140,
            totalDistanceKm = 1030.0,
            fuelUsedPct = 100.0,
            startTimeMs = 1_700_000_000_000L,
            durationMs = 26_485_714L,
            arrivalNotified = true,
            outOfFuelNotified = false,
            originCityName = "Riyadh",
            originLat = 24.7136,
            originLon = 46.6753,
            isReturning = true,
            isStopped = true,
            distanceDoneBeforeSegmentKm = 120.5,
            fuelAtSegmentStartPct = 62.5,
            fuelUsedBeforeSegmentPct = 12.1,
            segmentStartTimeMs = 1_700_000_500_000L,
            stoppedAtMs = 1_700_000_800_000L,
        )
        val decoded = ActiveCityJourney.fromJsonString(journey.toJson().toString())
        assertNotNull(decoded)
        assertEquals(journey, decoded)
        assertNull(ActiveCityJourney.fromJsonString("{}"))
    }
}

