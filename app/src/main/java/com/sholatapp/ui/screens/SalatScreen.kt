package com.sholatapp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.viewmodel.PrayerViewModel
import com.sholatapp.viewmodel.UiState
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

private const val SALAT_WEEK_DAY_COUNT = 7

private object SalatColors {
    val Background = MubinColors.DeepForest
    val HeroSurface = MubinColors.HeroSurface
    val Gold = MubinColors.SoftGold
    val GoldLight = Color(0xFFF2DB8D)
    val TextOnDark = Color(0xFFF9FAF8)
    val TextMuted = Color(0xFFC7DBD1)
    val Card = MubinColors.HeroSurface
    val CardMuted = MubinColors.HeroSurfaceMuted
    val CardBorder = MubinColors.SoftGold.copy(alpha = 0.24f)
    val InactiveBorder = Color.White.copy(alpha = 0.12f)
}

internal data class SalatDayOption(
    val offset: Int,
    val startOfDayMillis: Long,
    val dayLabel: String,
    val dateLabel: String,
    val fullLabel: String
)

/** Production wrapper. Device location and ticking state remain in the ViewModel. */
@Composable
fun SalatScreen(
    viewModel: PrayerViewModel,
    onRefreshLocation: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    SalatScreenContent(
        uiState = uiState,
        onRefreshLocation = onRefreshLocation
    )
}

/**
 * Stateless visual surface used by both production and debug-only previews.
 * The date strip derives alternate days locally; it never starts GPS, alarms,
 * audio, or a ViewModel from a preview.
 */
