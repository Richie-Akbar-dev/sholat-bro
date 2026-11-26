package com.sholatapp.ui.screens

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.data.FastingProgressStore
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.viewmodel.PrayerViewModel
import com.sholatapp.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private object PuasaMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroMuted = Color(0xFF1B4D3E)
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFC5A028)
    val GoldSoft = Color(0xFFF5E6C4)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF87918B)
    val HeroTextMuted = Color(0xFFC7DBD1)
    val Success = Color(0xFF1B5E20)
    val SuccessSoft = Color(0xFFE8F5E9)
    val SuccessBorder = Color(0xFF94D9AE)
    val NeutralSoft = Color(0xFFF7F4EE)
    val CalendarMuted = Color(0xFFC2C4C0)
}

internal data class PuasaTiming(
    val phaseLabel: String,
    val statusLabel: String,
    val targetName: String,
    val targetTime: String,
    val remainingSeconds: Int,
    val progress: Float,
    val footerLeft: String,
    val footerRight: String
)

private data class PuasaCalendarCell(
    val year: Int,
    val month: Int,
    val day: Int,
    val isCurrentMonth: Boolean
)

private data class SunnahFastingSuggestion(
    val day: Int,
    val dayLabel: String,
    val isMondayOrThursday: Boolean,
    val isAyyamulBidh: Boolean
)

/**
 * Production wrapper for local fasting preferences. The layout itself is kept
 * separate in [PuasaScreenContent] so Android Studio can preview it without a
 * ViewModel, location, alarm, audio, or other production dependency.
 */
@Composable
fun PuasaScreen(
    viewModel: PrayerViewModel,
    onRefreshLocation: () -> Unit,
    onDoaClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val schedule = uiState.prayerSchedule
    val timeZone = schedule?.timeZone ?: TimeZone.getTimeZone(uiState.timeZoneId)
    val nowMillis = System.currentTimeMillis()
    val todayKey = fastingDateKey(timeZone, nowMillis)
    val appContext = remember(viewModel) { viewModel.getApplication<Application>() }
    val persistenceScope = rememberCoroutineScope()
    val fastingWriteMutex = remember { Mutex() }
    var allFastedDates by remember(appContext) { mutableStateOf<Set<String>>(emptySet()) }
    // A locally tapped value overrides an initial background snapshot, so a
    // quick first interaction never loses a historical fasting record.
    var pendingDateOverrides by remember(appContext) {
        mutableStateOf<Map<String, Boolean>>(emptyMap())
    }
    // Each date owns a monotonically increasing intention. Older queued
    // writes are skipped when a user quickly toggles the same day twice.
    var fastingMutationVersions by remember(appContext) {
        mutableStateOf<Map<String, Long>>(emptyMap())
    }

    LaunchedEffect(appContext) {
        val persistedDates = withContext(Dispatchers.IO) {
            FastingProgressStore.loadDates(appContext)
        }
        allFastedDates = persistedDates.toMutableSet().apply {
            pendingDateOverrides.forEach { (dateKey, isFasting) ->
                if (isFasting) add(dateKey) else remove(dateKey)
            }
        }
    }

    PuasaScreenContent(
        uiState = uiState,
        allFastedDates = allFastedDates,
        nowMillis = nowMillis,
        onToggleFastingToday = {
            val willFastToday = todayKey !in allFastedDates
            // The tracker changes immediately; persistence serializes an
            // explicit add/remove intent off the UI thread.
            allFastedDates = FastingProgressStore.updatedDates(
                allFastedDates,
                todayKey,
                willFastToday
            )
            pendingDateOverrides = pendingDateOverrides + (todayKey to willFastToday)
            val mutationVersion = (fastingMutationVersions[todayKey] ?: 0L) + 1L
            fastingMutationVersions = fastingMutationVersions + (todayKey to mutationVersion)
            persistenceScope.launch {
                withContext(Dispatchers.IO) {
                    fastingWriteMutex.withLock {
                        if (fastingMutationVersions[todayKey] == mutationVersion) {
                            FastingProgressStore.setDate(appContext, todayKey, willFastToday)
                        }
                    }
                }
            }
        },
        onRefreshLocation = onRefreshLocation,
        onDoaClick = onDoaClick
    )
}

/**
 * Stateless data boundary for the Puasa visual surface. It preserves all
 * calendar and tracker behaviour locally while remaining safe for src/debug
 * previews.
 */
