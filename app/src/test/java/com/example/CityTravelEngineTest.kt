package com.example

import com.example.data.ActiveCityJourney
import com.example.data.CitySpec
import com.example.data.CityTravelCatalog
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
    fun `active journey snapshot tracks progress and finalizes cleanly at arrival timestamp`() {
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
        )

        val beforeStart = journey.computeSnapshot(startMs - 5_000L)
        assertEquals(0f, beforeStart.fraction, 0.0001f)
        assertEquals(0.0, beforeStart.distanceTravelledKm, 0.01)
        assertFalse(beforeStart.hasArrived)

        val midpoint = journey.computeSnapshot(startMs + durationMs / 2L)
        assertEquals(0.5f, midpoint.fraction, 0.001f)
        assertEquals(110.0, midpoint.distanceTravelledKm, 0.1)
        assertEquals(110.0, midpoint.remainingDistanceKm, 0.1)
        assertEquals(1_800_000L, midpoint.remainingMs)
        assertFalse(midpoint.hasArrived)

        val arrived = journey.computeSnapshot(startMs + durationMs + 10_000L)
        assertTrue(arrived.hasArrived)
        assertEquals(1f, arrived.fraction, 0.0001f)
        assertEquals(220.0, arrived.distanceTravelledKm, 0.01)
        assertEquals(0.0, arrived.remainingDistanceKm, 0.01)
        assertEquals(0L, arrived.remainingMs)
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

        // ActiveCityJourney round-trip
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
        )
        val decoded = ActiveCityJourney.fromJsonString(journey.toJson().toString())
        assertNotNull(decoded)
        assertEquals(journey, decoded)
        assertNull(ActiveCityJourney.fromJsonString("{}"))
    }
}