@Composable
internal fun SalatScreenContent(
    uiState: UiState,
    onRefreshLocation: () -> Unit
) {
    val currentSchedule = uiState.prayerSchedule
    val scheduleTimeZone = currentSchedule?.timeZone ?: TimeZone.getDefault()
    val todayKey = currentSchedule?.currentDateKey().orEmpty()
    val dayOptions = remember(scheduleTimeZone.id, todayKey) {
        buildSalatWeek(scheduleTimeZone)
    }
    var selectedOffset by remember(scheduleTimeZone.id, todayKey) { mutableIntStateOf(0) }
    val selectedDay = dayOptions.getOrElse(selectedOffset) { dayOptions.first() }

    LaunchedEffect(todayKey) {
        selectedOffset = 0
    }

    val selectedSchedule = remember(
        currentSchedule,
        selectedDay.startOfDayMillis
    ) {
        when {
            currentSchedule == null -> null
            selectedDay.offset == 0 -> currentSchedule
            else -> runCatching {
                val selectedCalendar = Calendar.getInstance(currentSchedule.timeZone).apply {
                    timeInMillis = selectedDay.startOfDayMillis
                }
                PrayerCalculator.calculatePrayerTimes(
                    calendar = selectedCalendar,
                    latitude = currentSchedule.latitude,
                    longitude = currentSchedule.longitude,
                    locationName = currentSchedule.locationName,
                    timeZone = currentSchedule.timeZone
                )
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SalatColors.Background)
    ) {
        if (uiState.isLoading && currentSchedule == null) {
            CircularProgressIndicator(
                color = SalatColors.Gold,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                SalatHeroHeader(
                    locationAddress = uiState.locationAddress,
                    dayOptions = dayOptions,
                    selectedDay = selectedDay,
                    selectedOffset = selectedOffset,
                    onSelected = { selectedOffset = it }
                )

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    if (currentSchedule != null && selectedSchedule != null) {
                        SalatClockPanel(
                            currentSchedule = currentSchedule,
                            displayedSchedule = selectedSchedule,
                            selectedDay = selectedDay,
                            countdownSeconds = uiState.countdownSeconds
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        if (selectedDay.offset == 0 && isSubuhWindow(currentSchedule)) {
                            SubuhAnimationCard(schedule = currentSchedule)
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Text(
                            text = "Jadwal ${selectedDay.fullLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            color = SalatColors.TextOnDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        PrayerScheduleCard(
                            schedule = selectedSchedule,
                            isToday = selectedDay.offset == 0,
                            checkedPrayers = uiState.checkedPrayers
                        )
                    } else {
                        SalatLocationUnavailable(
                            message = uiState.errorMessage,
                            onRetry = onRefreshLocation
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun SalatHeroHeader(
    locationAddress: String,
    dayOptions: List<SalatDayOption>,
    selectedDay: SalatDayOption,
    selectedOffset: Int,
    onSelected: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(SalatColors.Background)
    ) {
        Image(
            painter = painterResource(R.drawable.mubin_ornament_pattern),
            contentDescription = null,
            colorFilter = ColorFilter.tint(SalatColors.Gold),
            alpha = 0.04f,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.padding(top = 18.dp, bottom = 20.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = SalatColors.Gold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = locationAddress,
                    style = MaterialTheme.typography.labelMedium,
                    color = SalatColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = SalatColors.Gold,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "JADWAL SALAT",
                style = MaterialTheme.typography.titleLarge,
                color = SalatColors.Gold,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
            Text(
                text = selectedDay.fullLabel,
                style = MaterialTheme.typography.labelMedium,
                color = SalatColors.TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 3.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SalatColors.HeroSurface.copy(alpha = 0.86f))
                    .border(
                        width = 1.dp,
                        color = SalatColors.InactiveBorder,
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 6.dp,
                        vertical = 6.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(dayOptions, key = { _, item -> item.startOfDayMillis }) { index, day ->
                        SalatDateChip(
                            option = day,
                            selected = index == selectedOffset,
                            onClick = { onSelected(index) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SalatDateChip(
    option: SalatDayOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val container by animateColorAsState(
        targetValue = if (selected) SalatColors.CardMuted else Color.Transparent,
        animationSpec = tween(180),
        label = "salatDateContainer"
    )
    val dayColor by animateColorAsState(
        targetValue = if (selected) SalatColors.Gold else SalatColors.TextMuted,
        animationSpec = tween(180),
        label = "salatDateDayColor"
    )
    val dateColor by animateColorAsState(
        targetValue = if (selected) SalatColors.TextOnDark else SalatColors.TextOnDark.copy(alpha = 0.86f),
        animationSpec = tween(180),
        label = "salatDateDateColor"
    )

    Column(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .border(
                width = 1.dp,
                color = if (selected) SalatColors.Gold.copy(alpha = 0.68f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = option.dayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = dayColor,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = option.dateLabel,
            style = MaterialTheme.typography.titleSmall,
            color = dateColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SalatClockPanel(
    currentSchedule: PrayerSchedule,
    displayedSchedule: PrayerSchedule,
    selectedDay: SalatDayOption,
    countdownSeconds: Int
) {
    val nextPrayer = if (selectedDay.offset == 0) currentSchedule.getNextPrayer() else null
    Card(
        colors = CardDefaults.cardColors(containerColor = SalatColors.HeroSurface),
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SalatColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SalatAnalogClock(
                schedule = currentSchedule,
                displayedSchedule = displayedSchedule,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
            )

            Column(modifier = Modifier.weight(1.04f)) {
                Text(
                    text = if (selectedDay.offset == 0) "Waktu berikutnya" else "Jadwal dipilih",
                    style = MaterialTheme.typography.labelMedium,
                    color = SalatColors.TextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = nextPrayer?.name ?: selectedDay.fullLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = SalatColors.Gold,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedDay.offset == 0) {
                    Text(
                        text = nextPrayer?.timeString ?: "--:--",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SalatColors.TextOnDark,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SalatColors.CardMuted),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            SalatColors.Gold.copy(alpha = 0.30f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(
                                text = formatCountdown(countdownSeconds),
                                style = MaterialTheme.typography.titleMedium,
                                color = SalatColors.Gold,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "menuju adzan",
                                style = MaterialTheme.typography.labelSmall,
                                color = SalatColors.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerScheduleCard(
    schedule: PrayerSchedule,
    isToday: Boolean,
    checkedPrayers: Set<String>
) {
    val currentSeconds = if (isToday) schedule.currentSeconds() else -1
    val nextPrayer = if (isToday) schedule.getNextPrayer() else null

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        schedule.allTimes.forEach { prayer ->
            val isSunrise = prayer.nameKey == PrayerInfo.SUNRISE
            val isChecked = isToday && prayer.nameKey in checkedPrayers
            val isNext = prayer.nameKey == nextPrayer?.nameKey
            val isPassed = isToday && prayer.totalSeconds <= currentSeconds
            PrayerTimeScheduleRow(
                prayer = prayer,
                isSunrise = isSunrise,
                isChecked = isChecked,
                isPassed = isPassed,
                isNext = isNext
            )
        }
    }
}

/**
 * Every active row is one horizontal line: name can ellipsize, while status and
 * time are protected from wrapping. This specifically avoids the Maghrib time
 * clipping seen in the earlier multi-column layout.
 */
@Composable
private fun PrayerTimeScheduleRow(
    prayer: PrayerInfo,
    isSunrise: Boolean,
    isChecked: Boolean,
    isPassed: Boolean,
    isNext: Boolean
) {
    val cardColor = when {
        isNext -> SalatColors.CardMuted
        else -> SalatColors.Card
    }
    val borderColor = when {
        isNext -> SalatColors.Gold
        else -> SalatColors.InactiveBorder
    }
    val primaryText = when {
        isNext -> SalatColors.Gold
        isPassed || isChecked -> SalatColors.TextMuted
        else -> SalatColors.TextOnDark
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSunrise) {
                Icon(
                    imageVector = Icons.Default.WbSunny,
                    contentDescription = null,
                    tint = if (isPassed) SalatColors.TextMuted else SalatColors.Gold,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Box(
                    modifier = Modifier.size(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isChecked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(SalatColors.Gold)
                                .border(
                                    width = 1.dp,
                                    color = SalatColors.GoldLight,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Sudah dicatat",
                                tint = SalatColors.Background,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (isNext) SalatColors.Gold else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (isNext) {
                                        SalatColors.Gold
                                    } else {
                                        SalatColors.TextMuted.copy(alpha = 0.7f)
                                    },
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = prayer.name,
                style = MaterialTheme.typography.titleSmall,
                color = primaryText,
                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (isNext) {
                Text(
                    text = "Berikutnya",
                    style = MaterialTheme.typography.labelSmall,
                    color = SalatColors.GoldLight,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = prayer.timeString,
                style = MaterialTheme.typography.titleMedium,
                color = if (isNext) SalatColors.Gold else primaryText,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SalatLocationUnavailable(
    message: String?,
    onRetry: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SalatColors.HeroSurface),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SalatColors.CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.LocationOff,
                contentDescription = null,
                tint = SalatColors.Gold,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Jadwal salat belum tersedia",
                style = MaterialTheme.typography.titleMedium,
                color = SalatColors.TextOnDark,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message ?: "Izinkan lokasi atau perbarui GPS untuk menghitung jadwal wilayah Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = SalatColors.TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onRetry,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SalatColors.Gold),
                border = androidx.compose.foundation.BorderStroke(1.dp, SalatColors.Gold)
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Perbarui lokasi")
            }
        }
    }
}

/** Preserves the Subuh arrival transition after the Salat visual refresh. */
@Composable
private fun SubuhAnimationCard(schedule: PrayerSchedule) {
    var animationStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationStarted = true }
    val highlight by animateColorAsState(
        targetValue = if (animationStarted) SalatColors.Gold else SalatColors.TextOnDark,
        animationSpec = tween(durationMillis = 900),
        label = "subuhHighlight"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = SalatColors.HeroSurface),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, highlight.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WbSunny,
                contentDescription = null,
                tint = highlight,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Waktu Subuh telah masuk",
                    style = MaterialTheme.typography.titleSmall,
                    color = SalatColors.TextOnDark,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Subuh ${schedule.fajr.timeString}",
                    style = MaterialTheme.typography.labelMedium,
                    color = highlight
                )
            }
        }
    }
}

@Composable
private fun SalatAnalogClock(
    schedule: PrayerSchedule,
    displayedSchedule: PrayerSchedule,
    modifier: Modifier = Modifier
) {
    val calendar = schedule.currentCalendar()
    val nextPrayer = schedule.getNextPrayer()
    val targetPrayer = nextPrayer ?: displayedSchedule.fajr
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.clip(CircleShape)) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val radius = size.minDimension / 2f

        drawCircle(SalatColors.Background, radius, center = Offset(centerX, centerY))
        drawCircle(
            color = SalatColors.Gold.copy(alpha = 0.72f),
            radius = radius,
            center = Offset(centerX, centerY),
            style = Stroke(width = 2.dp.toPx())
        )

        for (index in 0 until 60) {
            val angle = Math.toRadians(index * 6.0 - 90.0)
            val outerRadius = radius - 7.dp.toPx()
            val innerRadius = radius - if (index % 5 == 0) 16.dp.toPx() else 11.dp.toPx()
            drawLine(
                color = if (index % 5 == 0) SalatColors.Gold else SalatColors.TextOnDark.copy(alpha = 0.35f),
                start = Offset(
                    centerX + innerRadius * cos(angle).toFloat(),
                    centerY + innerRadius * sin(angle).toFloat()
                ),
                end = Offset(
                    centerX + outerRadius * cos(angle).toFloat(),
                    centerY + outerRadius * sin(angle).toFloat()
                ),
                strokeWidth = if (index % 5 == 0) 1.7.dp.toPx() else 0.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        for (number in 1..12) {
            val angle = Math.toRadians(number * 30.0 - 90.0)
            val textRadius = radius - 29.dp.toPx()
            val textLayout = textMeasurer.measure(
                text = number.toString(),
                style = TextStyle(
                    color = SalatColors.Gold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            )
            val textCenter = Offset(
                centerX + textRadius * cos(angle).toFloat(),
                centerY + textRadius * sin(angle).toFloat()
            )
            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(
                    textCenter.x - textLayout.size.width / 2f,
                    textCenter.y - textLayout.size.height / 2f
                )
            )
        }

        val hour = calendar.get(Calendar.HOUR_OF_DAY) % 12
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)
        val hourAngle = Math.toRadians(hour * 30.0 + minute * 0.5 - 90.0)
        val minuteAngle = Math.toRadians(minute * 6.0 + second * 0.1 - 90.0)
        val secondAngle = Math.toRadians(second * 6.0 - 90.0)

        drawLine(
            color = SalatColors.TextOnDark,
            start = Offset(centerX, centerY),
            end = Offset(
                centerX + radius * 0.42f * cos(hourAngle).toFloat(),
                centerY + radius * 0.42f * sin(hourAngle).toFloat()
            ),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = SalatColors.TextOnDark,
            start = Offset(centerX, centerY),
            end = Offset(
                centerX + radius * 0.62f * cos(minuteAngle).toFloat(),
                centerY + radius * 0.62f * sin(minuteAngle).toFloat()
            ),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = SalatColors.Gold,
            start = Offset(centerX, centerY),
            end = Offset(
                centerX + radius * 0.70f * cos(secondAngle).toFloat(),
                centerY + radius * 0.70f * sin(secondAngle).toFloat()
            ),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )

        val targetHour = targetPrayer.hour % 12
        val targetHourAngle = Math.toRadians(targetHour * 30.0 + targetPrayer.minute * 0.5 - 90.0)
        val targetMinuteAngle = Math.toRadians(targetPrayer.minute * 6.0 - 90.0)
        drawLine(
            color = SalatColors.Gold.copy(alpha = 0.5f),
            start = Offset(centerX, centerY),
            end = Offset(
                centerX + radius * 0.34f * cos(targetHourAngle).toFloat(),
                centerY + radius * 0.34f * sin(targetHourAngle).toFloat()
            ),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = SalatColors.Gold.copy(alpha = 0.5f),
            start = Offset(centerX, centerY),
            end = Offset(
                centerX + radius * 0.50f * cos(targetMinuteAngle).toFloat(),
                centerY + radius * 0.50f * sin(targetMinuteAngle).toFloat()
            ),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(SalatColors.Gold, radius = 4.dp.toPx(), center = Offset(centerX, centerY))
    }
}

internal fun buildSalatWeek(
    timeZone: TimeZone,
    nowMillis: Long = System.currentTimeMillis()
): List<SalatDayOption> {
    val start = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val dayNames = arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
    val monthNames = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    return List(SALAT_WEEK_DAY_COUNT) { offset ->
        val date = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
        SalatDayOption(
            offset = offset,
            startOfDayMillis = date.timeInMillis,
            dayLabel = dayNames[date.get(Calendar.DAY_OF_WEEK) - 1],
            dateLabel = date.get(Calendar.DAY_OF_MONTH).toString(),
            fullLabel = "${date.get(Calendar.DAY_OF_MONTH)} ${monthNames[date.get(Calendar.MONTH)]}"
        )
    }
}

private fun isSubuhWindow(schedule: PrayerSchedule): Boolean {
    val now = schedule.currentSeconds()
    return now in schedule.fajr.totalSeconds until schedule.sunrise.totalSeconds
}

internal fun formatCountdown(seconds: Int): String {
    val safeSeconds = seconds.coerceAtLeast(0)
    return String.format(
        "%02d:%02d:%02d",
        safeSeconds / 3600,
        (safeSeconds % 3600) / 60,
        safeSeconds % 60
    )
}
