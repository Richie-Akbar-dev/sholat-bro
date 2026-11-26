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
        val currentlyFasting = dateKey in loadDates(context)
        return setDate(context, dateKey, isFasting = !currentlyFasting)
    }

    /**
     * Applies one explicit local user intention while preserving every other
     * historical fasting date. UI callers use this from Dispatchers.IO rather
     * than deriving a write from a possibly still-loading snapshot.
     */
    @Synchronized
    fun setDate(context: Context, dateKey: String, isFasting: Boolean): Set<String> {
        val immutable = updatedDates(loadDates(context), dateKey, isFasting)
        saveDates(context, immutable)
        return immutable
    }

    /** Pure explicit-intention reducer used by the optimistic Puasa UI and tests. */
    fun updatedDates(dates: Set<String>, dateKey: String, isFasting: Boolean): Set<String> =
        dates.toMutableSet().apply {
            if (isFasting) add(dateKey) else remove(dateKey)
        }.toSet()

    fun totalCompleted(context: Context): Int = loadDates(context).size
}
