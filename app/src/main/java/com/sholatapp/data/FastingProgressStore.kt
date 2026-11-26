package com.sholatapp.data

import android.content.Context

/**
 * Local-only fasting tracker shared by Puasa and the Profile summary. Keeping
 * the keys here avoids two screens drifting onto separate copies of the same
 * private preference data.
 */
object FastingProgressStore {
    private const val PREFS_NAME = "puasa_prefs"
    private const val KEY_FASTED_DATES = "fasted_dates"

    fun loadDates(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_FASTED_DATES, emptySet())
            ?.toSet()
            .orEmpty()

    fun saveDates(context: Context, dates: Set<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_FASTED_DATES, dates.toSet())
            .apply()
    }

    fun toggleDate(context: Context, dateKey: String): Set<String> {
        val updated = loadDates(context).toMutableSet()
        if (!updated.add(dateKey)) updated.remove(dateKey)
        val immutable = updated.toSet()
        saveDates(context, immutable)
        return immutable
    }

    fun totalCompleted(context: Context): Int = loadDates(context).size
}
