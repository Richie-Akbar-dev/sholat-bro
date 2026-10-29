package com.sholatapp.data

import com.sholatapp.model.PrayerSchedule

/**
 * Keeps completion state truthful across the app and Widget. A fardhu prayer
 * may be marked only on its local prayer date after its scheduled start time.
 * Earlier prayers remain markable later that same day to support late logging.
 */
object PrayerCompletionPolicy {

    fun canMark(
        schedule: PrayerSchedule?,
        dateKey: String,
        prayerKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val activeSchedule = schedule ?: return false
        if (dateKey != activeSchedule.currentDateKey(nowMillis)) return false
        val prayer = activeSchedule.prayerList.firstOrNull { it.nameKey == prayerKey } ?: return false
        return prayer.totalSeconds <= activeSchedule.currentSeconds(nowMillis)
    }

    fun canUnmark(
        schedule: PrayerSchedule?,
        dateKey: String,
        prayerKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val activeSchedule = schedule ?: return false
        return dateKey == activeSchedule.currentDateKey(nowMillis) &&
            activeSchedule.prayerList.any { it.nameKey == prayerKey }
    }
}
