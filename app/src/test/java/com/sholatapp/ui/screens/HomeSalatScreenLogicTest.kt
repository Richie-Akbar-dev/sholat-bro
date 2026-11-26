package com.sholatapp.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class HomeSalatScreenLogicTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val jakarta = TimeZone.getTimeZone("Asia/Jakarta")

    @Test
    fun `home date and greeting use the prayer location calendar`() {
        val jakartaMorning = Calendar.getInstance(jakarta).apply {
            clear()
            set(2026, Calendar.OCTOBER, 6, 5, 20, 0)
        }

        assertEquals("Selasa, 6 Oktober", formatHomeDate(jakartaMorning))
        assertEquals("Selamat pagi", greetingFor("05:20", jakartaMorning))
        assertEquals("Selamat pagi", greetingFor("tidak-valid", jakartaMorning))
        assertEquals("Selamat sore", greetingFor("15:03", jakartaMorning))
    }

    @Test
    fun `salat week starts from the saved location date rather than device timezone`() {
        // This instant is still 5 October in UTC, but it is already 6 October
        // in Jakarta. The date strip must follow the saved prayer location.
        val instant = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.OCTOBER, 5, 17, 30, 0)
        }.timeInMillis

        val week = buildSalatWeek(jakarta, instant)

        assertEquals(7, week.size)
        assertEquals(0, week.first().offset)
        assertEquals("Sel", week.first().dayLabel)
        assertEquals("6", week.first().dateLabel)
        assertEquals("6 Oktober", week.first().fullLabel)
        assertEquals(1, week[1].offset)
        assertEquals("7 Oktober", week[1].fullLabel)

        val firstLocalDay = Calendar.getInstance(jakarta).apply {
            timeInMillis = week.first().startOfDayMillis
        }
        assertEquals(0, firstLocalDay.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, firstLocalDay.get(Calendar.MINUTE))
    }

    @Test
    fun `countdown is zero padded and never shows a negative duration`() {
        assertEquals("00:00:00", formatCountdown(-1))
        assertEquals("00:01:05", formatCountdown(65))
        assertEquals("27:03:09", formatCountdown(27 * 60 * 60 + 3 * 60 + 9))
        assertTrue(formatCountdown(Int.MAX_VALUE).contains(":"))
    }
}
