package com.sholatapp.calculation

import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerCalculatorTest {

    private val wib = TimeZone.getTimeZone("Asia/Jakarta")

    @Test
    fun `kemenag schedule is chronologically valid for Surabaya`() {
        val schedule = PrayerCalculator.calculatePrayerTimes(
            calendar = localCalendar(2026, Calendar.OCTOBER, 6, wib),
            latitude = -7.2575,
            longitude = 112.7521,
            locationName = "Surabaya",
            timeZone = wib
        )

        val times = schedule.allTimes.map(PrayerInfo::totalSeconds)
        assertTrue("Subuh harus sebelum Syuruq", times[0] < times[1])
        assertTrue("Syuruq harus sebelum Dzuhur", times[1] < times[2])
        assertTrue("Dzuhur harus sebelum Ashar", times[2] < times[3])
        assertTrue("Ashar harus sebelum Maghrib", times[3] < times[4])
        assertTrue("Maghrib harus sebelum Isya", times[4] < times[5])
    }

    @Test
    fun `surabaya values stay in a kemenag-like expected range`() {
        val schedule = PrayerCalculator.calculatePrayerTimes(
            calendar = localCalendar(2026, Calendar.OCTOBER, 6, wib),
            latitude = -7.2575,
            longitude = 112.7521,
            locationName = "Surabaya",
            timeZone = wib
        )

        // Fixed astronomical regression values for 6 Oct 2026, KEMENAG angles
        // plus two-minute ihtiyat. A one-minute tolerance allows harmless
        // floating-point differences while catching sign/shadow regressions.
        assertTimeNear(schedule.fajr, 3, 55)
        assertTimeNear(schedule.sunrise, 5, 9)
        assertTimeNear(schedule.dhuhr, 11, 19)
        assertTimeNear(schedule.asr, 14, 24)
        assertTimeNear(schedule.maghrib, 17, 25)
        assertTimeNear(schedule.isha, 18, 35)
    }

    @Test
    fun `calculated times align to the same minute used by display and alarms`() {
        val schedule = PrayerCalculator.calculatePrayerTimes(
            calendar = localCalendar(2026, Calendar.OCTOBER, 6, wib),
            latitude = -7.2575,
            longitude = 112.7521,
            locationName = "Surabaya",
            timeZone = wib
        )

        assertTrue(schedule.allTimes.all { it.second == 0.0 })
    }

    @Test
    fun `imsak is exactly ten minutes before Subuh and never becomes a prayer schedule entry`() {
        val schedule = PrayerCalculator.calculatePrayerTimes(
            calendar = localCalendar(2026, Calendar.OCTOBER, 6, wib),
            latitude = -7.2575,
            longitude = 112.7521,
            locationName = "Surabaya",
            timeZone = wib
        )

        assertEquals(
            schedule.fajr.totalSeconds - PrayerSchedule.IMSAK_OFFSET_MINUTES * 60,
            schedule.imsak.totalSeconds
        )
        assertEquals(PrayerInfo.IMSAK, schedule.imsak.nameKey)
        assertTrue(schedule.imsak.nameKey !in schedule.prayerList.map { it.nameKey })
    }

    @Test
    fun `calculator uses location timezone rather than source calendar timezone`() {
        val utc = TimeZone.getTimeZone("UTC")
        // This instant is 00:30 on 6 October in WIB, while it is still 5
        // October in UTC. The timetable must use the location's local date.
        val instant = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.OCTOBER, 5, 17, 30, 0)
        }

        val schedule = PrayerCalculator.calculatePrayerTimes(
            calendar = instant,
            latitude = -7.2575,
            longitude = 112.7521,
            locationName = "Surabaya",
            timeZone = wib
        )

        assertEquals("6/10/2026", schedule.date)
        assertEquals("Asia/Jakarta", schedule.timeZoneId)
    }

    @Test
    fun `monthly schedules retain the chosen timezone`() {
        val wita = TimeZone.getTimeZone("Asia/Makassar")
        val schedules = PrayerCalculator.calculateMonthlySchedule(
            latitude = -5.1477,
            longitude = 119.4327,
            locationName = "Makassar",
            days = 3,
            timeZone = wita
        )

        assertEquals(3, schedules.size)
        assertTrue(schedules.all { it.timeZoneId == "Asia/Makassar" })
        assertTrue(schedules.all { schedule ->
            schedule.allTimes.zipWithNext().all { (first, second) ->
                first.totalSeconds < second.totalSeconds
            }
        })
    }

    private fun localCalendar(year: Int, month: Int, day: Int, timeZone: TimeZone): Calendar {
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month, day, 12, 0, 0)
        }
    }

    private fun assertTimeNear(prayer: PrayerInfo, expectedHour: Int, expectedMinute: Int) {
        val expected = expectedHour * 3600 + expectedMinute * 60
        val difference = kotlin.math.abs(prayer.totalSeconds - expected)
        assertTrue(
            "${prayer.name} diharapkan sekitar %02d:%02d, tetapi ${prayer.timeString}".format(
                expectedHour,
                expectedMinute
            ),
            difference <= 60
        )
    }
}
