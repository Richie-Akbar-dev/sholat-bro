package com.sholatapp.model

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Represents a single prayer time entry.
 */
data class PrayerInfo(
    val name: String,
    val nameKey: String,
    val hour: Int,
    val minute: Int,
    val second: Double = 0.0
) {
    val timeString: String
        get() = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

    /**
     * Total seconds since midnight for comparison purposes.
     */
    val totalSeconds: Int
        get() = hour * 3600 + minute * 60 + second.toInt()

    companion object {
        const val IMSAK = "imsak"
        const val FAJR = "fajr"
        const val SUNRISE = "sunrise"
        const val DHUHR = "dhuhr"
        const val ASR = "asr"
        const val MAGHRIB = "maghrib"
        const val ISHA = "isha"
    }
}

/**
 * Full daily prayer schedule containing all 6 times.
 *
 * [timeZoneId] belongs to the prayer location rather than the device. This
 * keeps countdowns and alarm instants correct when a device's timezone setting
 * differs from the user's actual region.
 */
data class PrayerSchedule(
    val date: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val fajr: PrayerInfo,
    val sunrise: PrayerInfo,
    val dhuhr: PrayerInfo,
    val asr: PrayerInfo,
    val maghrib: PrayerInfo,
    val isha: PrayerInfo,
    val timeZoneId: String = TimeZone.getDefault().id
) {
    val timeZone: TimeZone
        get() = TimeZone.getTimeZone(timeZoneId)

    /**
     * Imsak is a fasting reminder, not an additional prayer time. It is kept
     * separate from [prayerList] so it never creates a salat alarm or checklist
     * entry. The agreed convention is exactly ten minutes before Subuh.
     */
    val imsak: PrayerInfo
        get() {
            val totalSeconds = Math.floorMod(
                fajr.totalSeconds - IMSAK_OFFSET_SECONDS,
                SECONDS_PER_DAY
            )
            return PrayerInfo(
                name = "Imsak",
                nameKey = PrayerInfo.IMSAK,
                hour = totalSeconds / 3600,
                minute = (totalSeconds % 3600) / 60,
                second = (totalSeconds % 60).toDouble()
            )
        }

    /**
     * Returns all prayer times (excluding sunrise) as a list.
     */
    val prayerList: List<PrayerInfo>
        get() = listOf(fajr, dhuhr, asr, maghrib, isha)

    /**
     * Returns all 6 times including sunrise.
     */
    val allTimes: List<PrayerInfo>
        get() = listOf(fajr, sunrise, dhuhr, asr, maghrib, isha)

    /**
     * Current calendar in the schedule's geographic timezone.
     */
    fun currentCalendar(nowMillis: Long = System.currentTimeMillis()): Calendar {
        return Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    }

    /**
     * Seconds since midnight in the schedule's geographic timezone.
     */
    fun currentSeconds(nowMillis: Long = System.currentTimeMillis()): Int {
        val calendar = currentCalendar(nowMillis)
        return calendar.get(Calendar.HOUR_OF_DAY) * 3600 +
            calendar.get(Calendar.MINUTE) * 60 +
            calendar.get(Calendar.SECOND)
    }

    /**
     * Date key in the schedule's geographic timezone, for daily checklists.
     */
    fun currentDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val calendar = currentCalendar(nowMillis)
        return String.format(
            Locale.US,
            "%04d%02d%02d",
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    /**
     * Find the next upcoming prayer based on supplied local clock values.
     */
    fun getNextPrayer(currentHour: Int, currentMinute: Int): PrayerInfo? {
        val currentSeconds = currentHour * 3600 + currentMinute * 60
        return nextPrayerAfter(currentSeconds)
    }

    /**
     * Find the next upcoming prayer using the schedule's geographic timezone.
     */
    fun getNextPrayer(nowMillis: Long = System.currentTimeMillis()): PrayerInfo? {
        return nextPrayerAfter(currentSeconds(nowMillis))
    }

    /**
     * Get seconds remaining until the next prayer using supplied local clock values.
     */
    fun getSecondsToNextPrayer(
        currentHour: Int,
        currentMinute: Int,
        currentSecond: Int = 0
    ): Int {
        return secondsToNextPrayer(currentHour * 3600 + currentMinute * 60 + currentSecond)
    }

    /**
     * Get seconds remaining until the next prayer in the schedule's timezone.
     */
    fun getSecondsToNextPrayer(nowMillis: Long = System.currentTimeMillis()): Int {
        return secondsToNextPrayer(currentSeconds(nowMillis))
    }

    private fun nextPrayerAfter(currentSeconds: Int): PrayerInfo? {
        return prayerList.firstOrNull { it.totalSeconds > currentSeconds }
            ?: prayerList.firstOrNull() // Wrap to tomorrow's Fajr
    }

    private fun secondsToNextPrayer(currentSeconds: Int): Int {
        val next = nextPrayerAfter(currentSeconds) ?: return 0
        val diff = next.totalSeconds - currentSeconds
        return if (diff > 0) diff else diff + SECONDS_PER_DAY
    }

    companion object {
        const val IMSAK_OFFSET_MINUTES = 10
        private const val IMSAK_OFFSET_SECONDS = IMSAK_OFFSET_MINUTES * 60
        private const val SECONDS_PER_DAY = 86_400
    }
}
