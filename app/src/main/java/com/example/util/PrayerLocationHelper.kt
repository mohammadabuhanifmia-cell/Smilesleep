package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedPrayerPlace(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val fromGps: Boolean,
)

object PrayerLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentPlace(context: Context): DetectedPrayerPlace {
        if (!hasLocationPermission(context)) {
            val (lat, lon, label) = PrayerTimeCalculator.resolveDefaultCoords()
            return DetectedPrayerPlace(lat, lon, label, fromGps = false)
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val loc = if (lm != null) {
            fetchBestLocation(context, lm)
        } else {
            null
        }

        if (loc != null) {
            val city = reverseGeocodeLabel(context, loc.latitude, loc.longitude)
            return DetectedPrayerPlace(
                latitude = loc.latitude,
                longitude = loc.longitude,
                cityName = city,
                fromGps = true,
            )
        }

        val (lat, lon, label) = PrayerTimeCalculator.resolveDefaultCoords()
        return DetectedPrayerPlace(lat, lon, label, fromGps = false)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchBestLocation(context: Context, lm: LocationManager): Location? {
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )

        // Fresh last-known (< 3 hours) first if available
        val threeHoursMs = 3 * 60 * 60 * 1000L
        val now = System.currentTimeMillis()
        val freshLast = providers.mapNotNull { p ->
            runCatching {
                if (lm.isProviderEnabled(p) || p == LocationManager.PASSIVE_PROVIDER) {
                    lm.getLastKnownLocation(p)
                } else null
            }.getOrNull()
        }.filter { now - it.time < threeHoursMs }.maxByOrNull { it.time }

        if (freshLast != null) return freshLast

        // Request live fix with timeout
        val liveProvider = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
        ).firstOrNull { p -> runCatching { lm.isProviderEnabled(p) }.getOrDefault(false) }

        if (liveProvider != null) {
            val live = withTimeoutOrNull(8_000L) {
                requestSingleFix(context, lm, liveProvider)
            }
            if (live != null) return live
        }

        // Fall back to any cached location regardless of age
        return providers.mapNotNull { p ->
            runCatching { lm.getLastKnownLocation(p) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        lm: LocationManager,
        provider: String,
    ): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            runCatching {
                lm.getCurrentLocation(
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context),
                ) { location ->
                    if (cont.isActive) cont.resume(location)
                }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    runCatching { lm.removeUpdates(this) }
                    if (cont.isActive) cont.resume(location)
                }

                @Deprecated("Deprecated in API 29")
                override fun onStatusChanged(p: String?, status: Int, extras: android.os.Bundle?) = Unit
                override fun onProviderEnabled(p: String) = Unit
                override fun onProviderDisabled(p: String) = Unit
            }
            cont.invokeOnCancellation {
                runCatching { lm.removeUpdates(listener) }
            }
            runCatching {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private suspend fun reverseGeocodeLabel(
        context: Context,
        lat: Double,
        lon: Double,
    ): String {
        val fallback = "${String.format(Locale.US, "%.2f°, %.2f°", lat, lon)}"
        if (!Geocoder.isPresent()) return fallback
        val geocoder = Geocoder(context, Locale.getDefault())

        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(4_000L) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }.getOrNull()
            }
        }

        if (address != null) {
            val city = address.locality
                ?: address.subAdminArea
                ?: address.adminArea
            val country = address.countryName
            val combined = listOfNotNull(city?.takeIf { it.isNotBlank() }, country?.takeIf { it.isNotBlank() })
                .distinct()
                .joinToString(", ")
            if (combined.isNotBlank()) return combined
        }
        return fallback
    }
}
