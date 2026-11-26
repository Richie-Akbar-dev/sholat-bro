package com.sholatapp.data

import android.content.Context
import android.content.SharedPreferences
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.SurahInfo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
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
 * because a daily portion was missed. A user can queue a revised plan from
 * Settings; it becomes active on the next local day.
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
    val calendarDaysRemaining: Int,
    /** A user-selected duration that is intentionally held until the next local day. */
    val pendingTargetDays: Int? = null,
    /** yyyyMMdd, the local date on which [pendingTargetDays] becomes active. */
    val pendingEffectiveDate: String? = null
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
    private const val KEY_TARGET_DAYS = "target_days"
    private const val KEY_PENDING_TARGET_DAYS = "pending_target_days"
    private const val KEY_PENDING_EFFECTIVE_DATE = "pending_target_effective_date"
    /** Dates completed in the active khatam plan. */
    private const val KEY_READ_DATES = "read_dates"
    /** Cumulative local reading dates retained across completed plans for streaks. */
    private const val KEY_HISTORY_READ_DATES = "history_read_dates"
    private const val KEY_PLAN_STARTED_AT = "plan_started_at"
    private const val KEY_DEADLINE_DATE = "deadline_date"
    private const val KEY_LAST_READ_DATE = "last_read_date"
    private const val KEY_LAST_READ_START = "last_read_start"
    private const val KEY_LAST_READ_COUNT = "last_read_count"
    private const val KEY_COMPLETED_KHATAM_COUNT = "completed_khatam_count"
    private const val KEY_CURRENT_PLAN_COMPLETION_RECORDED = "current_plan_completion_recorded"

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

    /** A plan uses the same local day as the selected prayer location. */
    private fun planTimeZone(context: Context): TimeZone =
        PrayerLocationStore.loadLocation(context)?.timeZone ?: TimeZone.getDefault()

    private fun dateFormatter(timeZone: TimeZone = TimeZone.getDefault()): SimpleDateFormat =
        SimpleDateFormat("yyyyMMdd", Locale.US).apply { this.timeZone = timeZone }

    private fun todayKey(context: Context): String =
        dateFormatter(planTimeZone(context)).format(Date())

    /** Current calendar date for the active prayer-location timezone. */
    fun currentPlanDateKey(context: Context): String = todayKey(context)

    /** Exact remaining delay to the next prayer-location local midnight. */
    fun millisUntilNextPlanMidnight(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Long = millisUntilNextMidnight(planTimeZone(context), nowMillis)

    /** Pure local-midnight calculation used by the plan and unit tests. */
    fun millisUntilNextMidnight(timeZone: TimeZone, nowMillis: Long): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (calendar.timeInMillis - nowMillis).coerceAtLeast(1L)
    }

    private fun normalizeStartVerse(value: Int): Int = value.coerceIn(1, TOTAL_QURAN_VERSES + 1)

    private fun addDays(dateKey: String, days: Int, timeZone: TimeZone): String {
        val formatter = dateFormatter(timeZone)
        val calendar = Calendar.getInstance(timeZone).apply {
            time = formatter.parse(dateKey) ?: Date()
            add(Calendar.DAY_OF_YEAR, days)
        }
        return formatter.format(calendar.time)
    }

    private fun daysInclusive(fromDate: String, throughDate: String, timeZone: TimeZone): Int {
        val formatter = dateFormatter(timeZone)
        val from = Calendar.getInstance(timeZone).apply {
            time = formatter.parse(fromDate) ?: Date()
            clearTime()
        }
        val through = Calendar.getInstance(timeZone).apply {
            time = formatter.parse(throughDate) ?: Date()
            clearTime()
        }
        if (from.after(through)) return 1

        var days = 1
        while (from.before(through)) {
            from.add(Calendar.DAY_OF_YEAR, 1)
            days++
        }
        return days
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
        val timeZone = planTimeZone(context)
        val today = todayKey(context)
        val editor = prefs.edit()
        var needsWrite = false

        if (!prefs.contains(KEY_DEADLINE_DATE)) {
            val targetDays = prefs.getInt(KEY_TARGET_DAYS, DEFAULT_TARGET_DAYS).coerceAtLeast(1)
            val startVerse = normalizeStartVerse(prefs.getInt(KEY_START_VERSE, 1))
            editor
                .putInt(KEY_START_VERSE, startVerse)
                .putInt(KEY_TARGET_DAYS, targetDays)
                .putString(KEY_PLAN_STARTED_AT, today)
                .putString(KEY_DEADLINE_DATE, deadlineFor(today, targetDays, timeZone))
            needsWrite = true
        }

        // Earlier versions kept a single set for both the current plan and a
        // user's long-term streak. Seed the durable history once so upgrading
        // never erases a genuine reading streak when a new plan begins.
        if (!prefs.contains(KEY_HISTORY_READ_DATES)) {
            val legacyDates = prefs.getStringSet(KEY_READ_DATES, emptySet())?.toSet() ?: emptySet()
            editor.putStringSet(KEY_HISTORY_READ_DATES, legacyDates)
            needsWrite = true
        }
        if (needsWrite) editor.apply()

        applyPendingTargetIfDue(prefs, today, timeZone)
        return prefs
    }

    /**
     * Promotes a saved target only after its promised local-date boundary. The
     * existing start verse is deliberately left untouched, so the new deadline
     * is calculated from exactly the ayat that remain tomorrow.
     */
    private fun applyPendingTargetIfDue(
        prefs: SharedPreferences,
        today: String,
        timeZone: TimeZone
    ) {
        val pendingDays = prefs.getInt(KEY_PENDING_TARGET_DAYS, 0).takeIf { it > 0 }
        val effectiveDate = prefs.getString(KEY_PENDING_EFFECTIVE_DATE, null)
        if (pendingDays == null || effectiveDate == null || today < effectiveDate) return

        prefs.edit()
            .putInt(KEY_TARGET_DAYS, pendingDays)
            .putString(KEY_PLAN_STARTED_AT, effectiveDate)
            .putString(KEY_DEADLINE_DATE, deadlineFor(effectiveDate, pendingDays, timeZone))
            .remove(KEY_PENDING_TARGET_DAYS)
            .remove(KEY_PENDING_EFFECTIVE_DATE)
            .apply()
    }

    /** Testable local-date boundary used for a newly saved target. */
    internal fun nextTargetEffectiveDate(today: String, timeZone: TimeZone): String =
        addDays(today, 1, timeZone)

    /** Returns the inclusive target date for a plan that begins on [startDate]. */
    fun deadlineFor(
        startDate: String,
        targetDays: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String = addDays(startDate, targetDays.coerceAtLeast(1) - 1, timeZone)

    /**
     * Core fixed-deadline calculation. It is public so the behaviour can be
     * regression-tested without Android preferences.
     */
    fun calculateDailyQuota(versesRemaining: Int, calendarDaysRemaining: Int): Int {
        if (versesRemaining <= 0) return 0
        return ceil(versesRemaining.toDouble() / calendarDaysRemaining.coerceAtLeast(1)).toInt()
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
        val today = todayKey(context)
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
        val today = todayKey(context)
        val planReadDates = prefs.getStringSet(KEY_READ_DATES, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (today in planReadDates) return

        val progress = getProgress(context)
        if (progress.versesPerDay <= 0) return

        val historyReadDates = prefs.getStringSet(KEY_HISTORY_READ_DATES, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()
        planReadDates += today
        historyReadDates += today
        val nextStartVerse = (progress.startVerse + progress.versesPerDay)
            .coerceAtMost(TOTAL_QURAN_VERSES + 1)
        val reachedKhatam = nextStartVerse > TOTAL_QURAN_VERSES
        val completionAlreadyRecorded = prefs.getBoolean(KEY_CURRENT_PLAN_COMPLETION_RECORDED, false)
        val editor = prefs.edit()
            .putStringSet(KEY_READ_DATES, planReadDates)
            .putStringSet(KEY_HISTORY_READ_DATES, historyReadDates)
            .putString(KEY_LAST_READ_DATE, today)
            .putInt(KEY_LAST_READ_START, progress.startVerse)
            .putInt(KEY_LAST_READ_COUNT, progress.versesPerDay)
            .putInt(KEY_START_VERSE, nextStartVerse)
        if (reachedKhatam && !completionAlreadyRecorded) {
            editor
                .putInt(
                    KEY_COMPLETED_KHATAM_COUNT,
                    completedKhatamCount(
                        prefs.getInt(KEY_COMPLETED_KHATAM_COUNT, 0),
                        progress.startVerse
                    ) + 1
                )
                .putBoolean(KEY_CURRENT_PLAN_COMPLETION_RECORDED, true)
        }
        editor.apply()
    }

    /**
     * Starts a fresh plan only after the current Qur'an has been completed.
     * The total-khatam counter and cumulative streak dates stay intact, while
     * plan-local portions and completion guards are reset for the new cycle.
     */
    fun startNextKhatamPlan(context: Context, targetDays: Int): Boolean {
        val prefs = ensurePlan(context)
        val currentStart = normalizeStartVerse(prefs.getInt(KEY_START_VERSE, 1))
        if (currentStart <= TOTAL_QURAN_VERSES) return false

        val safeTargetDays = targetDays.coerceIn(1, 3650)
        val timeZone = planTimeZone(context)
        val today = todayKey(context)
        val carriedTotal = completedKhatamCount(
            prefs.getInt(KEY_COMPLETED_KHATAM_COUNT, 0),
            currentStart
        )
        prefs.edit()
            .putInt(KEY_START_VERSE, 1)
            .putInt(KEY_TARGET_DAYS, safeTargetDays)
            .putString(KEY_PLAN_STARTED_AT, today)
            .putString(KEY_DEADLINE_DATE, deadlineFor(today, safeTargetDays, timeZone))
            .putStringSet(KEY_READ_DATES, emptySet())
            .putInt(KEY_COMPLETED_KHATAM_COUNT, carriedTotal)
            .putBoolean(KEY_CURRENT_PLAN_COMPLETION_RECORDED, false)
            .remove(KEY_PENDING_TARGET_DAYS)
            .remove(KEY_PENDING_EFFECTIVE_DATE)
            .remove(KEY_LAST_READ_DATE)
            .remove(KEY_LAST_READ_START)
            .remove(KEY_LAST_READ_COUNT)
            .apply()
        return true
    }

    /** Total completed Khatam recorded on this device, with a safe legacy fallback. */
    fun totalCompletedKhatam(context: Context): Int {
        val prefs = ensurePlan(context)
        return completedKhatamCount(
            prefs.getInt(KEY_COMPLETED_KHATAM_COUNT, 0),
            prefs.getInt(KEY_START_VERSE, 1)
        )
    }

    /** Pure migration guard shared by profile totals and a new-plan rollover. */
    internal fun completedKhatamCount(recordedCount: Int, startVerse: Int): Int {
        val recorded = recordedCount.coerceAtLeast(0)
        return if (recorded == 0 && startVerse > TOTAL_QURAN_VERSES) 1 else recorded
    }

    /** Returns whether any Tilawah portion was completed on [dateKey]. */
    fun wasReadOn(context: Context, dateKey: String): Boolean {
        val prefs = ensurePlan(context)
        return prefs.getStringSet(KEY_HISTORY_READ_DATES, emptySet())?.contains(dateKey) == true
    }

    fun getProgress(context: Context): TilawahProgressInfo {
        val prefs = ensurePlan(context)
        val timeZone = planTimeZone(context)
        val today = todayKey(context)
        val startVerse = normalizeStartVerse(prefs.getInt(KEY_START_VERSE, 1))
        val targetDays = prefs.getInt(KEY_TARGET_DAYS, DEFAULT_TARGET_DAYS).coerceAtLeast(1)
        val deadline = prefs.getString(KEY_DEADLINE_DATE, null)
            ?: deadlineFor(today, targetDays, timeZone)
        val daysRemaining = daysInclusive(today, deadline, timeZone)
        val versesRemaining = (TOTAL_QURAN_VERSES - startVerse + 1).coerceAtLeast(0)
        val dailyQuota = calculateDailyQuota(versesRemaining, daysRemaining)
        val planReadDates = prefs.getStringSet(KEY_READ_DATES, emptySet()) ?: emptySet()
        val versesRead = TOTAL_QURAN_VERSES - versesRemaining
        val pendingDays = prefs.getInt(KEY_PENDING_TARGET_DAYS, 0).takeIf { it > 0 }
        val pendingEffectiveDate = prefs.getString(KEY_PENDING_EFFECTIVE_DATE, null)

        return TilawahProgressInfo(
            startVerse = startVerse,
            versesPerDay = dailyQuota,
            targetDays = targetDays,
            totalReadDays = planReadDates.size,
            currentStreak = getStreak(context),
            todayRead = today in planReadDates,
            completionPercent = (versesRead.toFloat() / TOTAL_QURAN_VERSES * 100f).coerceIn(0f, 100f),
            versesRead = versesRead,
            versesRemaining = versesRemaining,
            deadlineDate = deadline,
            calendarDaysRemaining = daysRemaining,
            pendingTargetDays = pendingDays,
            pendingEffectiveDate = pendingEffectiveDate
        )
    }

    /** Consecutive reading days across all local plans, ending today when possible. */
    fun getStreak(context: Context): Int {
        val prefs = ensurePlan(context)
        val readDates = prefs.getStringSet(KEY_HISTORY_READ_DATES, emptySet()) ?: emptySet()
        if (readDates.isEmpty()) return 0

        val timeZone = planTimeZone(context)
        val formatter = dateFormatter(timeZone)
        val calendar = Calendar.getInstance(timeZone)
        var streak = 0
        for (offset in 0..3650) {
            val day = formatter.format(calendar.time)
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

    /**
     * Queues a revised target for tomorrow's local date. Today's fixed plan and
     * reading portion remain intact; when the date boundary arrives, the new
     * deadline starts from the ayat still unread at that time.
     */
    fun setTargetDays(context: Context, days: Int) {
        val safeDays = days.coerceAtLeast(1)
        val prefs = ensurePlan(context)
        val activeDays = prefs.getInt(KEY_TARGET_DAYS, DEFAULT_TARGET_DAYS).coerceAtLeast(1)
        val pendingDays = prefs.getInt(KEY_PENDING_TARGET_DAYS, 0).takeIf { it > 0 }

        // Saving the active duration cancels an earlier queued change instead
        // of silently restarting an identical plan tomorrow.
        if (safeDays == activeDays) {
            if (pendingDays != null) {
                prefs.edit()
                    .remove(KEY_PENDING_TARGET_DAYS)
                    .remove(KEY_PENDING_EFFECTIVE_DATE)
                    .apply()
            }
            return
        }
        if (safeDays == pendingDays) return

        val timeZone = planTimeZone(context)
        val effectiveDate = nextTargetEffectiveDate(todayKey(context), timeZone)
        prefs.edit()
            .putInt(KEY_PENDING_TARGET_DAYS, safeDays)
            .putString(KEY_PENDING_EFFECTIVE_DATE, effectiveDate)
            .apply()
    }
}
