package com.sholatapp.data

import android.content.Context

/**
 * One date-and-prayer-keyed checklist shared by the main app and the home-screen
 * widget. The legacy daily StringSet is read and updated during the transition
 * so existing completed prayers remain visible after an app update.
 */
object PrayerChecklistStore {
    private const val PREFS_NAME = "sholat_checklist"
    private const val ENTRY_PREFIX = "prayer_checked_"
    private const val LEGACY_DAILY_SUFFIX = "_checked"

    private val supportedPrayerKeys = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    private val dateKeyPattern = Regex("\\d{8}")

    /** Returns all checked fardhu prayers for [dateKey]. */
    fun checkedPrayerKeys(context: Context, dateKey: String): Set<String> {
        if (!isValidDateKey(dateKey)) return emptySet()

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val legacy = prefs.getStringSet("$dateKey$LEGACY_DAILY_SUFFIX", emptySet())
            ?.filterTo(mutableSetOf()) { it in supportedPrayerKeys }
            ?: emptySet()
        val keyed = supportedPrayerKeys.filterTo(mutableSetOf()) { prayerKey ->
            prefs.getBoolean(entryKey(dateKey, prayerKey), false)
        }
        return legacy + keyed
    }

    /**
     * Marks exactly one fardhu prayer on one local date as complete.
     * Returns false for malformed dates or unsupported prayer keys.
     */
    fun markChecked(context: Context, dateKey: String, prayerKey: String): Boolean {
        if (!isValidDateKey(dateKey) || prayerKey !in supportedPrayerKeys) return false

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val merged = checkedPrayerKeys(context, dateKey).toMutableSet().apply { add(prayerKey) }
        prefs.edit()
            .putBoolean(entryKey(dateKey, prayerKey), true)
            // Maintain the former one-set-per-day shape for users upgrading
            // from earlier versions of the app.
            .putStringSet("$dateKey$LEGACY_DAILY_SUFFIX", merged)
            .apply()
        return true
    }

    /** Removes one current prayer completion when a user corrects a mistake. */
    fun unmarkChecked(context: Context, dateKey: String, prayerKey: String): Boolean {
        if (!isValidDateKey(dateKey) || prayerKey !in supportedPrayerKeys) return false

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val remaining = checkedPrayerKeys(context, dateKey).toMutableSet().apply { remove(prayerKey) }
        prefs.edit().apply {
            remove(entryKey(dateKey, prayerKey))
            if (remaining.isEmpty()) remove("$dateKey$LEGACY_DAILY_SUFFIX")
            else putStringSet("$dateKey$LEGACY_DAILY_SUFFIX", remaining)
        }.apply()
        return true
    }

    fun isSupportedPrayerKey(prayerKey: String?): Boolean =
        prayerKey != null && prayerKey in supportedPrayerKeys

    fun isValidDateKey(dateKey: String?): Boolean = dateKey != null && dateKeyPattern.matches(dateKey)

    private fun entryKey(dateKey: String, prayerKey: String): String =
        "$ENTRY_PREFIX${dateKey}_$prayerKey"
}
