package com.sholatapp.ui.screens

import android.content.Context
import com.sholatapp.data.DzikirData
import com.sholatapp.model.DzikirCategory
import com.sholatapp.model.PrayerSchedule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Exact result shown after resetting only the currently active Dzikir progress. */
internal data class DzikirResetResult(
    val dailyEntriesRemoved: Int,
    val afterPrayerEntriesRemoved: Int,
    val activePrayerName: String
)

/**
 * Keeps reset behaviour narrowly scoped. Historical Dzikir keys are never
 * enumerated or cleared: only today's ordinary counters and the one active
 * Setelah Sholat window are removed.
 */
internal object DzikirProgressStore {
    private const val PREFS_NAME = "dzikir_prefs"

    fun resetActive(
        context: Context,
        schedule: PrayerSchedule?,
        nowMillis: Long = System.currentTimeMillis()
    ): DzikirResetResult {
        val todayKey = dzikirDateKey(schedule, nowMillis)
        val activeWindow = resolveDzikirPrayerWindow(schedule, nowMillis)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        var dailyEntriesRemoved = 0
        var afterPrayerEntriesRemoved = 0

        DzikirData.getAllDzikir().forEach { item ->
            val key = if (item.category == DzikirCategory.SETELAH_SHOLAT) {
                "after_prayer_${activeWindow.key}_${item.id}"
            } else {
                "${todayKey}_${item.id}"
            }
            if (prefs.contains(key)) {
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
            activePrayerName = activeWindow.prayerName
        )
    }
}

/** Uses the schedule timezone whenever it is available, just like DzikirScreen. */
internal fun dzikirDateKey(
    schedule: PrayerSchedule?,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val calendar = schedule?.currentCalendar(nowMillis) ?: Calendar.getInstance().apply {
        timeInMillis = nowMillis
    }
    return SimpleDateFormat("yyyyMMdd", Locale.US).apply {
        if (schedule != null) timeZone = schedule.timeZone
    }.format(Date(calendar.timeInMillis))
}