@Composable
internal fun PuasaScreenContent(
    uiState: UiState,
    allFastedDates: Set<String>,
    nowMillis: Long,
    onToggleFastingToday: () -> Unit,
    onRefreshLocation: () -> Unit,
    onDoaClick: () -> Unit
) {
    val schedule = uiState.prayerSchedule
    val timeZone = schedule?.timeZone ?: TimeZone.getTimeZone(uiState.timeZoneId)
    val nowCalendar = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    val todayKey = fastingDateKey(nowCalendar)
    val isFastingToday = todayKey in allFastedDates
    val currentYear = nowCalendar.get(Calendar.YEAR)
    val currentMonth = nowCalendar.get(Calendar.MONTH)
    var viewYear by remember(timeZone.id, todayKey) { mutableIntStateOf(currentYear) }
    var viewMonth by remember(timeZone.id, todayKey) { mutableIntStateOf(currentMonth) }
    val isViewingCurrentMonth = viewYear == currentYear && viewMonth == currentMonth

    val monthDayCount = daysInGregorianMonth(viewYear, viewMonth, timeZone)
    val fastedDatesInMonth = remember(allFastedDates, viewYear, viewMonth) {
        allFastedDates.mapNotNull { dateKey ->
            val date = parseFastingDateKey(dateKey) ?: return@mapNotNull null
            date.takeIf { it.first == viewYear && it.second == viewMonth }?.third
        }.toSet()
    }
    val fastedThisMonth = fastedDatesInMonth.size
    val fastedThisYear = remember(allFastedDates, viewYear) {
        allFastedDates.count { it.startsWith(String.format(Locale.US, "%04d", viewYear)) }
    }
    val totalFasted = allFastedDates.size
    val monthProgress = if (monthDayCount == 0) 0f else fastedThisMonth.toFloat() / monthDayCount
    val calendarCells = remember(viewYear, viewMonth, timeZone.id) {
        buildPuasaCalendarCells(viewYear, viewMonth, timeZone)
    }
    val sunnahSuggestions = remember(viewYear, viewMonth, timeZone.id) {
        buildSunnahFastingSuggestions(viewYear, viewMonth, timeZone)
    }
    // Only civil weekday recommendations get a dated calendar ring. Ayyamul
    // Bidh is tabular below, so it is never presented as an official date.
    val sunnahDates = remember(sunnahSuggestions) {
        sunnahSuggestions.filter(SunnahFastingSuggestion::isMondayOrThursday)
            .map(SunnahFastingSuggestion::day)
            .toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PuasaMubinColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        PuasaHeader()
        Spacer(modifier = Modifier.height(16.dp))

        if (schedule == null) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PuasaMubinColors.Gold)
                }
            } else {
                PuasaLocationUnavailable(
                    message = uiState.errorMessage,
                    onRetry = onRefreshLocation
                )
            }
        } else {
            val timing = resolvePuasaTiming(
                schedule = schedule,
                currentSeconds = secondsSinceMidnight(nowCalendar)
            )
            val hijri = HijriCalculator.gregorianToHijri(
                year = nowCalendar.get(Calendar.YEAR),
                month = nowCalendar.get(Calendar.MONTH) + 1,
                day = nowCalendar.get(Calendar.DAY_OF_MONTH)
            )

            PuasaHeroCard(
                timing = timing,
                hijriLabel = "${hijri.day} ${HijriCalculator.getMonthName(hijri.month)} ${hijri.year} H · tabular",
                timeZoneLabel = shortTimeZoneLabel(timeZone)
            )
            Spacer(modifier = Modifier.height(16.dp))

            PuasaTodayCard(
                isFastingToday = isFastingToday,
                dateLabel = formatIndonesianDate(nowCalendar, timeZone),
                onToggle = onToggleFastingToday
            )
            Spacer(modifier = Modifier.height(16.dp))

            PuasaCalendarCard(
                viewYear = viewYear,
                viewMonth = viewMonth,
                nowCalendar = nowCalendar,
                cells = calendarCells,
                fastedDates = fastedDatesInMonth,
                sunnahDates = sunnahDates,
                onPreviousMonth = {
                    if (viewMonth == Calendar.JANUARY) {
                        viewMonth = Calendar.DECEMBER
                        viewYear--
                    } else {
                        viewMonth--
                    }
                },
                onNextMonth = {
                    if (viewMonth == Calendar.DECEMBER) {
                        viewMonth = Calendar.JANUARY
                        viewYear++
                    } else {
                        viewMonth++
                    }
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            PuasaSunnahCard(
                suggestions = sunnahSuggestions,
                todayDay = nowCalendar.get(Calendar.DAY_OF_MONTH),
                viewingCurrentMonth = isViewingCurrentMonth,
                periodLabel = if (isViewingCurrentMonth) {
                    "Bulan Ini"
                } else {
                    "${indonesianMonthNames[viewMonth]} $viewYear"
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            PuasaStatisticsCard(
                monthCount = fastedThisMonth,
                totalCount = totalFasted,
                yearCount = fastedThisYear,
                year = viewYear,
                monthLabel = if (isViewingCurrentMonth) "Bulan Ini" else "Bulan dipilih",
                yearLabel = if (viewYear == currentYear) "Tahun Ini" else "Tahun $viewYear",
                progressDescription = if (isViewingCurrentMonth) {
                    "${(monthProgress * 100).toInt()}% hari bulan ini tercatat"
                } else {
                    "${(monthProgress * 100).toInt()}% hari bulan dipilih tercatat"
                },
                progress = monthProgress,
                monthDayCount = monthDayCount
            )
            Spacer(modifier = Modifier.height(16.dp))

            PuasaIntentAndDoaCard(onDoaClick = onDoaClick)
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun PuasaHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            color = PuasaMubinColors.Card,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PuasaMubinColors.CardBorder),
            shadowElevation = 1.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.mubin_ornament_leaf),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(PuasaMubinColors.Hero),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "PUASA",
            style = MaterialTheme.typography.titleLarge,
            color = PuasaMubinColors.Hero,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.15.sp
        )
    }
}

