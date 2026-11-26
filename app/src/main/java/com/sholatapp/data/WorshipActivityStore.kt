package com.sholatapp.data

import android.content.Context
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.DzikirCategory
import com.sholatapp.model.PrayerInfo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Combines reliable worship events from the dedicated features with the manual
 * Mutaba'ah entries. Only activities with a real source of truth are automatic;
 * sunnah, akhlak, doa, and other personal practices remain user-markable.
 */
object WorshipActivityStore {
    private const val PREFS_NAME = "mutabaah_prefs"
    private const val COMPLETED_SUFFIX = "_completed"
    private const val DZIKIR_PREFS_NAME = "dzikir_prefs"

    private val prayerItemIds = mapOf(
        PrayerInfo.FAJR to "sholat_fardhu_subuh",
        PrayerInfo.DHUHR to "sholat_fardhu_dzuhur",
        PrayerInfo.ASR to "sholat_fardhu_ashar",
        PrayerInfo.MAGHRIB to "sholat_fardhu_maghrib",
        PrayerInfo.ISHA to "sholat_fardhu_isya"
    )

    /** Items owned by another feature and therefore not manually mutable. */
    val synchronizedItemIds: Set<String> = (prayerItemIds.values + setOf(
        "dzikir_pagi",
        "dzikir_petang",
        "dzikir_setelah_sholat",
        "quran_tilawah"
    )).toSet()

    fun currentDateKey(context: Context, nowMillis: Long = System.currentTimeMillis()): String {
        val timeZone = PrayerLocationStore.loadLocation(context)?.timeZone ?: TimeZone.getDefault()
        return localDateKey(timeZone, nowMillis)
    }

    /** Pure local date key shared by rollover code and regression tests. */
    fun localDateKey(timeZone: TimeZone, nowMillis: Long): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).apply { this.timeZone = timeZone }
            .format(Date(nowMillis))

    /**
     * Calculates the next date boundary in the same saved prayer timezone used
     * by [currentDateKey]. Callers use it on IO to align a long-lived UI model
     * with local 00:00 instead of polling up to a minute late.
     */
    fun millisUntilNextLocalMidnight(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val timeZone = PrayerLocationStore.loadLocation(context)?.timeZone ?: TimeZone.getDefault()
        return millisUntilNextLocalMidnight(timeZone, nowMillis)
    }

    /** Pure timezone-aware boundary calculation for midnight rollover tests. */
    fun millisUntilNextLocalMidnight(timeZone: TimeZone, nowMillis: Long): Long {
        val nextMidnight = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (nextMidnight.timeInMillis - nowMillis).coerceAtLeast(1L)
    }

    /** Returns all completed items for one local prayer date. */
    fun completedIds(context: Context, dateKey: String = currentDateKey(context)): Set<String> {
        val automatic = automaticCompletedIds(context, dateKey)
        val manual = manualCompletedIds(context, dateKey).toMutableSet()

        // From this version onward, live Fardhu/Dzikir/Tilawah state is owned
        // by the actual feature, not a duplicate manual Mutaba'ah checkbox.
        if (dateKey == currentDateKey(context)) {
            manual.removeAll(synchronizedItemIds)
        }
        return manual + automatic
    }

    fun automaticCompletedIds(context: Context, dateKey: String): Set<String> {
        val completed = mutableSetOf<String>()

        PrayerChecklistStore.checkedPrayerKeys(context, dateKey).forEach { prayerKey ->
            prayerItemIds[prayerKey]?.let(completed::add)
        }

        val dzikirPrefs = context.getSharedPreferences(DZIKIR_PREFS_NAME, Context.MODE_PRIVATE)
        if (isDzikirCategoryComplete(dzikirPrefs, dateKey, DzikirCategory.PAGI)) {
            completed += "dzikir_pagi"
        }
        if (isDzikirCategoryComplete(dzikirPrefs, dateKey, DzikirCategory.PETANG)) {
            completed += "dzikir_petang"
        }
        if (isAnyAfterPrayerDzikirComplete(dzikirPrefs, dateKey)) {
            completed += "dzikir_setelah_sholat"
        }

        if (TilawahData.wasReadOn(context, dateKey)) {
            completed += "quran_tilawah"
        }

        return completed
    }

    /** Removes old duplicate manual values for today's automatically synced items. */
    fun normalizeCurrentManualEntries(context: Context) {
        val dateKey = currentDateKey(context)
        val prefs = prefs(context)
        val existing = prefs.getStringSet("$dateKey$COMPLETED_SUFFIX", emptySet())?.toMutableSet()
            ?: return
        if (!existing.removeAll(synchronizedItemIds)) return
        prefs.edit().putStringSet("$dateKey$COMPLETED_SUFFIX", existing).apply()
    }

    fun toggleManualItem(context: Context, itemId: String): Set<String> {
        val dateKey = currentDateKey(context)
        val current = manualCompletedIds(context, dateKey).toMutableSet()
        if (itemId in synchronizedItemIds) return current
        if (itemId in current) current.remove(itemId) else current.add(itemId)
        prefs(context).edit().putStringSet("$dateKey$COMPLETED_SUFFIX", current).apply()
        return current
    }

    /** Consecutive days with every Mutaba'ah item completed, ending today. */
    fun completeDayStreak(context: Context, maxDays: Int = 365): Int {
        val knownIds = MutabaahData.getAllItems().mapTo(mutableSetOf()) { it.id }
        if (knownIds.isEmpty()) return 0
        val timeZone = PrayerLocationStore.loadLocation(context)?.timeZone ?: TimeZone.getDefault()
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.US).apply { this.timeZone = timeZone }
        val calendar = Calendar.getInstance(timeZone)
        var streak = 0
        repeat(maxDays.coerceAtLeast(0)) {
            val dateKey = formatter.format(calendar.time)
            val completed = completedIds(context, dateKey).count { it in knownIds }
            if (completed < knownIds.size) return streak
            streak++
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun manualCompletedIds(context: Context, dateKey: String): Set<String> =
        prefs(context).getStringSet("$dateKey$COMPLETED_SUFFIX", emptySet())?.toSet() ?: emptySet()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun isDzikirCategoryComplete(
        prefs: android.content.SharedPreferences,
        dateKey: String,
        category: DzikirCategory
    ): Boolean {
        val items = DzikirData.getAllDzikir().filter { it.category == category }
        return items.isNotEmpty() && items.all { item ->
            prefs.getInt("${dateKey}_${item.id}", 0) >= item.targetCount
        }
    }

    private fun isAnyAfterPrayerDzikirComplete(
        prefs: android.content.SharedPreferences,
        dateKey: String
    ): Boolean {
        val items = DzikirData.getAllDzikir().filter {
            it.category == DzikirCategory.SETELAH_SHOLAT
        }
        if (items.isEmpty()) return false
        val prayerKeys = listOf(
            PrayerInfo.FAJR,
            PrayerInfo.DHUHR,
            PrayerInfo.ASR,
            PrayerInfo.MAGHRIB,
            PrayerInfo.ISHA
        )
        return prayerKeys.any { prayerKey ->
            items.all { item ->
                prefs.getInt("after_prayer_${dateKey}_${prayerKey}_${item.id}", 0) >= item.targetCount
            }
        }
    }
}
