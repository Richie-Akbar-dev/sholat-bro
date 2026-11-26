package com.sholatapp.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.data.MahfudzotData
import com.sholatapp.model.PrayerInfo
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.viewmodel.MutabaahViewModel
import com.sholatapp.viewmodel.PrayerViewModel
import com.sholatapp.viewmodel.UiState
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Calendar

/**
 * Screen-local extensions of the approved Mubin palette. The semantic state
 * colors stay muted so prayer data, rather than decoration, remains primary.
 */
private object HomeLightColors {
    val Background = MubinColors.WarmOffWhite
    val Surface = MubinColors.SurfaceCard
    val HeroGreen = MubinColors.DeepForest
    val HeroGreenDark = MubinColors.HeroSurface
    val Gold = MubinColors.SoftGold
    val GoldSoft = Color(0xFFFFF5D8)
    val GoldSoftBorder = Color(0xFFEADAA7)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF87918B)
    val TextOnHero = Color.White
    val HeroTextMuted = Color(0xFFC7DBD1)
    val TextGold = MubinColors.SoftGold
    val Divider = MubinColors.Divider
    val CardBorder = Color(0xFFE9E5DC)
    val PassedText = Color(0xFF87918B)
    val CheckGreen = Color(0xFF27734E)
    val CheckGreenSoft = Color(0xFFE8F4EC)
    val ErrorSoft = Color(0xFFF9DEDC)
    val Error = Color(0xFFB3261E)
}

/** The dashboard photograph is intentionally a quiet decorative layer. */
private const val HERO_MOSQUE_IMAGE_ALPHA = 0.20f

@Composable
fun HomeScreen(
    viewModel: PrayerViewModel,
    onRefreshLocation: () -> Unit,
    userName: String,
    onKiblatClick: () -> Unit,
    onDzikirClick: () -> Unit,
    onMutabaahClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSalatClick: () -> Unit,
    onMushafClick: () -> Unit,
    mutabaahViewModel: MutabaahViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val mutabaahState by mutabaahViewModel.uiState.collectAsState()
    HomeScreenContent(
        uiState = uiState,
        mutabaahCompletionPercent = mutabaahState.completionPercent,
        onRefreshLocation = onRefreshLocation,
        userName = userName,
        onKiblatClick = onKiblatClick,
        onDzikirClick = onDzikirClick,
        onMutabaahClick = onMutabaahClick,
        onNotificationClick = onNotificationClick,
        onSettingsClick = onSettingsClick,
        onSalatClick = onSalatClick,
        onMushafClick = onMushafClick,
        onCheckPrayer = viewModel::checkPrayer,
        onUncheckPrayer = viewModel::uncheckPrayer
    )
}

/**
 * Stateless Beranda presentation. Keeping device data and callbacks at this
 * boundary makes the real screen and debug-only Android Studio previews render
 * the identical UI without starting GPS, alarms, or a ViewModel.
 */
