package com.sholatapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.floor

// ==================== HIJRI CALENDAR COLORS ====================
private object KalenderColors {
    val Background = Color(0xFF0A1A0A)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFFFD54F)
    val GoldDim = Color(0xFFB8941F)
    val Green = Color(0xFF1B4D3E)
    val White = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFFA5D6A7)
    val TextDim = Color(0xFF6B9B6B)
    val Surface = Color(0xFF112211)
    val CardBg = Color(0xB3112211)
    val CardBorder = Color(0x33D4AF37)
    val JumatGold = Color(0x4DD4AF37)
    val EventRed = Color(0xFFEF5350)
    val EventGreen = Color(0xFF66BB6A)
}

// ==================== HIJRIAH CALCULATOR (offline) ====================
object HijriCalculator {
    data class HijriDate(val day: Int, val month: Int, val year: Int)

    private val hijriMonthNames = arrayOf(
        "Muharram", "Safar", "Rabi'ul Awal", "Rabi'ul Akhir",
        "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
        "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
    )

    /**
     * Convert a Gregorian date to the tabular Hijri calendar.
     *
     * This is a deterministic offline approximation; official Indonesian
     * observance can differ by a day because it follows local rukyatul hilal.
     */
    fun gregorianToHijri(year: Int, month: Int, day: Int): HijriDate {
        return jdToHijri(gregorianToJd(year, month, day))
    }

    /** Get Hijri month name */
    fun getMonthName(month: Int): String = hijriMonthNames[month - 1]

    /** Get days in a tabular Hijri month. */
    fun daysInMonth(year: Int, month: Int): Int {
        return if (month % 2 == 1 || (month == 12 && isHijriLeapYear(year))) 30 else 29
    }

    private fun isHijriLeapYear(year: Int): Boolean = ((11 * year + 14) % 30) < 11

    private fun gregorianToJd(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) { y--; m += 12 }
        val A = floor(y / 100.0)
        val B = 2 - A + floor(A / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + B - 1524.5
    }

    private fun jdToHijri(jd: Double): HijriDate {
        // Tabular Islamic calendar conversion. Align to the Julian day that
        // starts at noon before applying the Islamic epoch.
        val normalizedJd = floor(jd) + 0.5
        val year = floor((30.0 * (normalizedJd - ISLAMIC_EPOCH) + 10646.0) / 10631.0).toInt()
        val firstDayOfYear = hijriToJd(year, 1, 1)
        val month = minOf(
            12,
            ceil((normalizedJd - 29.0 - firstDayOfYear) / 29.5).toInt() + 1
        )
        val day = (normalizedJd - hijriToJd(year, month, 1) + 1.0).toInt()
        return HijriDate(day.coerceIn(1, daysInMonth(year, month)), month, year)
    }

    private fun hijriToJd(year: Int, month: Int, day: Int): Double {
        return day + ceil(29.5 * (month - 1)) + (year - 1) * 354 +
            floor((3 + 11 * year) / 30.0) + ISLAMIC_EPOCH - 1.0
    }

    private const val ISLAMIC_EPOCH = 1948439.5
}

// ==================== ISLAMIC EVENTS ====================
data class IslamicEvent(
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int,
    val name: String,
    val color: Color
)

private fun getIslamicEvents(hijriYear: Int): List<IslamicEvent> = listOf(
    IslamicEvent(hijriYear, 1, 1, "Tahun Baru Islam 1 $hijriYear H", KalenderColors.EventGreen),
    IslamicEvent(hijriYear, 1, 10, "Hari Asyura (10 Muharram)", KalenderColors.GoldDim),
    IslamicEvent(hijriYear, 3, 12, "Maulid Nabi Muhammad SAW", KalenderColors.EventGreen),
    IslamicEvent(hijriYear, 7, 27, "Isra' Mi'raj Nabi Muhammad SAW", KalenderColors.Gold),
    IslamicEvent(hijriYear, 8, 15, "Malam Nisfu Sya'ban", KalenderColors.GoldDim),
    IslamicEvent(hijriYear, 9, 1, "1 Ramadhan $hijriYear H", KalenderColors.EventRed),
    IslamicEvent(hijriYear, 9, 17, "Nuzulul Quran (17 Ramadhan)", KalenderColors.Gold),
    IslamicEvent(hijriYear, 10, 1, "1 Syawal $hijriYear H - Hari Raya Idul Fitri", KalenderColors.EventRed),
    IslamicEvent(hijriYear, 12, 9, "Hari Arafah (9 Dzulhijjah)", KalenderColors.Gold),
    IslamicEvent(hijriYear, 12, 10, "10 Dzulhijjah - Hari Raya Idul Adha", KalenderColors.EventRed),
)

