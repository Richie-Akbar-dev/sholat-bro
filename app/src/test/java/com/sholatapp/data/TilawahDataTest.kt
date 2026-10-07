package com.sholatapp.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TilawahDataTest {

    @Test
    fun `deadline stays at the original inclusive target date`() {
        assertEquals("20261030", TilawahData.deadlineFor("20261001", 30))
        assertEquals("20261001", TilawahData.deadlineFor("20261001", 1))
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
}
