package com.sholatapp.data

import android.content.Context
import com.sholatapp.model.DzikirCategory
import com.sholatapp.model.DzikirItem

/** Exact result shown after resetting only the currently active Dzikir progress. */
internal data class DzikirResetResult(
    val dailyEntriesRemoved: Int,
    val afterPrayerEntriesRemoved: Int,
    val activePrayerName: String
)

/**
 * Local persistence boundary for Dzikir counters.
 *
 * The caller supplies the already-resolved local day and Setelah Sholat window,
 * so this data-layer store has no dependency on Compose or screen navigation.
 * Its functions are synchronous by design and must be invoked from
 * [kotlinx.coroutines.Dispatchers.IO].
 */
internal object DzikirProgressStore {
    private const val PREFS_NAME = "dzikir_prefs"

    /** Builds the stable key shared by the Dzikir screen and Mutaba'ah source. */
    fun storageKey(
        item: DzikirItem,
        dailyDateKey: String,
        afterPrayerWindowKey: String
    ): String = when (item.category) {
        DzikirCategory.SETELAH_SHOLAT -> "after_prayer_${afterPrayerWindowKey}_${item.id}"
        else -> "${dailyDateKey}_${item.id}"
    }

    /** Reads the active daily and after-prayer counters in one local snapshot. */
    fun loadCounts(
        context: Context,
        items: List<DzikirItem>,
        dailyDateKey: String,
        afterPrayerWindowKey: String
    ): Map<String, Int> {
        val preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return items.associate { item ->
            item.id to preferences.getInt(
                storageKey(item, dailyDateKey, afterPrayerWindowKey),
                0
            ).coerceAtLeast(0)
        }
    }

    /** Persists one optimistic counter update after the UI has already rendered it. */
    fun saveCount(context: Context, key: String, count: Int) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(key, count.coerceAtLeast(0))
            .apply()
    }

    /**
     * Keeps reset behaviour narrowly scoped. Historical Dzikir keys are never
     * enumerated or cleared: only the supplied local day's ordinary counters
     * and one active Setelah Sholat window are removed.
     */
    fun resetActive(
        context: Context,
        dailyDateKey: String,
        afterPrayerWindowKey: String,
        activePrayerName: String
    ): DzikirResetResult {
        val preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = preferences.edit()
        var dailyEntriesRemoved = 0
        var afterPrayerEntriesRemoved = 0

        DzikirData.getAllDzikir().forEach { item ->
            val key = storageKey(item, dailyDateKey, afterPrayerWindowKey)
            if (preferences.contains(key)) {
                if (item.category == DzikirCategory.SETELAH_SHOLAT) {
                    afterPrayerEntriesRemoved++
                } else {
                    dailyEntriesRemoved++
                }
                editor.remove(key)
            }
        }
        editor.apply()

        return DzikirResetResult(
            dailyEntriesRemoved = dailyEntriesRemoved,
            afterPrayerEntriesRemoved = afterPrayerEntriesRemoved,
            activePrayerName = activePrayerName
        )
    }
}