// ==================== MAIN SCREEN ====================
@Composable
fun KalenderScreen(
    onBack: () -> Unit = {}
) {
    val cal = Calendar.getInstance()
    var viewYear by remember { mutableIntStateOf(cal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(cal.get(Calendar.MONTH)) }

    // Get Hijri info for 1st of viewing month to determine Hijri month/year
    val firstDayHijri = remember(viewYear, viewMonth) {
        HijriCalculator.gregorianToHijri(viewYear, viewMonth + 1, 1)
    }

    // Get events for the Hijri year
    val events = remember(firstDayHijri) {
        getIslamicEvents(firstDayHijri.year) + getIslamicEvents(firstDayHijri.year + 1)
    }

    val monthNames = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    val dayNames = listOf("S", "S", "R", "K", "J", "S", "M")

    val calMonth = Calendar.getInstance().apply { set(viewYear, viewMonth, 1) }
    val maxDay = calMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = (calMonth.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val todayDay = if (viewYear == cal.get(Calendar.YEAR) && viewMonth == cal.get(Calendar.MONTH))
        cal.get(Calendar.DAY_OF_MONTH) else -1

    // Events this month
    val monthEvents = remember(events, viewYear, viewMonth) {
        events.filter { event ->
            // Check each day of this Gregorian month to see if it matches the Hijri event
            for (d in 1..maxDay) {
                val hijriDate = HijriCalculator.gregorianToHijri(viewYear, viewMonth + 1, d)
                if (
                    hijriDate.year == event.hijriYear &&
                    hijriDate.day == event.hijriDay &&
                    hijriDate.month == event.hijriMonth
                ) {
                    return@filter true
                }
            }
            false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KalenderColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, null, tint = KalenderColors.Gold)
            }
            Column {
                Text(
                    "Kalender Islam",
                    style = MaterialTheme.typography.headlineMedium,
                    color = KalenderColors.Gold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${HijriCalculator.getMonthName(firstDayHijri.month)} ${firstDayHijri.year} H",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KalenderColors.TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Month navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (viewMonth == 0) { viewMonth = 11; viewYear-- } else viewMonth--
            }) {
                Icon(Icons.Default.ChevronLeft, null, tint = KalenderColors.Gold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    monthNames[viewMonth],
                    style = MaterialTheme.typography.titleLarge,
                    color = KalenderColors.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "$viewYear",
                    style = MaterialTheme.typography.bodySmall,
                    color = KalenderColors.TextMuted
                )
            }
            IconButton(onClick = {
                if (viewMonth == 11) { viewMonth = 0; viewYear++ } else viewMonth++
            }) {
                Icon(Icons.Default.ChevronRight, null, tint = KalenderColors.Gold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Day headers
        Row(modifier = Modifier.fillMaxWidth()) {
            dayNames.forEach { day ->
                Text(
                    day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (day == "J") KalenderColors.Gold else KalenderColors.TextDim,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Calendar grid
        var rows = 0
        for (startIdx in 0 until (firstDayOfWeek + maxDay) step 7) {
            if (rows > 0) Spacer(modifier = Modifier.height(1.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val dayNum = startIdx + col - firstDayOfWeek + 1
                    Box(
                        modifier = Modifier.weight(1f).height(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (dayNum in 1..maxDay) {
                            val isToday = dayNum == todayDay
                            val isJumat = col == 5
                            val hijriDate = HijriCalculator.gregorianToHijri(viewYear, viewMonth + 1, dayNum)
                            val isEvent = events.any {
                                it.hijriYear == hijriDate.year &&
                                    it.hijriDay == hijriDate.day &&
                                    it.hijriMonth == hijriDate.month
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                // Hijri day (small, gold)
                                Text(
                                    "${hijriDate.day}", style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isToday -> KalenderColors.GoldLight
                                        isEvent -> KalenderColors.EventGreen
                                        else -> KalenderColors.GoldDim
                                    },
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                                // Gregorian day (larger)
                                Text(
                                    "$dayNum", style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        isToday -> KalenderColors.White
                                        isJumat -> KalenderColors.JumatGold
                                        else -> KalenderColors.TextMuted
                                    },
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            rows++
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(KalenderColors.Gold))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Hijri", style = MaterialTheme.typography.labelSmall, color = KalenderColors.TextDim)
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(KalenderColors.White))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Masehi", style = MaterialTheme.typography.labelSmall, color = KalenderColors.TextDim)
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(KalenderColors.JumatGold))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Jumat", style = MaterialTheme.typography.labelSmall, color = KalenderColors.TextDim)
        }

        Spacer(modifier = Modifier.height(20.dp))

        // === EVENTS THIS MONTH ===
        if (monthEvents.isNotEmpty()) {
            Text(
                "Hari Besar Islam",
                style = MaterialTheme.typography.titleMedium,
                color = KalenderColors.White,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            monthEvents.forEach { event ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = KalenderColors.CardBg),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, event.color.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(8.dp).clip(CircleShape).background(event.color)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            event.name, style = MaterialTheme.typography.bodyMedium,
                            color = KalenderColors.White, fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
