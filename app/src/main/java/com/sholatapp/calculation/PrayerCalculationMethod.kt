package com.sholatapp.calculation

import android.content.Context
import com.sholatapp.location.PrayerLocationStore

/**
 * Locally stored prayer-time conventions. KEMENAG RI remains the default so
 * existing schedules, alarms, and Widgets keep their established behaviour
 * unless the user deliberately chooses another convention.
 */
enum class PrayerCalculationMethod(
    val preferenceValue: String,
    val displayName: String,
    val summary: String,
    val fajrAltitude: Double,
    val ishaAltitude: Double,
    val asrFactor: Double,
    val ihtiyatMinutes: Double
) {
    KEMENAG_RI(
        preferenceValue = "kemenag_ri",
        displayName = "KEMENAG RI",
        summary = "Fajr 20° · Isya 18° · ihtiyat 2 menit",
        fajrAltitude = -20.0,
        ishaAltitude = -18.0,
        asrFactor = 1.0,
        ihtiyatMinutes = 2.0
    ),
    MUSLIM_WORLD_LEAGUE(
        preferenceValue = "muslim_world_league",
        displayName = "Muslim World League",
        summary = "Fajr 18° · Isya 17° · Syafi'i",
        fajrAltitude = -18.0,
        ishaAltitude = -17.0,
        asrFactor = 1.0,
        ihtiyatMinutes = 0.0
    );

    companion object {
        fun fromPreferenceValue(value: String?): PrayerCalculationMethod =
            entries.firstOrNull { it.preferenceValue == value } ?: KEMENAG_RI
    }
}

/**
 * Shares the calculation preference with the app, alarm receivers, and home
 * screen Widgets. The underlying SharedPreferences file already belongs to
 * local prayer settings, so no cloud or account state is introduced.
 */
object PrayerCalculationPreferences {
    private const val KEY_METHOD = "prayer_calculation_method"

    fun get(context: Context): PrayerCalculationMethod =
        PrayerCalculationMethod.fromPreferenceValue(
            PrayerLocationStore.preferences(context).getString(KEY_METHOD, null)
        )

    fun set(context: Context, method: PrayerCalculationMethod) {
        PrayerLocationStore.preferences(context)
            .edit()
            .putString(KEY_METHOD, method.preferenceValue)
            .apply()
    }
}
