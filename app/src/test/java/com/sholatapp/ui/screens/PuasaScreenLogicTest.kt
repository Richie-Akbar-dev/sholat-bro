package com.sholatapp.ui.screens

import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PuasaScreenLogicTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val schedule = PrayerSchedule(
        date = "6/10/2026",
        locationName = "Test",
        latitude = 0.0,
        longitude = 0.0,
        timeZoneId = utc.id,
        fajr = prayer("Subuh", PrayerInfo.FAJR, 4, 30),
        sunrise = prayer("Syuruq", PrayerInfo.SUNRISE, 5, 45),
        dhuhr = prayer("Dzuhur", PrayerInfo.DHUHR, 12, 0),
        asr = prayer("Ashar", PrayerInfo.ASR, 15, 30),
        maghrib = prayer("Maghrib", PrayerInfo.MAGHRIB, 18, 0),
        isha = prayer("Isya", PrayerInfo.ISHA, 19, 15)
    )

    @Test
    fun `hero counts down to imsak separately before the fasting window`() {
        val timing = resolvePuasaTiming(schedule, secondsAt(4, 10))

        assertEquals("MENUJU IMSAK", timing.phaseLabel)
        assertEquals("Imsak", timing.targetName)
        assertEquals("04:20", timing.targetTime)
        assertEquals(10 * 60, timing.remainingSeconds)
        assertEquals("Subuh 04:30", timing.footerRight)
    }

    @Test
    fun `hero counts down to Maghrib during the fasting window`() {
        val timing = resolvePuasaTiming(schedule, secondsAt(11, 10))

        assertEquals("MENUJU BERBUKA", timing.phaseLabel)
        assertEquals("Maghrib", timing.targetName)
        assertEquals("18:00", timing.targetTime)
        assertEquals(6 * 60 * 60 + 50 * 60, timing.remainingSeconds)
        assertEquals(0.5f, timing.progress, 0.0001f)
    }

    @Test
    fun `saved fasting date follows the timetable location timezone`() {
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")
        // 17:30 UTC is already 00:30 on 6 October in Jakarta.
        val instant = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.OCTOBER, 5, 17, 30, 0)
        }.timeInMillis

        assertEquals("20261006", fastingDateKey(jakarta, instant))
    }

    private fun prayer(name: String, key: String, hour: Int, minute: Int): PrayerInfo =
        PrayerInfo(name = name, nameKey = key, hour = hour, minute = minute)

    private fun secondsAt(hour: Int, minute: Int): Int = hour * 60 * 60 + minute * 60
}
