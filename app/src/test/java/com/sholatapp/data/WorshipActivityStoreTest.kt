package com.sholatapp.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class WorshipActivityStoreTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val jakarta = TimeZone.getTimeZone("Asia/Jakarta")

    @Test
    fun `local date changes exactly at midnight in prayer timezone`() {
        // 16:59:59 UTC is 23:59:59 WIB, while the next second is local midnight.
        val beforeMidnight = instant(2026, Calendar.OCTOBER, 6, 16, 59, 59)
        val midnight = beforeMidnight + 1_000L

        assertEquals("20261006", WorshipActivityStore.localDateKey(jakarta, beforeMidnight))
        assertEquals("20261007", WorshipActivityStore.localDateKey(jakarta, midnight))
    }

    @Test
    fun `next midnight delay remains timezone aware`() {
        val beforeMidnight = instant(2026, Calendar.OCTOBER, 6, 16, 59, 59)

        assertEquals(
            1_000L,
            WorshipActivityStore.millisUntilNextLocalMidnight(jakarta, beforeMidnight)
        )
    }

    @Test
    fun `utc boundary is not confused with WIB boundary`() {
        val instant = instant(2026, Calendar.OCTOBER, 6, 17, 0, 0)

        assertEquals("20261006", WorshipActivityStore.localDateKey(utc, instant))
        assertEquals("20261007", WorshipActivityStore.localDateKey(jakarta, instant))
    }

    private fun instant(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int
    ): Long = Calendar.getInstance(utc).apply {
        clear()
        set(year, month, day, hour, minute, second)
    }.timeInMillis
}
