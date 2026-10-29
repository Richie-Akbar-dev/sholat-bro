package com.sholatapp.data

import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerCompletionPolicyTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val schedule = PrayerSchedule(
        date = "6/10/2026",
        locationName = "Test",
        latitude = 0.0,
        longitude = 0.0,
        timeZoneId = utc.id,
        fajr = PrayerInfo("Subuh", PrayerInfo.FAJR, 4, 30),
        sunrise = PrayerInfo("Syuruq", PrayerInfo.SUNRISE, 5, 45),
        dhuhr = PrayerInfo("Dzuhur", PrayerInfo.DHUHR, 12, 0),
        asr = PrayerInfo("Ashar", PrayerInfo.ASR, 15, 30),
        maghrib = PrayerInfo("Maghrib", PrayerInfo.MAGHRIB, 18, 0),
        isha = PrayerInfo("Isya", PrayerInfo.ISHA, 19, 15)
    )

    @Test
    fun `future prayer cannot be marked before its start time`() {
        val now = at(2026, Calendar.OCTOBER, 6, 4, 29)
        assertFalse(
            PrayerCompletionPolicy.canMark(schedule, "20261006", PrayerInfo.FAJR, now)
        )
    }

    @Test
    fun `current and earlier prayers can be marked on the same local day`() {
        val now = at(2026, Calendar.OCTOBER, 6, 16, 0)
        assertTrue(
            PrayerCompletionPolicy.canMark(schedule, "20261006", PrayerInfo.FAJR, now)
        )
        assertTrue(
            PrayerCompletionPolicy.canMark(schedule, "20261006", PrayerInfo.ASR, now)
        )
        assertFalse(
            PrayerCompletionPolicy.canMark(schedule, "20261006", PrayerInfo.MAGHRIB, now)
        )
    }

    @Test
    fun `completion cannot be written into another date`() {
        val now = at(2026, Calendar.OCTOBER, 6, 20, 0)
        assertFalse(
            PrayerCompletionPolicy.canMark(schedule, "20261007", PrayerInfo.FAJR, now)
        )
        assertTrue(
            PrayerCompletionPolicy.canUnmark(schedule, "20261006", PrayerInfo.FAJR, now)
        )
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis
}