@Composable
private fun PuasaHeroCard(
    timing: PuasaTiming,
    hijriLabel: String,
    timeZoneLabel: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PuasaMubinColors.Hero),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PuasaMubinColors.HeroMuted.copy(alpha = 0.62f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timing.phaseLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.Gold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.85.sp,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Text(
                        text = hijriLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = PuasaMubinColors.HeroTextMuted,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(17.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = timing.statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = PuasaMubinColors.HeroTextMuted,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = timing.targetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = PuasaMubinColors.HeroTextMuted,
                    modifier = Modifier.padding(end = 7.dp)
                )
                Text(
                    text = timing.targetTime,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Light
                )
                Text(
                    text = timeZoneLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.HeroTextMuted,
                    modifier = Modifier.padding(start = 5.dp, bottom = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                CountdownUnit(
                    value = twoDigit(timing.remainingSeconds / 3600),
                    label = "JAM",
                    modifier = Modifier.weight(1f)
                )
                CountdownUnit(
                    value = twoDigit((timing.remainingSeconds % 3600) / 60),
                    label = "MENIT",
                    modifier = Modifier.weight(1f)
                )
                CountdownUnit(
                    value = twoDigit(timing.remainingSeconds % 60),
                    label = "DETIK",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = Color(0xFF081711),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                LinearProgressIndicator(
                    progress = { timing.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(1.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = PuasaMubinColors.Gold,
                    trackColor = Color(0xFF081711)
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = timing.footerLeft,
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.HeroTextMuted,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = timing.footerRight,
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.Gold,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun CountdownUnit(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = PuasaMubinColors.Card,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = PuasaMubinColors.Hero,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "|",
                style = MaterialTheme.typography.bodySmall,
                color = PuasaMubinColors.CardBorder,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(bottom = 3.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PuasaMubinColors.TextSecondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun PuasaTodayCard(
    isFastingToday: Boolean,
    dateLabel: String,
    onToggle: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val statusMarker = if (isFastingToday) {
        Modifier.background(PuasaMubinColors.Success, CircleShape)
    } else {
        Modifier.drawBehind {
            val strokeWidth = 2.dp.toPx()
            drawCircle(
                color = PuasaMubinColors.CalendarMuted,
                radius = (minOf(size.width, size.height) - strokeWidth) / 2f,
                style = Stroke(
                    width = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                        phase = 0f
                    )
                )
            )
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onToggle),
        color = PuasaMubinColors.Card,
        shape = cardShape,
        border = BorderStroke(1.dp, PuasaMubinColors.CardBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .then(statusMarker),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFastingToday) Icons.Default.Check else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isFastingToday) Color.White else PuasaMubinColors.CalendarMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isFastingToday) {
                        "Alhamdulillah · Puasa Hari Ini"
                    } else {
                        "Tandai puasa hari ini"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = PuasaMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = PuasaMubinColors.TextTertiary,
                    maxLines = 1
                )
            }
            Surface(
                color = if (isFastingToday) PuasaMubinColors.SuccessSoft else PuasaMubinColors.NeutralSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isFastingToday) PuasaMubinColors.SuccessBorder else PuasaMubinColors.CardBorder
                )
            ) {
                Text(
                    text = if (isFastingToday) "Tercatat" else "Catat",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFastingToday) PuasaMubinColors.Success else PuasaMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PuasaCalendarCard(
    viewYear: Int,
    viewMonth: Int,
    nowCalendar: Calendar,
    cells: List<PuasaCalendarCell>,
    fastedDates: Set<Int>,
    sunnahDates: Set<Int>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PuasaMubinColors.Card),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PuasaMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "KALENDER\nPUASA",
                    style = MaterialTheme.typography.titleSmall,
                    color = PuasaMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.55.sp,
                    lineHeight = 21.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onPreviousMonth, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Bulan sebelumnya",
                        tint = PuasaMubinColors.Hero
                    )
                }
                Text(
                    text = "${indonesianMonthNames[viewMonth]}\n$viewYear",
                    style = MaterialTheme.typography.labelMedium,
                    color = PuasaMubinColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Bulan berikutnya",
                        tint = PuasaMubinColors.Hero
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                puasaWeekdayLabels.forEachIndexed { index, label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == 4) PuasaMubinColors.GoldDark else PuasaMubinColors.TextTertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEachIndexed { dayIndex, cell ->
                        PuasaCalendarDay(
                            cell = cell,
                            dayIndex = dayIndex,
                            isToday = cell.year == nowCalendar.get(Calendar.YEAR) &&
                                cell.month == nowCalendar.get(Calendar.MONTH) &&
                                cell.day == nowCalendar.get(Calendar.DAY_OF_MONTH),
                            isFasted = cell.isCurrentMonth && cell.day in fastedDates,
                            isSunnahSuggestion = cell.isCurrentMonth && cell.day in sunnahDates,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(PuasaMubinColors.CardBorder)
            )
            Spacer(modifier = Modifier.height(12.dp))
            PuasaCalendarLegend()
        }
    }
}

@Composable
private fun PuasaCalendarDay(
    cell: PuasaCalendarCell,
    dayIndex: Int,
    isToday: Boolean,
    isFasted: Boolean,
    isSunnahSuggestion: Boolean,
    modifier: Modifier = Modifier
) {
    val circleModifier = when {
        isFasted -> Modifier.background(PuasaMubinColors.Hero, CircleShape)
        isToday -> Modifier
            .background(PuasaMubinColors.GoldSoft.copy(alpha = 0.30f), CircleShape)
            .border(2.dp, PuasaMubinColors.Gold, CircleShape)
        isSunnahSuggestion -> Modifier.border(1.dp, PuasaMubinColors.Gold, CircleShape)
        else -> Modifier
    }
    val textColor = when {
        !cell.isCurrentMonth -> PuasaMubinColors.CalendarMuted
        isFasted -> Color.White
        isToday -> PuasaMubinColors.TextPrimary
        isSunnahSuggestion -> PuasaMubinColors.GoldDark
        dayIndex == 4 -> PuasaMubinColors.GoldDark
        else -> PuasaMubinColors.TextSecondary
    }

    Box(
        modifier = modifier
            .height(32.dp)
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .then(circleModifier),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = cell.day.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = if (isToday || isFasted || isSunnahSuggestion) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PuasaCalendarLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PuasaLegendItem(
            marker = Modifier
                .size(10.dp)
                .background(PuasaMubinColors.Hero, CircleShape),
            label = "Puasa"
        )
        Spacer(modifier = Modifier.width(14.dp))
        PuasaLegendItem(
            marker = Modifier
                .size(10.dp)
                .border(2.dp, PuasaMubinColors.Gold, CircleShape),
            label = "Hari ini"
        )
        Spacer(modifier = Modifier.width(14.dp))
        PuasaLegendItem(
            marker = Modifier
                .size(10.dp)
                .border(1.dp, PuasaMubinColors.Gold, CircleShape),
            label = "Puasa sunnah"
        )
    }
}

@Composable
private fun PuasaLegendItem(marker: Modifier, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = marker)
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PuasaMubinColors.TextSecondary
        )
    }
}

@Composable
private fun PuasaSunnahCard(
    suggestions: List<SunnahFastingSuggestion>,
    todayDay: Int,
    viewingCurrentMonth: Boolean,
    periodLabel: String
) {
    val upcoming = if (viewingCurrentMonth) {
        suggestions.filter { it.day >= todayDay }
    } else {
        suggestions
    }
    val regularSuggestions = upcoming.filter { it.isMondayOrThursday }.take(4)
    val ayyamulBidhExists = upcoming.any { it.isAyyamulBidh }
    val hasSuggestions = regularSuggestions.isNotEmpty() || ayyamulBidhExists

    Card(
        colors = CardDefaults.cardColors(containerColor = PuasaMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PuasaMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Puasa Sunnah $periodLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = PuasaMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = PuasaMubinColors.SuccessSoft,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${upcoming.size} hari",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = PuasaMubinColors.Success,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (!hasSuggestions) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Tidak ada tanggal tersisa pada bulan yang dipilih.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PuasaMubinColors.TextSecondary
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
                if (regularSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        regularSuggestions.forEach { suggestion ->
                            SunnahDateChip(text = "${suggestion.dayLabel} ${suggestion.day}")
                        }
                    }
                }
                if (ayyamulBidhExists) {
                    if (regularSuggestions.isNotEmpty()) Spacer(modifier = Modifier.height(8.dp))
                    SunnahDateChip(
                        text = "Ayyamul Bidh · tabular",
                        emphasized = true
                    )
                }
            }
        }
    }
}

