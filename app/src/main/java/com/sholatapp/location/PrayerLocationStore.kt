package com.sholatapp.location

import android.content.Context
import android.content.SharedPreferences
import java.util.TimeZone

/**
 * One shared source of truth for the prayer location.
 *
 * The app, widget, boot receiver, and alarm scheduler must all read these same
 * keys. Keeping this in one place prevents a widget from silently falling back
 * to Jakarta while the app is using the user's actual coordinates.
 */
data class PrayerLocation(
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val detectedTimeZoneId: String,
    val timeZoneId: String,
    val updatedAtMillis: Long,
    val isTimeZoneOverridden: Boolean
) {
    val timeZone: TimeZone
        get() = TimeZone.getTimeZone(timeZoneId)
}

object PrayerLocationStore {
    const val PREFS_NAME = "sholat_prefs"

    private const val KEY_LATITUDE = "last_latitude"
    private const val KEY_LONGITUDE = "last_longitude"
    private const val KEY_LOCATION_NAME = "last_location_name"
    private const val KEY_DETECTED_TIME_ZONE = "last_detected_timezone_id"
    private const val KEY_TIME_ZONE_OVERRIDE = "timezone_override"
    private const val KEY_UPDATED_AT = "last_location_updated_at"

    fun preferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveLocation(
        context: Context,
        latitude: Double,
        longitude: Double,
        address: String,
        detectedTimeZoneId: String,
        updatedAtMillis: Long = System.currentTimeMillis()
    ) {
        require(latitude in -90.0..90.0) { "Latitude tidak valid" }
        require(longitude in -180.0..180.0) { "Longitude tidak valid" }

        val safeTimeZoneId = normalizeTimeZoneId(
            detectedTimeZoneId,
            latitude,
            longitude
        )
        preferences(context).edit()
            .putFloat(KEY_LATITUDE, latitude.toFloat())
            .putFloat(KEY_LONGITUDE, longitude.toFloat())
            .putString(KEY_LOCATION_NAME, address)
            .putString(KEY_DETECTED_TIME_ZONE, safeTimeZoneId)
            .putLong(KEY_UPDATED_AT, updatedAtMillis)
            .apply()
    }

    /**
     * Loads both current data and location values saved by the previous app
     * version. Older records have no timezone; in that case it is resolved
     * once from their stored coordinates.
     */
    fun loadLocation(context: Context): PrayerLocation? {
        val prefs = preferences(context)
        if (!prefs.contains(KEY_LATITUDE) || !prefs.contains(KEY_LONGITUDE)) return null

        val latitude = readCoordinate(prefs, KEY_LATITUDE) ?: return null
        val longitude = readCoordinate(prefs, KEY_LONGITUDE) ?: return null
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null

        val address = prefs.getString(KEY_LOCATION_NAME, "") ?: ""
        val detectedTimeZoneId = normalizeTimeZoneId(
            prefs.getString(KEY_DETECTED_TIME_ZONE, null),
            latitude,
            longitude
        )
        val overrideTimeZoneId = getTimeZoneOverride(context)
        return PrayerLocation(
            latitude = latitude,
            longitude = longitude,
            address = address,
            detectedTimeZoneId = detectedTimeZoneId,
            timeZoneId = overrideTimeZoneId ?: detectedTimeZoneId,
            updatedAtMillis = prefs.getLong(KEY_UPDATED_AT, 0L),
            isTimeZoneOverridden = overrideTimeZoneId != null
        )
    }

    fun setTimeZoneOverride(context: Context, timeZoneId: String?) {
        require(timeZoneId == null || PrayerTimeZoneResolver.isSupported(timeZoneId)) {
            "Zona waktu manual tidak didukung"
        }
        preferences(context).edit().apply {
            if (timeZoneId == null) remove(KEY_TIME_ZONE_OVERRIDE)
            else putString(KEY_TIME_ZONE_OVERRIDE, timeZoneId)
        }.apply()
    }

    fun getTimeZoneOverride(context: Context): String? {
        val value = preferences(context).getString(KEY_TIME_ZONE_OVERRIDE, null)
        return value?.takeIf { PrayerTimeZoneResolver.isSupported(it) }
    }

    private fun readCoordinate(prefs: SharedPreferences, key: String): Double? {
        return try {
            prefs.getFloat(key, Float.NaN).toDouble().takeIf { it.isFinite() }
        } catch (_: ClassCastException) {
            null
        }
    }

    private fun normalizeTimeZoneId(
        candidate: String?,
        latitude: Double,
        longitude: Double
    ): String {
        if (candidate != null && candidate in TimeZone.getAvailableIDs()) return candidate
        return PrayerTimeZoneResolver.resolve(latitude, longitude).id
    }
}
