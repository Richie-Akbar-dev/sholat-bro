package com.sholatapp.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class TilawahDataTest {

    @Test
    fun `deadline stays at the original inclusive target date`() {
        assertEquals("20261030", TilawahData.deadlineFor("20261001", 30))
        assertEquals("20261001", TilawahData.deadlineFor("20261001", 1))
    }

    @Test
    fun `a saved target becomes effective on the next local date`() {
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")

        assertEquals("20261010", TilawahData.nextTargetEffectiveDate("20261009", jakarta))
        assertEquals("20261101", TilawahData.nextTargetEffectiveDate("20261031", jakarta))
    }

    @Test
    fun `missed ayat are redistributed across remaining calendar days`() {
        // Start of a 365-day plan: the quota is rounded up.
        assertEquals(18, TilawahData.calculateDailyQuota(6236, 365))

        // The deadline itself has not moved. With fewer days left, the daily
        // amount is recalculated from all unread ayat instead of being fixed.
        assertEquals(21, TilawahData.calculateDailyQuota(6218, 300))
        assertEquals(6236, TilawahData.calculateDailyQuota(6236, 0))
    }

    @Test
    fun `portion can cross a surah boundary without dropping an ayah`() {
        val portion = TilawahData.getTodayPortion(startVerse = 6, versesPerDay = 4)

        assertEquals(2, portion.size)
        assertEquals(1, portion[0].surahNumber)
        assertEquals(6, portion[0].ayahStart)
        assertEquals(7, portion[0].ayahEnd)
        assertEquals(2, portion[1].surahNumber)
        assertEquals(1, portion[1].ayahStart)
        assertEquals(2, portion[1].ayahEnd)
    }

    @Test
    fun `scheduled tilawah wakes exactly at prayer timezone midnight`() {
        val utc = TimeZone.getTimeZone("UTC")
        val jakarta = TimeZone.getTimeZone("Asia/Jakarta")
        val beforeMidnightWib = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.OCTOBER, 6, 16, 59, 59)
        }.timeInMillis

        assertEquals(1_000L, TilawahData.millisUntilNextMidnight(jakarta, beforeMidnightWib))
    }

    @Test
    fun `completed plan has one safe legacy count and never double counts recorded history`() {
        assertEquals(
            1,
            TilawahData.completedKhatamCount(
                recordedCount = 0,
                startVerse = TilawahData.TOTAL_QURAN_VERSES + 1
            )
        )
        assertEquals(
            3,
            TilawahData.completedKhatamCount(
                recordedCount = 3,
                startVerse = TilawahData.TOTAL_QURAN_VERSES + 1
            )
        )
        assertEquals(0, TilawahData.completedKhatamCount(recordedCount = 0, startVerse = 1))
    }
}
