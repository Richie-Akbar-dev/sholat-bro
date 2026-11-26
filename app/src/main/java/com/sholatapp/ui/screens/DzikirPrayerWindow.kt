package com.sholatapp.ui.screens

import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** A storage window for dzikir that is performed after a fardhu prayer. */
internal data class DzikirPrayerWindow(
    val key: String,
    val prayerName: String,
    val prayerTime: String
)

/**
 * Date key for ordinary daily Dzikir. The schedule timezone wins whenever it
 * is known, so a user travelling with a differently configured device clock
 * still rolls their counters at the prayer location's local midnight.
 */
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

/**
 * Resolves the active "setelah sholat" window from the same prayer timetable
 * shown in the app. When the next prayer time begins, the key changes, so the
 * counter starts from zero without deleting a user's previous records.
 */
internal fun resolveDzikirPrayerWindow(
    schedule: PrayerSchedule?,
    nowMillis: Long = System.currentTimeMillis()
): DzikirPrayerWindow {
    if (schedule == null) return fallbackPrayerWindow(nowMillis)

    val currentSeconds = schedule.currentSeconds(nowMillis)
    val currentCalendar = schedule.currentCalendar(nowMillis)
    val previousPrayer = schedule.prayerList.lastOrNull { it.totalSeconds <= currentSeconds }

    val activePrayer: PrayerInfo
    val windowCalendar: Calendar
    if (previousPrayer == null) {
        // Before today's Subuh still belongs to last night's Isya window.
        activePrayer = schedule.isha
        windowCalendar = (currentCalendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
    } else {
        activePrayer = previousPrayer
        windowCalendar = currentCalendar
    }

    val dateKey = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
        timeZone = schedule.timeZone
    }.format(windowCalendar.time)
    return DzikirPrayerWindow(
        key = "${dateKey}_${activePrayer.nameKey}",
        prayerName = activePrayer.name,
        prayerTime = activePrayer.timeString
    )
}

/** Conservative fallback for legacy screens before a live schedule is available. */
private fun fallbackPrayerWindow(nowMillis: Long): DzikirPrayerWindow {
    val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val seconds = calendar.get(Calendar.HOUR_OF_DAY) * 3600 +
        calendar.get(Calendar.MINUTE) * 60 + calendar.get(Calendar.SECOND)
    val fallbackPrayers = listOf(
        Triple("subuh", "Subuh", 4 * 3600 + 30 * 60),
        Triple("dzuhur", "Dzuhur", 12 * 3600),
        Triple("ashar", "Ashar", 15 * 3600 + 30 * 60),
        Triple("maghrib", "Maghrib", 18 * 3600),
        Triple("isya", "Isya", 19 * 3600)
    )
    var selected = fallbackPrayers.last()
    if (seconds < fallbackPrayers.first().third) {
        calendar.add(Calendar.DAY_OF_YEAR, -1)
    } else {
        selected = fallbackPrayers.last { it.third <= seconds }
    }
    val dateKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(calendar.timeInMillis))
    val hour = selected.third / 3600
    val minute = (selected.third % 3600) / 60
    return DzikirPrayerWindow(
        key = "${dateKey}_${selected.first}",
        prayerName = selected.second,
        prayerTime = String.format(Locale.US, "%02d:%02d", hour, minute)
    )
}
