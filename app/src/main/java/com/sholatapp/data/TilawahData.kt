package com.sholatapp.data

import android.content.Context
import android.content.SharedPreferences
import com.sholatapp.model.SurahInfo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

/** A contiguous part of the Qur'an, expressed in both global and surah ayah numbers. */
data class TilawahAyahRef(
    val surahNumber: Int,
    val surahName: String,
    val surahNameArabic: String,
    val ayahStart: Int,
    val ayahEnd: Int,
    val globalStart: Int,
    val globalEnd: Int
)

/**
 * The active khatam plan. The deadline is persisted once and never moves merely
 * because a daily portion was missed. A user can deliberately create a new
 * plan from Settings by choosing another target duration.
 */
data class TilawahProgressInfo(
    val startVerse: Int,
    val versesPerDay: Int,
    val targetDays: Int,
    val totalReadDays: Int,
    val currentStreak: Int,
    val todayRead: Boolean,
    val completionPercent: Float,
    val versesRead: Int,
    val versesRemaining: Int,
    /** yyyyMMdd, kept machine-readable for preferences and tests. */
    val deadlineDate: String,
    /** Includes today. It is one after the deadline has passed. */
    val calendarDaysRemaining: Int
)

/**
 * Creates and tracks the scheduled Mushaf reading plan.
 *
 * The daily amount is intentionally recalculated from the remaining ayat and
 * calendar days every time it is read. For example, a missed day does not push
 * the completion date forward; its ayat are spread across the remaining days.
 */
object TilawahData {

    const val TOTAL_QURAN_VERSES = 6236
    const val DEFAULT_TARGET_DAYS = 365

    private const val PREFS_NAME = "tilawah_prefs"
    private const val KEY_START_VERSE = "start_verse"
    private const val KEY_LEGACY_VERSES_PER_DAY = "verses_per_day"
    private const val KEY_TARGET_DAYS = "target_days"
    private const val KEY_READ_DATES = "read_dates"
    private const val KEY_PLAN_STARTED_AT = "plan_started_at"
    private const val KEY_DEADLINE_DATE = "deadline_date"
    private const val KEY_LAST_READ_DATE = "last_read_date"
    private const val KEY_LAST_READ_START = "last_read_start"
    private const val KEY_LAST_READ_COUNT = "last_read_count"

    // Cumulative verse counts: index = surah number - 1.
    private val cumulativeVerses = intArrayOf(
        7, 293, 493, 669, 789, 954, 1160, 1235, 1364, 1473, 1596, 1707,
        1750, 1802, 1901, 2029, 2140, 2250, 2348, 2483, 2595, 2673, 2791,
        2855, 2932, 3159, 3252, 3340, 3409, 3469, 3503, 3533, 3606, 3660,
        3705, 3788, 3970, 4058, 4133, 4218, 4272, 4325, 4414, 4473, 4510,
        4545, 4583, 4612, 4630, 4675, 4735, 4784, 4846, 4901, 4979, 5075,
        5104, 5126, 5150, 5163, 5177, 5188, 5199, 5217, 5229, 5241, 5271,
        5323, 5375, 5419, 5447, 5475, 5495, 5551, 5591, 5622, 5672, 5712,
        5758, 5800, 5829, 5848, 5884, 5909, 5931, 5948, 5967, 5993, 6023,
        6043, 6058, 6079, 6090, 6098, 6106, 6125, 6130, 6138, 6146, 6157,
        6168, 6176, 6179, 6188, 6193, 6197, 6204, 6207, 6213, 6216, 6221,
        6225, 6230, 6236
    )

    private fun getPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun dateFormatter(): SimpleDateFormat = SimpleDateFormat("yyyyMMdd", Locale.US)

    private fun todayKey(): String = dateFormatter().format(Date())

    private fun normalizeStartVerse(value: Int): Int = value.coerceIn(1, TOTAL_QURAN_VERSES + 1)

    private fun addDays(dateKey: String, days: Int): String {
        val calendar = Calendar.getInstance().apply {
            time = dateFormatter().parse(dateKey) ?: Date()
            add(Calendar.DAY_OF_YEAR, days)
        }
        return dateFormatter().format(calendar.time)
    }

    private fun daysInclusive(fromDate: String, throughDate: String): Int {
        val from = Calendar.getInstance().apply {
            time = dateFormatter().parse(fromDate) ?: Date()
            clearTime()
        }
        val through = Calendar.getInstance().apply {
            time = dateFormatter().parse(throughDate) ?: Date()
            clearTime()
        }
        val milliseconds = through.timeInMillis - from.timeInMillis
        val days = (milliseconds / (24L * 60L * 60L * 1000L)).toInt() + 1
        return days.coerceAtLeast(1)
    }

