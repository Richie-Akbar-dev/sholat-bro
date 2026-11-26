package com.sholatapp.data

import android.content.Context

/**
 * A user-editable local label for the mosque nearest their usual prayer place.
 * Mubin intentionally does not call a map or mosque-directory API; the
 * fallback is presented as an area/coordinate hint rather than an invented mosque name.
 */
object LocalPrayerPlaceStore {
    private const val PREFS_NAME = "local_prayer_place_prefs"
    private const val KEY_NEAREST_MOSQUE_NAME = "nearest_mosque_name"

    fun mosqueName(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NEAREST_MOSQUE_NAME, "")
            ?.trim()
            .orEmpty()

    fun saveMosqueName(context: Context, name: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NEAREST_MOSQUE_NAME, name.trim())
            .apply()
    }

    fun displayName(context: Context, locationHint: String): String {
        val savedName = mosqueName(context)
        return when {
            savedName.isNotBlank() -> savedName
            locationHint.isNotBlank() && locationHint != "Mendeteksi lokasi..." ->
                "Area sekitar koordinat $locationHint"
            else -> "Belum ditetapkan"
        }
    }
}
