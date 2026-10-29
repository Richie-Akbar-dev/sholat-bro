package com.sholatapp.ui.screens

import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DzikirPrayerWindowTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun `after sholat counter gets a new key at each prayer time`() {
        val schedule = sampleSchedule()

        assertEquals(
            "20261008_subuh",
            resolveDzikirPrayerWindow(schedule, instant(2026, Calendar.OCTOBER, 8, 8, 0)).key
        )
        assertEquals(
            "20261008_dhuhr",
            resolveDzikirPrayerWindow(schedule, instant(2026, Calendar.OCTOBER, 8, 12, 1)).key
        )
        assertEquals(
            "20261008_asr",
            resolveDzikirPrayerWindow(schedule, instant(2026, Calendar.OCTOBER, 8, 15, 31)).key
        )
    }

    @Test
    fun `ordinary dzikir date follows the prayer schedule timezone`() {
        assertEquals(
            "20261009",
            dzikirDateKey(
                sampleSchedule(),
                instant(2026, Calendar.OCTOBER, 9, 3, 15)
            )
        )
    }

    @Test
    fun `before subuh still belongs to the previous isya window`() {
        assertEquals(
            "20261008_isha",
            resolveDzikirPrayerWindow(
                sampleSchedule(),
                instant(2026, Calendar.OCTOBER, 9, 3, 15)
            ).key
        )
    }

    private fun sampleSchedule() = PrayerSchedule(
        date = "8/10/2026",
        locationName = "Test",
        latitude = 0.0,
        longitude = 0.0,
        timeZoneId = "UTC",
        fajr = prayer("Subuh", PrayerInfo.FAJR, 4, 30),
        sunrise = prayer("Syuruq", PrayerInfo.SUNRISE, 6, 0),
        dhuhr = prayer("Dzuhur", PrayerInfo.DHUHR, 12, 0),
        asr = prayer("Ashar", PrayerInfo.ASR, 15, 30),
        maghrib = prayer("Maghrib", PrayerInfo.MAGHRIB, 18, 0),
        isha = prayer("Isya", PrayerInfo.ISHA, 19, 0)
    )

    private fun prayer(name: String, key: String, hour: Int, minute: Int) =
        PrayerInfo(name = name, nameKey = key, hour = hour, minute = minute)

    private fun instant(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, minute, 0)
        }.timeInMillis
}