    private fun Calendar.clearTime() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    /**
     * Adds fixed-deadline fields to users who used the earlier moving plan.
     * Their current unread ayah is preserved and the new deadline starts today,
     * so no already-read progress is silently discarded.
     */
    private fun ensurePlan(context: Context): SharedPreferences {
        val prefs = getPrefs(context)
        if (!prefs.contains(KEY_DEADLINE_DATE)) {
            val targetDays = prefs.getInt(KEY_TARGET_DAYS, DEFAULT_TARGET_DAYS).coerceAtLeast(1)
            val startVerse = normalizeStartVerse(prefs.getInt(KEY_START_VERSE, 1))
            val today = todayKey()
            prefs.edit()
                .putInt(KEY_START_VERSE, startVerse)
                .putInt(KEY_TARGET_DAYS, targetDays)
                .putString(KEY_PLAN_STARTED_AT, today)
                .putString(KEY_DEADLINE_DATE, deadlineFor(today, targetDays))
                .apply()
        }
        return prefs
    }

    /** Returns the inclusive target date for a plan that begins on [startDate]. */
    fun deadlineFor(startDate: String, targetDays: Int): String =
        addDays(startDate, targetDays.coerceAtLeast(1) - 1)

    /**
     * Core fixed-deadline calculation. It is public so the behaviour can be
     * regression-tested without Android preferences.
     */
    fun calculateDailyQuota(versesRemaining: Int, calendarDaysRemaining: Int): Int {
        if (versesRemaining <= 0) return 0
        return ceil(versesRemaining.toDouble() / calendarDaysRemaining.coerceAtLeast(1)).toInt()
    }

    /** Initializes a fresh plan. [versesPerDay] is retained only for API compatibility. */
    fun initializeTracking(
        context: Context,
        startVerse: Int = 1,
        versesPerDay: Int = 20,
        targetDays: Int = DEFAULT_TARGET_DAYS
    ) {
        val safeTargetDays = targetDays.coerceAtLeast(1)
        val today = todayKey()
        getPrefs(context).edit()
            .putInt(KEY_START_VERSE, normalizeStartVerse(startVerse))
            .putInt(KEY_LEGACY_VERSES_PER_DAY, versesPerDay.coerceAtLeast(1))
            .putInt(KEY_TARGET_DAYS, safeTargetDays)
            .putString(KEY_PLAN_STARTED_AT, today)
            .putString(KEY_DEADLINE_DATE, deadlineFor(today, safeTargetDays))
            .putStringSet(KEY_READ_DATES, emptySet())
            .remove(KEY_LAST_READ_DATE)
            .remove(KEY_LAST_READ_START)
            .remove(KEY_LAST_READ_COUNT)
            .apply()
    }

    /**
     * Given a global ayah number (1–6236), returns its surah, surah number,
     * and ayah number in that surah.
     */
    fun getSurahByGlobalAyah(globalAyah: Int): Triple<SurahInfo, Int, Int> {
        require(globalAyah in 1..TOTAL_QURAN_VERSES) {
            "Global ayah must be between 1 and $TOTAL_QURAN_VERSES, got $globalAyah"
        }

        val allSurahs = QuranMetadata.getAllSurahs()
        var previousCumulative = 0
        for (index in cumulativeVerses.indices) {
            if (globalAyah <= cumulativeVerses[index]) {
                return Triple(allSurahs[index], index + 1, globalAyah - previousCumulative)
            }
            previousCumulative = cumulativeVerses[index]
        }

        error("Unable to find surah for ayah $globalAyah")
    }

    /**
     * Converts a global ayah range into one or more per-surah ranges.
     */
    fun getTodayPortion(startVerse: Int, versesPerDay: Int): List<TilawahAyahRef> {
        val safeStart = normalizeStartVerse(startVerse)
        if (safeStart > TOTAL_QURAN_VERSES || versesPerDay <= 0) return emptyList()

        val endVerse = minOf(safeStart + versesPerDay - 1, TOTAL_QURAN_VERSES)
        val result = mutableListOf<TilawahAyahRef>()
        var currentGlobal = safeStart

        while (currentGlobal <= endVerse) {
            val (surah, surahNumber, localAyah) = getSurahByGlobalAyah(currentGlobal)
            val takeFromThisSurah = minOf(
                surah.ayahCount - localAyah + 1,
                endVerse - currentGlobal + 1
            )
            result += TilawahAyahRef(
                surahNumber = surahNumber,
                surahName = surah.nameIndonesian,
                surahNameArabic = surah.nameArabic,
                ayahStart = localAyah,
                ayahEnd = localAyah + takeFromThisSurah - 1,
                globalStart = currentGlobal,
                globalEnd = currentGlobal + takeFromThisSurah - 1
            )
            currentGlobal += takeFromThisSurah
        }
        return result
    }