@Composable
private fun SunnahDateChip(text: String, emphasized: Boolean = false) {
    Surface(
        color = if (emphasized) PuasaMubinColors.GoldSoft.copy(alpha = 0.62f) else PuasaMubinColors.NeutralSoft,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (emphasized) PuasaMubinColors.Gold.copy(alpha = 0.66f) else PuasaMubinColors.Gold.copy(alpha = 0.35f)
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (emphasized) Color(0xFF735105) else Color(0xFF8C6306),
            fontWeight = if (emphasized) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun PuasaStatisticsCard(
    monthCount: Int,
    totalCount: Int,
    yearCount: Int,
    year: Int,
    monthLabel: String,
    yearLabel: String,
    progressDescription: String,
    progress: Float,
    monthDayCount: Int
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PuasaMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PuasaMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STATISTIK",
                    style = MaterialTheme.typography.titleSmall,
                    color = PuasaMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Tahun $year",
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.TextTertiary
                )
            }
            Spacer(modifier = Modifier.height(15.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PuasaStatItem(
                    value = monthCount.toString(),
                    label = monthLabel,
                    modifier = Modifier.weight(1f)
                )
                StatDivider()
                PuasaStatItem(
                    value = formatInteger(totalCount),
                    label = "Total",
                    modifier = Modifier.weight(1f)
                )
                StatDivider()
                PuasaStatItem(
                    value = formatInteger(yearCount),
                    label = yearLabel,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(PuasaMubinColors.CardBorder)
            )
            Spacer(modifier = Modifier.height(11.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = PuasaMubinColors.Gold,
                trackColor = PuasaMubinColors.NeutralSoft
            )
            Spacer(modifier = Modifier.height(7.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = progressDescription,
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.TextTertiary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$monthCount / $monthDayCount hari",
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.GoldDark,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PuasaStatItem(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = PuasaMubinColors.Hero,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PuasaMubinColors.TextSecondary
        )
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(41.dp)
            .background(PuasaMubinColors.CardBorder)
    )
}

@Composable
private fun PuasaIntentAndDoaCard(onDoaClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PuasaMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PuasaMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NIAT & DOA",
                    style = MaterialTheme.typography.titleSmall,
                    color = PuasaMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Lihat Semua ›",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDoaClick)
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = PuasaMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PuasaReferenceTile(
                    label = "Niat Puasa",
                    icon = Icons.Default.MenuBook,
                    iconBackground = PuasaMubinColors.SuccessSoft,
                    iconTint = PuasaMubinColors.Success,
                    modifier = Modifier.weight(1f)
                )
                PuasaReferenceTile(
                    label = "Doa Berbuka",
                    icon = Icons.Default.Nightlight,
                    iconBackground = PuasaMubinColors.GoldSoft.copy(alpha = 0.55f),
                    iconTint = PuasaMubinColors.GoldDark,
                    modifier = Modifier.weight(1f),
                    onClick = onDoaClick
                )
            }
        }
    }
}

@Composable
private fun PuasaReferenceTile(
    label: String,
    icon: ImageVector,
    iconBackground: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tileShape = RoundedCornerShape(14.dp)
    val tileModifier = if (onClick == null) {
        modifier
    } else {
        modifier
            .clip(tileShape)
            .clickable(onClick = onClick)
    }
    Surface(
        modifier = tileModifier,
        color = Color(0xFFFAFAF8),
        shape = tileShape,
        border = BorderStroke(1.dp, PuasaMubinColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PuasaMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PuasaLocationUnavailable(
    message: String?,
    onRetry: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PuasaMubinColors.Card),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PuasaMubinColors.CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.LocationOff,
                contentDescription = null,
                tint = PuasaMubinColors.Gold,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Data Puasa belum tersedia",
                style = MaterialTheme.typography.titleMedium,
                color = PuasaMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message ?: "Izinkan lokasi atau perbarui lokasi untuk menghitung waktu Subuh dan Maghrib.",
                style = MaterialTheme.typography.bodySmall,
                color = PuasaMubinColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onRetry),
                color = PuasaMubinColors.Hero,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "Perbarui Lokasi",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

internal fun resolvePuasaTiming(schedule: PrayerSchedule, currentSeconds: Int): PuasaTiming {
    val imsakSeconds = schedule.imsak.totalSeconds
    val maghribSeconds = schedule.maghrib.totalSeconds
    return when {
        currentSeconds < imsakSeconds -> PuasaTiming(
            phaseLabel = "MENUJU IMSAK",
            statusLabel = "Imsak hari ini",
            targetName = "Imsak",
            targetTime = schedule.imsak.timeString,
            remainingSeconds = imsakSeconds - currentSeconds,
            progress = 0f,
            footerLeft = "Puasa belum dimulai",
            footerRight = "Subuh ${schedule.fajr.timeString}"
        )

        currentSeconds < maghribSeconds -> {
            val fastingDuration = (maghribSeconds - imsakSeconds).coerceAtLeast(1)
            val elapsed = (currentSeconds - imsakSeconds).coerceAtLeast(0)
            PuasaTiming(
                phaseLabel = "MENUJU BERBUKA",
                statusLabel = "Buka Puasa Hari Ini",
                targetName = "Maghrib",
                targetTime = schedule.maghrib.timeString,
                remainingSeconds = maghribSeconds - currentSeconds,
                progress = elapsed.toFloat() / fastingDuration.toFloat(),
                footerLeft = "Waktu puasa terlewati ${(elapsed * 100 / fastingDuration).coerceIn(0, 100)}%",
                footerRight = "Subuh ${schedule.fajr.timeString}"
            )
        }

        else -> PuasaTiming(
            phaseLabel = "WAKTU BERBUKA",
            statusLabel = "Maghrib telah tiba",
            targetName = "Maghrib",
            targetTime = schedule.maghrib.timeString,
            remainingSeconds = 0,
            progress = 1f,
            footerLeft = "Puasa hari ini telah berakhir",
            footerRight = "Imsak ${schedule.imsak.timeString}"
        )
    }
}

private fun buildPuasaCalendarCells(year: Int, month: Int, timeZone: TimeZone): List<PuasaCalendarCell> {
    val monthCalendar = calendarAtNoon(year, month, 1, timeZone)
    val firstDayIndex = (monthCalendar.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Senin = 0
    val daysInCurrentMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val previousMonthCalendar = calendarAtNoon(year, month, 1, timeZone).apply {
        add(Calendar.MONTH, -1)
    }
    val daysInPreviousMonth = previousMonthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = ((firstDayIndex + daysInCurrentMonth + 6) / 7) * 7

    return (0 until totalCells).map { index ->
        when {
            index < firstDayIndex -> {
                val calendar = calendarAtNoon(year, month, 1, timeZone).apply { add(Calendar.MONTH, -1) }
                PuasaCalendarCell(
                    year = calendar.get(Calendar.YEAR),
                    month = calendar.get(Calendar.MONTH),
                    day = daysInPreviousMonth - firstDayIndex + index + 1,
                    isCurrentMonth = false
                )
            }

            index < firstDayIndex + daysInCurrentMonth -> PuasaCalendarCell(
                year = year,
                month = month,
                day = index - firstDayIndex + 1,
                isCurrentMonth = true
            )

            else -> {
                val calendar = calendarAtNoon(year, month, 1, timeZone).apply { add(Calendar.MONTH, 1) }
                PuasaCalendarCell(
                    year = calendar.get(Calendar.YEAR),
                    month = calendar.get(Calendar.MONTH),
                    day = index - firstDayIndex - daysInCurrentMonth + 1,
                    isCurrentMonth = false
                )
            }
        }
    }
}

private fun buildSunnahFastingSuggestions(
    year: Int,
    month: Int,
    timeZone: TimeZone
): List<SunnahFastingSuggestion> {
    val dayCount = daysInGregorianMonth(year, month, timeZone)
    return (1..dayCount).mapNotNull { day ->
        val calendar = calendarAtNoon(year, month, day, timeZone)
        val hijri = HijriCalculator.gregorianToHijri(year, month + 1, day)
        val isMondayOrThursday = calendar.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY ||
            calendar.get(Calendar.DAY_OF_WEEK) == Calendar.THURSDAY
        val isAyyamulBidh = hijri.day in 13..15
        if (!isMondayOrThursday && !isAyyamulBidh) {
            null
        } else {
            SunnahFastingSuggestion(
                day = day,
                dayLabel = weekdayShortLabel(calendar.get(Calendar.DAY_OF_WEEK)),
                isMondayOrThursday = isMondayOrThursday,
                isAyyamulBidh = isAyyamulBidh
            )
        }
    }
}

private fun calendarAtNoon(year: Int, month: Int, day: Int, timeZone: TimeZone): Calendar {
    return Calendar.getInstance(timeZone).apply {
        clear()
        set(year, month, day, 12, 0, 0)
    }
}

private fun daysInGregorianMonth(year: Int, month: Int, timeZone: TimeZone): Int {
    return calendarAtNoon(year, month, 1, timeZone).getActualMaximum(Calendar.DAY_OF_MONTH)
}

internal fun fastingDateKey(timeZone: TimeZone, nowMillis: Long): String {
    return fastingDateKey(Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis })
}

private fun fastingDateKey(calendar: Calendar): String {
    return String.format(
        Locale.US,
        "%04d%02d%02d",
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH)
    )
}

private fun parseFastingDateKey(key: String): Triple<Int, Int, Int>? {
    if (key.length != 8 || key.any { !it.isDigit() }) return null
    val year = key.substring(0, 4).toIntOrNull() ?: return null
    val monthOneBased = key.substring(4, 6).toIntOrNull() ?: return null
    val day = key.substring(6, 8).toIntOrNull() ?: return null
    if (monthOneBased !in 1..12 || day !in 1..31) return null
    return Triple(year, monthOneBased - 1, day)
}

private fun secondsSinceMidnight(calendar: Calendar): Int {
    return calendar.get(Calendar.HOUR_OF_DAY) * 3600 +
        calendar.get(Calendar.MINUTE) * 60 + calendar.get(Calendar.SECOND)
}

private fun formatIndonesianDate(calendar: Calendar, timeZone: TimeZone): String {
    return SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).apply {
        this.timeZone = timeZone
    }.format(calendar.time)
}


/** Matches the timetable timezone rather than assuming every location uses WIB. */
private fun shortTimeZoneLabel(timeZone: TimeZone): String = when (timeZone.id) {
    "Asia/Jakarta" -> "WIB"
    "Asia/Makassar" -> "WITA"
    "Asia/Jayapura" -> "WIT"
    else -> timeZone.getDisplayName(false, TimeZone.SHORT, Locale("id", "ID"))
}

private fun weekdayShortLabel(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.MONDAY -> "Sen"
    Calendar.TUESDAY -> "Sel"
    Calendar.WEDNESDAY -> "Rab"
    Calendar.THURSDAY -> "Kam"
    Calendar.FRIDAY -> "Jum"
    Calendar.SATURDAY -> "Sab"
    else -> "Min"
}

private fun twoDigit(value: Int): String = String.format(Locale.US, "%02d", value.coerceAtLeast(0))

private fun formatInteger(value: Int): String = NumberFormat.getIntegerInstance(Locale("id", "ID")).format(value)

private val indonesianMonthNames = arrayOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

private val puasaWeekdayLabels = listOf("S", "S", "R", "K", "J", "S", "M")
