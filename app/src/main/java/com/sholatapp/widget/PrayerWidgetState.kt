package com.sholatapp.widget

/** Represents the prayer data rendered by one Widget instance. */
data class PrayerWidgetState(
    val isLocationAvailable: Boolean = false,
    /** Prayer displayed in the checklist pill. */
    val nextPrayerName: String = "Subuh",
    val nextPrayerNameKey: String = "",
    val nextPrayerDateKey: String = "",
    val nextPrayerTime: String = "--:--",
    /** The analog markers always represent the next two scheduled prayers. */
    val nextScheduledPrayerTotalSeconds: Int = 0,
    val followingScheduledPrayerTotalSeconds: Int = 0,
    val showPrayerHands: Boolean = false,
    val currentHour: Int = 0,
    val currentMinute: Int = 0,
    val currentSecond: Int = 0,
    val isChecked: Boolean = false,
    /** True only when the pill represents a prayer whose time has entered. */
    val isChecklistActionAvailable: Boolean = false,
    val mahfudzotArabic: String = "",
    val mahfudzotMeaning: String = ""
) {
    companion object {
        /** Widget-only preferences: quote rotation never stores checklist state. */
        const val PREFS_NAME = "prayer_widget_prefs"
        const val KEY_MAHFUDZOT_INDEX = "mahfudzot_index"
        const val KEY_LAST_PRAYER_KEY = "last_prayer_key"
    }
}
