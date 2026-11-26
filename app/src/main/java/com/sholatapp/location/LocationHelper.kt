package com.sholatapp.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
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

/**
 * Gets the user's prayer location from Android's on-device location manager.
 *
 * This helper deliberately never reverse-geocodes or calls a place service:
 * prayer location labels stay as honest coordinates unless the user supplies a
 * local mosque name in Settings. A precise permission uses GPS first; an
 * approximate permission can still use the system network/passive provider.
 */
class LocationHelper(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): LocationResult {
        return try {
            val liveLocation = withTimeoutOrNull(LOCATION_TIMEOUT_MILLIS) {
                requestCurrentLocation()
            }
            val location = liveLocation ?: withContext(Dispatchers.IO) {
                bestLastKnownLocation()?.takeIf(::isRecent)
            }

            if (location != null) {
                location.toLocationResult(isLastKnown = liveLocation == null)
            } else {
                LocationResult.Error(
                    "Lokasi terbaru tidak tersedia. Aktifkan GPS lalu perbarui lokasi."
                )
            }
        } catch (error: Exception) {
            LocationResult.Error(error.localizedMessage ?: "Error mendapatkan lokasi")
        }
    }

    private fun requestedProviders(): List<String> {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return buildList {
            if (hasFineLocation) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocation(): Location? {
        val provider = withContext(Dispatchers.IO) {
            requestedProviders().firstOrNull()
        } ?: return null
        return suspendCancellableCoroutine { continuation ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation { cancellationSignal.cancel() }
                locationManager.getCurrentLocation(provider, cancellationSignal, context.mainExecutor) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                return@suspendCancellableCoroutine
            }

            @Suppress("DEPRECATION")
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    locationManager.removeUpdates(this)
                    if (continuation.isActive) continuation.resume(location)
                }
            }
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            continuation.invokeOnCancellation { locationManager.removeUpdates(listener) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun bestLastKnownLocation(): Location? {
        return requestedProviders()
            .mapNotNull { provider ->
                runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull(Location::getTime)
    }

    private fun isRecent(location: Location): Boolean {
        val ageMillis = System.currentTimeMillis() - location.time
        return location.time > 0L && ageMillis in 0..MAX_LAST_LOCATION_AGE_MILLIS
    }

    private fun Location.toLocationResult(isLastKnown: Boolean): LocationResult.Success {
        // Do not turn coordinates into a guessed locality through reverse
        // geocoding: implementations may consult a network backend. The coordinate label
        // is precise, local, and honest; timezone resolution uses the same
        // offline longitude/latitude fallback.
        val timeZone = PrayerTimeZoneResolver.resolve(
            latitude = latitude,
            longitude = longitude,
            countryCode = null,
            adminArea = null
        )
        return LocationResult.Success(
            latitude = latitude,
            longitude = longitude,
            address = coordinateLabel(latitude, longitude),
            timeZoneId = timeZone.id,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            isLastKnown = isLastKnown
        )
    }

    private fun coordinateLabel(lat: Double, lng: Double): String =
        String.format(Locale.US, "%.4f, %.4f", lat, lng)

    companion object {
        private const val LOCATION_TIMEOUT_MILLIS = 12_000L
        private const val MAX_LAST_LOCATION_AGE_MILLIS = 30L * 60L * 1000L
    }
}

sealed class LocationResult {
    data class Success(
        val latitude: Double,
        val longitude: Double,
        val address: String,
        val timeZoneId: String,
        val accuracyMeters: Float?,
        val isLastKnown: Boolean
    ) : LocationResult()

    data class Error(val message: String) : LocationResult()
}
