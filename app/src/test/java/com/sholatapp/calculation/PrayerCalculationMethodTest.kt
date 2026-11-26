package com.sholatapp.calculation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerCalculationMethodTest {

    @Test
    fun `unknown preference safely preserves KEMENAG default`() {
        assertEquals(
            PrayerCalculationMethod.KEMENAG_RI,
            PrayerCalculationMethod.fromPreferenceValue(null)
        )
        assertEquals(
            PrayerCalculationMethod.KEMENAG_RI,
            PrayerCalculationMethod.fromPreferenceValue("untrusted-value")
        )
    }

    @Test
    fun `selected method round trips through its stable local value`() {
        PrayerCalculationMethod.entries.forEach { method ->
            assertEquals(method, PrayerCalculationMethod.fromPreferenceValue(method.preferenceValue))
        }
    }

    @Test
    fun `world league uses a distinct local astronomical convention`() {
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")
        val calendar = Calendar.getInstance(jakarta).apply {
            clear()
            set(2026, Calendar.OCTOBER, 6, 12, 0, 0)
        }
        val kemenag = PrayerCalculator.calculatePrayerTimes(
            calendar = calendar,
            latitude = -7.2575,
            longitude = 112.7521,
            timeZone = jakarta,
            method = PrayerCalculationMethod.KEMENAG_RI
        )
        val mwl = PrayerCalculator.calculatePrayerTimes(
            calendar = calendar,
            latitude = -7.2575,
            longitude = 112.7521,
            timeZone = jakarta,
            method = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE
        )

        assertNotEquals(kemenag.fajr.timeString, mwl.fajr.timeString)
        assertTrue(mwl.allTimes.zipWithNext().all { (first, second) ->
            first.totalSeconds < second.totalSeconds
        })
    }
}
