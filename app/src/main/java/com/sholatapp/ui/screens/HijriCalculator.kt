package com.sholatapp.ui.screens

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Deterministic, local tabular Hijri conversion retained independently of the
 * retired Kalender route. Official Indonesian observance can differ by a day
 * because it follows local rukyatul hilal.
 */
object HijriCalculator {
    data class HijriDate(val day: Int, val month: Int, val year: Int)

    private val hijriMonthNames = arrayOf(
        "Muharram", "Safar", "Rabi'ul Awal", "Rabi'ul Akhir",
        "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
        "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
    )

    fun gregorianToHijri(year: Int, month: Int, day: Int): HijriDate {
        return jdToHijri(gregorianToJd(year, month, day))
    }

    fun getMonthName(month: Int): String = hijriMonthNames[month - 1]

    fun daysInMonth(year: Int, month: Int): Int {
        return if (month % 2 == 1 || (month == 12 && isHijriLeapYear(year))) 30 else 29
    }

    private fun isHijriLeapYear(year: Int): Boolean = ((11 * year + 14) % 30) < 11

    private fun gregorianToJd(year: Int, month: Int, day: Int): Double {
        var adjustedYear = year
        var adjustedMonth = month
        if (adjustedMonth <= 2) {
            adjustedYear--
            adjustedMonth += 12
        }
        val century = floor(adjustedYear / 100.0)
        val correction = 2 - century + floor(century / 4.0)
        return floor(365.25 * (adjustedYear + 4716)) +
            floor(30.6001 * (adjustedMonth + 1)) + day + correction - 1524.5
    }

    private fun jdToHijri(julianDay: Double): HijriDate {
        val normalizedJulianDay = floor(julianDay) + 0.5
        val year = floor(
            (30.0 * (normalizedJulianDay - ISLAMIC_EPOCH) + 10646.0) / 10631.0
        ).toInt()
        val firstDayOfYear = hijriToJd(year, 1, 1)
        val month = minOf(
            12,
            ceil((normalizedJulianDay - 29.0 - firstDayOfYear) / 29.5).toInt() + 1
        )
        val day = (normalizedJulianDay - hijriToJd(year, month, 1) + 1.0).toInt()
        return HijriDate(
            day = day.coerceIn(1, daysInMonth(year, month)),
            month = month,
            year = year
        )
    }

    private fun hijriToJd(year: Int, month: Int, day: Int): Double {
        return day + ceil(29.5 * (month - 1)) + (year - 1) * 354 +
            floor((3 + 11 * year) / 30.0) + ISLAMIC_EPOCH - 1.0
    }

    private const val ISLAMIC_EPOCH = 1948439.5
}
