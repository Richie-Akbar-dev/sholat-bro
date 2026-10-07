package com.sholatapp.widget

/**
 * Represents the state displayed by the prayer widget.
 * All data is computed from SharedPreferences + PrayerCalculator.
 */
data class PrayerWidgetState(
    val isLocationAvailable: Boolean = false,
    val nextPrayerName: String = "Subuh",
    val nextPrayerTime: String = "--:--",
    val nextPrayerTotalSeconds: Int = 0,
    val secondPrayerTotalSeconds: Int = 0,
    val currentHour: Int = 0,
    val currentMinute: Int = 0,
    val currentSecond: Int = 0,
    val isChecked: Boolean = false,
    val mahfudzotArabic: String = "",
    val mahfudzotMeaning: String = "",
    val minutesUntilPrayer: Int = 0,
    val isPrayerPassed: Boolean = false
) {
    /**
     * Pill alpha: 1.0 when upcoming, fades when passed.
     */
    val pillAlpha: Float
        get() = when {
            isChecked -> 0.3f
            isPrayerPassed -> 0.3f
            minutesUntilPrayer <= 30 -> 0.7f
            else -> 1.0f
        }

    /**
     * Whether the pill should pulse (within 30 minutes of prayer time).
     */
    val shouldPulse: Boolean
        get() = !isChecked && !isPrayerPassed && minutesUntilPrayer in 1..30

    companion object {
        const val PREFS_NAME = "prayer_widget_prefs"
        const val KEY_CHECKED_PRAYER = "checked_prayer_key"
        const val KEY_MAHFUDZOT_INDEX = "mahfudzot_index"
        const val KEY_LAST_PRAYER_KEY = "last_prayer_key"
    }
}