    fun getTodayPortion(context: Context): List<TilawahAyahRef> {
        val prefs = ensurePlan(context)
        val today = todayKey()
        val progress = getProgress(context)
        // Keep the completed range visible for the rest of its calendar day,
        // instead of immediately replacing it with tomorrow's unread range.
        if (today == prefs.getString(KEY_LAST_READ_DATE, null)) {
            val start = prefs.getInt(KEY_LAST_READ_START, 0)
            val count = prefs.getInt(KEY_LAST_READ_COUNT, 0)
            if (start in 1..TOTAL_QURAN_VERSES && count > 0) {
                return getTodayPortion(start, count)
            }
        }
        return getTodayPortion(progress.startVerse, progress.versesPerDay)
    }

    /**
     * Marks today's calculated portion read once. Calling it repeatedly on the
     * same calendar day is safe and cannot skip another portion.
     */
    fun markTodayAsRead(context: Context) {
        val prefs = ensurePlan(context)
        val today = todayKey()
        val readDates = prefs.getStringSet(KEY_READ_DATES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (today in readDates) return

        val progress = getProgress(context)
        if (progress.versesPerDay <= 0) return

        readDates += today
        prefs.edit()
            .putStringSet(KEY_READ_DATES, readDates)
            .putString(KEY_LAST_READ_DATE, today)
            .putInt(KEY_LAST_READ_START, progress.startVerse)
            .putInt(KEY_LAST_READ_COUNT, progress.versesPerDay)
            .putInt(
                KEY_START_VERSE,
                (progress.startVerse + progress.versesPerDay).coerceAtMost(TOTAL_QURAN_VERSES + 1)
            )
            .apply()
    }

    fun isTodayRead(context: Context): Boolean {
        val prefs = ensurePlan(context)
        return todayKey() in (prefs.getStringSet(KEY_READ_DATES, emptySet()) ?: emptySet())
    }

    fun getProgress(context: Context): TilawahProgressInfo {
        val prefs = ensurePlan(context)
        val startVerse = normalizeStartVerse(prefs.getInt(KEY_START_VERSE, 1))
        val targetDays = prefs.getInt(KEY_TARGET_DAYS, DEFAULT_TARGET_DAYS).coerceAtLeast(1)
        val deadline = prefs.getString(KEY_DEADLINE_DATE, null)
            ?: deadlineFor(todayKey(), targetDays)
        val daysRemaining = daysInclusive(todayKey(), deadline)
        val versesRemaining = (TOTAL_QURAN_VERSES - startVerse + 1).coerceAtLeast(0)
        val dailyQuota = calculateDailyQuota(versesRemaining, daysRemaining)
        val readDates = prefs.getStringSet(KEY_READ_DATES, emptySet()) ?: emptySet()
        val versesRead = TOTAL_QURAN_VERSES - versesRemaining

        return TilawahProgressInfo(
            startVerse = startVerse,
            versesPerDay = dailyQuota,
            targetDays = targetDays,
            totalReadDays = readDates.size,
            currentStreak = getStreak(context),
            todayRead = todayKey() in readDates,
            completionPercent = (versesRead.toFloat() / TOTAL_QURAN_VERSES * 100f).coerceIn(0f, 100f),
            versesRead = versesRead,
            versesRemaining = versesRemaining,
            deadlineDate = deadline,
            calendarDaysRemaining = daysRemaining
        )
    }

    /** Consecutive reading days ending today, or yesterday when today is pending. */
    fun getStreak(context: Context): Int {
        val prefs = ensurePlan(context)
        val readDates = prefs.getStringSet(KEY_READ_DATES, emptySet()) ?: emptySet()
        if (readDates.isEmpty()) return 0

        val calendar = Calendar.getInstance()
        var streak = 0
        for (offset in 0..3650) {
            val day = dateFormatter().format(calendar.time)
            if (day in readDates) {
                streak++
            } else if (offset != 0) {
                break
            }
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun formatDate(dateKey: String): String {
        val parsed = runCatching { dateFormatter().parse(dateKey) }.getOrNull() ?: return dateKey
        return SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(parsed)
    }

    fun resetProgress(context: Context) {
        initializeTracking(context = context, startVerse = 1, targetDays = DEFAULT_TARGET_DAYS)
    }

    /** Retained for compatibility; a fixed-deadline plan always computes its own quota. */
    fun setVersesPerDay(context: Context, count: Int) {
        ensurePlan(context).edit().putInt(KEY_LEGACY_VERSES_PER_DAY, count.coerceAtLeast(1)).apply()
    }

    /**
     * An intentional target edit starts a newly dated plan from today's remaining
     * ayah. Missing a day, by contrast, never calls this and never shifts the
     * existing deadline.
     */
    fun setTargetDays(context: Context, days: Int) {
        val safeDays = days.coerceAtLeast(1)
        val prefs = ensurePlan(context)
        val today = todayKey()
        prefs.edit()
            .putInt(KEY_TARGET_DAYS, safeDays)
            .putString(KEY_PLAN_STARTED_AT, today)
            .putString(KEY_DEADLINE_DATE, deadlineFor(today, safeDays))
            .apply()
    }
}
