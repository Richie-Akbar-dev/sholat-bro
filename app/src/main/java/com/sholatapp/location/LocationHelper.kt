package com.sholatapp.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Location
import android.location.Geocoder
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Gets the user's prayer location using Google Play Services.
 *
 * A precise permission uses high accuracy. If the user only grants approximate
 * location, the app still works with balanced accuracy and makes that location
 * visible in Settings for verification.
 */
class LocationHelper(private val context: Context) {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): LocationResult {
        return try {
            val cancellationToken = CancellationTokenSource()
            val location = fusedLocationClient.getCurrentLocation(
                requestedPriority(),
                cancellationToken.token
            ).await()

            if (location != null) {
                location.toLocationResult(isLastKnown = false)
            } else {
                val lastLocation = fusedLocationClient.lastLocation.await()
                if (lastLocation != null && isRecent(lastLocation)) {
                    lastLocation.toLocationResult(isLastKnown = true)
                } else {
                    LocationResult.Error(
                        "Lokasi terbaru tidak tersedia. Aktifkan GPS lalu perbarui lokasi."
                    )
                }
            }
        } catch (e: Exception) {
            LocationResult.Error(e.localizedMessage ?: "Error mendapatkan lokasi")
        }
    }

    private fun requestedPriority(): Int {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return if (hasFineLocation) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
    }

    private fun isRecent(location: Location): Boolean {
        val ageMillis = System.currentTimeMillis() - location.time
        return location.time > 0L && ageMillis in 0..MAX_LAST_LOCATION_AGE_MILLIS
    }

    private suspend fun Location.toLocationResult(isLastKnown: Boolean): LocationResult.Success {
        val geocodedAddress = reverseGeocode(latitude, longitude)
        val timeZone = PrayerTimeZoneResolver.resolve(
            latitude = latitude,
            longitude = longitude,
            countryCode = geocodedAddress.countryCode,
            adminArea = geocodedAddress.adminArea
        )
        return LocationResult.Success(
            latitude = latitude,
            longitude = longitude,
            address = geocodedAddress.displayName,
            timeZoneId = timeZone.id,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            isLastKnown = isLastKnown
        )
    }

    private suspend fun reverseGeocode(lat: Double, lng: Double): GeocodedAddress {
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale("id", "ID"))
                val address = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                if (address != null) {
                    GeocodedAddress(
                        displayName = address.toDisplayName(lat, lng),
                        countryCode = address.countryCode,
                        adminArea = address.adminArea
                    )
                } else {
                    GeocodedAddress(coordinateLabel(lat, lng), null, null)
                }
            } catch (_: Exception) {
                GeocodedAddress(coordinateLabel(lat, lng), null, null)
            }
        }
    }

    private fun Address.toDisplayName(lat: Double, lng: Double): String {
        return buildString {
            subAdminArea?.takeIf { it.isNotBlank() }?.let { append("$it, ") }
            locality?.takeIf { it.isNotBlank() }?.let { append("$it, ") }
            adminArea?.takeIf { it.isNotBlank() }?.let { append(it) }
            if (isEmpty()) append(coordinateLabel(lat, lng))
        }.trimEnd(',', ' ')
    }

    private fun coordinateLabel(lat: Double, lng: Double): String {
        return String.format(Locale.US, "%.4f, %.4f", lat, lng)
    }

    private data class GeocodedAddress(
        val displayName: String,
        val countryCode: String?,
        val adminArea: String?
    )

    companion object {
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