@Composable
internal fun HomeScreenContent(
    uiState: UiState,
    mutabaahCompletionPercent: Int = 0,
    onRefreshLocation: () -> Unit,
    userName: String,
    onKiblatClick: () -> Unit,
    onDzikirClick: () -> Unit,
    onMutabaahClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSalatClick: () -> Unit,
    onMushafClick: () -> Unit,
    onCheckPrayer: (String) -> Unit,
    onUncheckPrayer: (String) -> Unit
) {
    val mahfudzot = remember { MahfudzotData.getTodayMahfudzot() }
    val schedule = uiState.prayerSchedule
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeLightColors.Background)
    ) {
        if (uiState.isLoading && schedule == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = HomeLightColors.HeroGreen)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                HomeHeaderSection(
                    locationAddress = uiState.locationAddress,
                    isLoading = uiState.isLoading,
                    timeZone = schedule?.timeZone,
                    currentTimeStr = uiState.currentTimeStr,
                    userName = userName,
                    onRefreshLocation = onRefreshLocation,
                    onNotificationClick = onNotificationClick,
                    onSettingsClick = onSettingsClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Mosque photograph remains subtle enough for the countdown.
                if (schedule != null) {
                    NextPrayerHeroCard(
                        schedule = schedule,
                        uiState = uiState,
                        mutabaahCompletionPercent = mutabaahCompletionPercent
                    )
                }

                if (schedule != null) {
                    PrayerTimesGrid(
                        schedule = schedule,
                        checkedPrayers = uiState.checkedPrayers,
                        onSalatClick = onSalatClick
                    )
                }

                QuickActionsSection(
                    onKiblatClick = onKiblatClick,
                    onDzikirClick = onDzikirClick,
                    onMutabaahClick = onMutabaahClick,
                    onMushafClick = onMushafClick
                )

                if (schedule != null) {
                    PrayerTrackingSection(
                        schedule = schedule,
                        checkedPrayers = uiState.checkedPrayers,
                        onCheckPrayer = onCheckPrayer,
                        onUncheckPrayer = onUncheckPrayer
                    )
                }

                SpiritualQuoteSection(mahfudzot = mahfudzot)

                // Error message
                if (uiState.errorMessage != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = HomeLightColors.ErrorSoft
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            HomeLightColors.Error.copy(alpha = 0.18f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                null,
                                tint = HomeLightColors.Error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                uiState.errorMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HomeLightColors.Error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// ==================== HEADER SECTION ====================
@Composable
private fun HomeHeaderSection(
    locationAddress: String,
    isLoading: Boolean,
    timeZone: java.util.TimeZone?,
    currentTimeStr: String,
    userName: String,
    onRefreshLocation: () -> Unit,
    onNotificationClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val today = Calendar.getInstance(timeZone ?: java.util.TimeZone.getDefault())
    val dateStr = formatHomeDate(today)
    val greeting = greetingFor(currentTimeStr, today)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(HomeLightColors.HeroGreen)
    ) {
        Image(
            painter = painterResource(R.drawable.mubin_ornament_pattern),
            contentDescription = null,
            colorFilter = ColorFilter.tint(HomeLightColors.Gold),
            alpha = 0.04f,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 16.dp, bottom = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = HomeLightColors.Gold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = locationAddress,
                    style = MaterialTheme.typography.labelMedium,
                    color = HomeLightColors.HeroTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefreshLocation,
                    enabled = !isLoading,
                    modifier = Modifier.size(34.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = HomeLightColors.Gold
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Perbarui lokasi",
                            tint = HomeLightColors.HeroTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onNotificationClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = "Riwayat notifikasi",
                        tint = HomeLightColors.HeroTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onSettingsClick, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Pengaturan",
                        tint = HomeLightColors.HeroTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = dateStr,
                style = MaterialTheme.typography.labelMedium,
                color = HomeLightColors.Gold.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$greeting,",
                style = MaterialTheme.typography.titleMedium,
                color = HomeLightColors.HeroTextMuted
            )
            Text(
                text = if (userName.isNotBlank()) userName else "Muslim",
                style = MaterialTheme.typography.headlineMedium,
                color = HomeLightColors.TextOnHero,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

internal fun formatHomeDate(calendar: Calendar): String {
    val dayNames = arrayOf("Ahad", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
    val monthNames = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )
    return "${dayNames[calendar.get(Calendar.DAY_OF_WEEK) - 1]}, " +
        "${calendar.get(Calendar.DAY_OF_MONTH)} ${monthNames[calendar.get(Calendar.MONTH)]}"
}

internal fun greetingFor(currentTimeStr: String, calendar: Calendar): String {
    val hour = currentTimeStr.substringBefore(":").toIntOrNull()
        ?: calendar.get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..17 -> "Selamat sore"
        else -> "Selamat malam"
    }
}

// ==================== MAHFUDZOT ====================
@Composable
private fun SpiritualQuoteSection(mahfudzot: com.sholatapp.data.Mahfudzot) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Mahfudzot hari ini",
            style = MaterialTheme.typography.titleMedium,
            color = HomeLightColors.TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = HomeLightColors.Surface),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, HomeLightColors.CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = mahfudzot.arabic,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = QuranArabicFont,
                    color = HomeLightColors.TextGold,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = mahfudzot.meaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HomeLightColors.TextSecondary,
                    lineHeight = 20.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ==================== HERO CARD: NEXT PRAYER + COUNTDOWN ====================
@Composable
private fun NextPrayerHeroCard(
    schedule: com.sholatapp.model.PrayerSchedule,
    uiState: UiState,
    mutabaahCompletionPercent: Int
) {
    val nextPrayer = schedule.getNextPrayer()
    val countdown = uiState.countdownSeconds

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = HomeLightColors.HeroGreen
        ),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            HomeLightColors.Gold.copy(alpha = 0.26f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Decorative photo only: its low opacity preserves countdown contrast.
            Image(
                painter = painterResource(R.drawable.mubin_dashboard_mosque),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = HERO_MOSQUE_IMAGE_ALPHA
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // "Salat berikutnya" label
                Text(
                    text = "Salat berikutnya",
                    style = MaterialTheme.typography.labelLarge,
                    color = HomeLightColors.TextOnHero.copy(alpha = 0.8f),
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Next prayer name
                Text(
                    text = nextPrayer?.name ?: "--",
                    style = MaterialTheme.typography.headlineLarge,
                    color = HomeLightColors.TextOnHero,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Prayer time
                Text(
                    text = nextPrayer?.timeString ?: "--:--",
                    style = MaterialTheme.typography.titleMedium,
                    color = HomeLightColors.Gold,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Countdown
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CountdownUnit(value = countdown / 3600)
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium,
                        color = HomeLightColors.TextOnHero.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold
                    )
                    CountdownUnit(value = (countdown % 3600) / 60)
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium,
                        color = HomeLightColors.TextOnHero.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold
                    )
                    CountdownUnit(value = countdown % 60)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "menuju adzan",
                    style = MaterialTheme.typography.labelSmall,
                    color = HomeLightColors.TextOnHero.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Mutaba’ah hari ini · ${mutabaahCompletionPercent.coerceIn(0, 100)}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = HomeLightColors.TextOnHero.copy(alpha = 0.84f),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { mutabaahCompletionPercent.coerceIn(0, 100) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    color = HomeLightColors.Gold,
                    trackColor = HomeLightColors.TextOnHero.copy(alpha = 0.16f)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun CountdownUnit(value: Int) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = HomeLightColors.HeroGreenDark
        ),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color.White.copy(alpha = 0.12f)
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = String.format("%02d", value),
                style = MaterialTheme.typography.headlineMedium,
                color = HomeLightColors.TextOnHero,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== PRAYER TIMES GRID (2 COLUMNS) ====================
@Composable
private fun PrayerTimesGrid(
    schedule: com.sholatapp.model.PrayerSchedule,
    checkedPrayers: Set<String>,
    onSalatClick: () -> Unit
) {
    val currentSeconds = schedule.currentSeconds()
    val nextPrayer = schedule.getNextPrayer()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onSalatClick() }
    ) {
        Text(
            text = "Jadwal Salat hari ini",
            style = MaterialTheme.typography.titleMedium,
            color = HomeLightColors.TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))

        // 2-column grid: 3 rows for 6 times (Subuh+Terbit, Dzuhur+Ashar, Maghrib+Isya)
        val allTimes = schedule.allTimes

        // Row 1: Subuh + Syuruq
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrayerTimeCard(
                prayer = allTimes[0], // Fajr
                isNext = nextPrayer?.nameKey == allTimes[0].nameKey,
                isPassed = allTimes[0].totalSeconds <= currentSeconds,
                isChecked = allTimes[0].nameKey in checkedPrayers,
                modifier = Modifier.weight(1f)
            )
            PrayerTimeCard(
                prayer = allTimes[1], // Sunrise
                isNext = false,
                isPassed = allTimes[1].totalSeconds <= currentSeconds,
                isChecked = false,
                isSunrise = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Row 2: Dzuhur + Ashar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrayerTimeCard(
                prayer = allTimes[2], // Dhuhr
                isNext = nextPrayer?.nameKey == allTimes[2].nameKey,
                isPassed = allTimes[2].totalSeconds <= currentSeconds,
                isChecked = allTimes[2].nameKey in checkedPrayers,
                modifier = Modifier.weight(1f)
            )
            PrayerTimeCard(
                prayer = allTimes[3], // Asr
                isNext = nextPrayer?.nameKey == allTimes[3].nameKey,
                isPassed = allTimes[3].totalSeconds <= currentSeconds,
                isChecked = allTimes[3].nameKey in checkedPrayers,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Row 3: Maghrib + Isya
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrayerTimeCard(
                prayer = allTimes[4], // Maghrib
                isNext = nextPrayer?.nameKey == allTimes[4].nameKey,
                isPassed = allTimes[4].totalSeconds <= currentSeconds,
                isChecked = allTimes[4].nameKey in checkedPrayers,
                modifier = Modifier.weight(1f)
            )
            PrayerTimeCard(
                prayer = allTimes[5], // Isha
                isNext = nextPrayer?.nameKey == allTimes[5].nameKey,
                isPassed = allTimes[5].totalSeconds <= currentSeconds,
                isChecked = allTimes[5].nameKey in checkedPrayers,
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun PrayerTimeCard(
    prayer: PrayerInfo,
    isNext: Boolean,
    isPassed: Boolean,
    isChecked: Boolean,
    isSunrise: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isChecked -> HomeLightColors.CheckGreenSoft
        isNext -> HomeLightColors.HeroGreen
        else -> HomeLightColors.Surface
    }
    val nameColor = when {
        isChecked -> HomeLightColors.CheckGreen
        isNext -> HomeLightColors.TextOnHero
        isPassed -> HomeLightColors.PassedText
        else -> HomeLightColors.TextPrimary
    }
    val timeColor = when {
        isChecked -> HomeLightColors.CheckGreen
        isNext -> HomeLightColors.Gold
        isPassed -> HomeLightColors.PassedText
        else -> HomeLightColors.TextSecondary
    }
    val borderColor = when {
        isChecked -> HomeLightColors.CheckGreen.copy(alpha = 0.26f)
        isNext -> HomeLightColors.Gold.copy(alpha = 0.58f)
        else -> HomeLightColors.CardBorder
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        elevation = if (isNext) CardDefaults.cardElevation(2.dp) else CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSunrise) {
                    Icon(
                        Icons.Default.WbSunny,
                        contentDescription = null,
                        tint = if (isPassed) HomeLightColors.PassedText else HomeLightColors.Gold,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (isChecked) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = HomeLightColors.CheckGreen,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (isNext) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(HomeLightColors.Gold)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = prayer.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = nameColor,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = prayer.timeString,
                style = MaterialTheme.typography.titleLarge,
                color = timeColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==================== QUICK ACTIONS ====================
@Composable
private fun QuickActionsSection(
    onKiblatClick: () -> Unit,
    onDzikirClick: () -> Unit,
    onMutabaahClick: () -> Unit,
    onMushafClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Akses cepat",
            style = MaterialTheme.typography.titleMedium,
            color = HomeLightColors.TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionItem(
                icon = Icons.Default.Explore,
                label = "Kiblat",
                onClick = onKiblatClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionItem(
                icon = Icons.Default.TouchApp,
                label = "Zikir",
                onClick = onDzikirClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionItem(
                icon = Icons.Default.FactCheck,
                label = "Mutaba'ah",
                onClick = onMutabaahClick,
                modifier = Modifier.weight(1f)
            )
            QuickActionItem(
                icon = Icons.Default.MenuBook,
                label = "Mushaf",
                onClick = onMushafClick,
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun QuickActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = HomeLightColors.Surface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, HomeLightColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(HomeLightColors.GoldSoft)
                    .border(
                        width = 1.dp,
                        color = HomeLightColors.GoldSoftBorder,
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = HomeLightColors.HeroGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HomeLightColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==================== PRAYER TRACKING LIST ====================
@Composable
private fun PrayerTrackingSection(
    schedule: com.sholatapp.model.PrayerSchedule,
    checkedPrayers: Set<String>,
    onCheckPrayer: (String) -> Unit,
    onUncheckPrayer: (String) -> Unit
) {
    val currentSeconds = schedule.currentSeconds()
    val prayers = schedule.prayerList
    val checkedCount = prayers.count { it.nameKey in checkedPrayers }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pelacakan Salat",
                style = MaterialTheme.typography.titleMedium,
                color = HomeLightColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$checkedCount/${prayers.size}",
                style = MaterialTheme.typography.labelLarge,
                color = HomeLightColors.HeroGreen,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Progress bar
        val progress = if (prayers.isNotEmpty()) checkedCount.toFloat() / prayers.size else 0f
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .height(6.dp),
            color = HomeLightColors.HeroGreen,
            trackColor = HomeLightColors.Divider,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Prayer list
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = HomeLightColors.Surface),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, HomeLightColors.CardBorder),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            prayers.forEachIndexed { index, prayer ->
                val isChecked = prayer.nameKey in checkedPrayers
                val hasStarted = prayer.totalSeconds <= currentSeconds

                PrayerTrackingItem(
                    prayer = prayer,
                    isChecked = isChecked,
                    isActionAvailable = isChecked || hasStarted,
                    isLast = index == prayers.lastIndex,
                    onClick = {
                        if (isChecked) onUncheckPrayer(prayer.nameKey)
                        else onCheckPrayer(prayer.nameKey)
                    }
                )
            }
        }
    }
}

@Composable
private fun PrayerTrackingItem(
    prayer: PrayerInfo,
    isChecked: Boolean,
    isActionAvailable: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isActionAvailable, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (isChecked) HomeLightColors.CheckGreen
                        else Color.Transparent
                    )
                    .border(
                        width = 2.dp,
                        color = if (isChecked) HomeLightColors.CheckGreen
                        else HomeLightColors.Divider,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isChecked) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Prayer name
            Text(
                text = prayer.name,
                style = MaterialTheme.typography.bodyLarge,
                color = when {
                    isChecked -> HomeLightColors.PassedText
                    !isActionAvailable -> HomeLightColors.TextTertiary
                    else -> HomeLightColors.TextPrimary
                },
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )

            // Time
            Text(
                text = prayer.timeString,
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    isChecked -> HomeLightColors.PassedText
                    !isActionAvailable -> HomeLightColors.TextTertiary
                    else -> HomeLightColors.TextSecondary
                }
            )
        }

        if (!isLast) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 40.dp),
                color = HomeLightColors.Divider,
                thickness = 1.dp
            )
        }
    }
}
