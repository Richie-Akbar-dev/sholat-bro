package com.sholatapp.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class HijriCalculatorTest {

    @Test
    fun `converts known Gregorian dates using the tabular Hijri calendar`() {
        assertEquals(
            HijriCalculator.HijriDate(day = 1, month = 10, year = 1445),
            HijriCalculator.gregorianToHijri(2024, 4, 10)
        )
        assertEquals(
            HijriCalculator.HijriDate(day = 10, month = 12, year = 1445),
            HijriCalculator.gregorianToHijri(2024, 6, 17)
        )
        assertEquals(
            HijriCalculator.HijriDate(day = 1, month = 9, year = 1446),
            HijriCalculator.gregorianToHijri(2025, 3, 1)
        )
    }
}
