package com.sholatapp.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.azan.AzanPlayer
import com.sholatapp.calculation.PrayerCalculationMethod
import com.sholatapp.data.LocalPrayerPlaceStore
import com.sholatapp.data.LocalStorageStore
import com.sholatapp.data.LocalStorageSummary
import com.sholatapp.data.TilawahData
import com.sholatapp.data.TilawahProgressInfo
import com.sholatapp.data.formatLocalStorageBytes
import com.sholatapp.dnd.DndHelper
import com.sholatapp.location.PrayerTimeZoneResolver
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.viewmodel.UiState
import com.sholatapp.widget.DzikirWidgetReceiver
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object SettingsMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroMuted = Color(0xFF1B4D3E)
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFA97C0E)
    val GoldSoft = Color(0xFFFFF8E7)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9EBE6)
    val CardDivider = Color(0xFFF2F4F0)
    val Tile = Color(0xFFE8F0EA)
    val TileBorder = Color(0xFFD5E3D8)
    val TileText = Color(0xFF1B4D3E)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF89918D)
    val SurfaceSoft = Color(0xFFF8F9F6)
    val Red = Color(0xFFC63D38)
    val RedSoft = Color(0xFFFDE8E8)
    val Warning = Color(0xFF8C6306)
    val WarningSoft = Color(0xFFFFF3D8)
}

/** Local Android capability snapshots; null means the context is intentionally absent. */
internal data class SettingsPermissionState(
    val notificationsGranted: Boolean?,
    val exactAlarmGranted: Boolean?,
    val dndGranted: Boolean?
)

/** Read-only selection copied from the local Azan preferences for the settings row. */
internal data class SettingsAzanSummary(
    val name: String,
    val description: String
)

/** A stateless rendering model for the existing local Tilawah target. */
internal data class KhatamSettingsUiState(
    val activeTargetDays: Int,
    val activeDailyQuota: Int?,
    val completionPercent: Float?,
    val versesRead: Int?,
    val versesRemaining: Int?,
    /** A completed plan can be intentionally restarted without erasing totals. */
    val isPlanComplete: Boolean,
    val deadlineLabel: String?,
    val calendarDaysRemaining: Int?,
    val pendingTargetDays: Int?,
    val pendingEffectiveLabel: String?
)

/**
 * Production entry point. All persisted data and platform checks remain local:
 * preferences are read here, while [SettingsScreenContent] is pure enough for
 * an Android Studio debug preview.
 */
@Composable
fun SettingsScreen(
    uiState: UiState,
    onToggleAlarm: (Boolean) -> Unit,
    onTogglePrepAlarm: (Boolean) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onRefreshLocation: () -> Unit,
    onTimeZoneChange: (String?) -> Unit,
    userName: String = "",
    context: Context? = null,
    /** Increments after the local picker confirms a new bundled Azan. */
    azanSelectionRevision: Int = 0,
    onResetDzikir: (() -> Unit)? = null,
    onChangeAzan: (() -> Unit)? = null,
    onCalculationMethodChange: (PrayerCalculationMethod) -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    var khatamRefreshKey by remember { mutableIntStateOf(0) }
    var storageRefreshKey by remember { mutableIntStateOf(0) }
    var storageSummary by remember(context) { mutableStateOf<LocalStorageSummary?>(null) }
    var nearestMosqueName by remember(context) { mutableStateOf("") }
    val storageScope = rememberCoroutineScope()
    val permissionState = settingsPermissionState(context)

    // File-size inspection and JSON history parsing can grow over time, so
    // storage management is deliberately loaded from Dispatchers.IO.
    LaunchedEffect(context, storageRefreshKey) {
        val localContext = context ?: return@LaunchedEffect
        val snapshot = withContext(Dispatchers.IO) {
            LocalStorageStore.loadSummary(localContext) to LocalPrayerPlaceStore.mosqueName(localContext)
        }
        storageSummary = snapshot.first
        nearestMosqueName = snapshot.second
    }
    var azanSummary by remember(context) { mutableStateOf<SettingsAzanSummary?>(null) }
    // The bundled audio metadata is static, but the selected ID is persisted.
    // Read it independently on IO whenever the picker confirms a new choice.
    LaunchedEffect(context, azanSelectionRevision) {
        azanSummary = context?.let { localContext ->
            withContext(Dispatchers.IO) {
                AzanPlayer(localContext).getSelectedAzanOption().let { option ->
                    SettingsAzanSummary(name = option.name, description = option.description)
                }
            }
        }
    }

    var khatamProgress by remember(context) { mutableStateOf<TilawahProgressInfo?>(null) }
    var storedTargetDays by remember(context) { mutableIntStateOf(TilawahData.DEFAULT_TARGET_DAYS) }
    // Tilawah progress can inspect a long local read-date set and streak, so
    // load it off the UI thread just like storage and profile summaries.
    LaunchedEffect(context, khatamRefreshKey) {
        val localContext = context ?: return@LaunchedEffect
        val snapshot = withContext(Dispatchers.IO) {
            val progress = TilawahData.getProgress(localContext)
            val savedDays = localContext.getSharedPreferences("tilawah_prefs", Context.MODE_PRIVATE)
                .getInt("target_days", TilawahData.DEFAULT_TARGET_DAYS)
            progress to savedDays
        }
        khatamProgress = snapshot.first
        storedTargetDays = snapshot.second
    }
    val activeTargetDays = khatamProgress?.targetDays ?: storedTargetDays
    val displayedTargetDays = khatamProgress?.pendingTargetDays ?: activeTargetDays
    var targetDays by remember(displayedTargetDays) { mutableIntStateOf(displayedTargetDays) }
    val khatamState = KhatamSettingsUiState(
        activeTargetDays = activeTargetDays,
        activeDailyQuota = khatamProgress?.versesPerDay,
        completionPercent = khatamProgress?.completionPercent,
        versesRead = khatamProgress?.versesRead,
        versesRemaining = khatamProgress?.versesRemaining,
        isPlanComplete = khatamProgress?.versesRemaining == 0,
        deadlineLabel = khatamProgress?.let { TilawahData.formatDate(it.deadlineDate) },
        calendarDaysRemaining = khatamProgress?.calendarDaysRemaining,
        pendingTargetDays = khatamProgress?.pendingTargetDays,
        pendingEffectiveLabel = khatamProgress?.pendingEffectiveDate?.let(TilawahData::formatDate)
    )

    SettingsScreenContent(
        uiState = uiState,
        userName = userName,
        permissionState = permissionState,
        azanSummary = azanSummary,
        khatamState = khatamState,
        calculationMethod = uiState.calculationMethod,
        nearestMosqueName = nearestMosqueName,
        storageSummary = storageSummary,
        targetDays = targetDays,
        canSaveKhatam = context != null,
        canChangeAzan = onChangeAzan != null,
        onToggleAlarm = onToggleAlarm,
        onTogglePrepAlarm = onTogglePrepAlarm,
        onToggleDnd = onToggleDnd,
        onRefreshLocation = onRefreshLocation,
        onRequestDndPermission = { context?.let(DndHelper::requestDndPermission) },
        onTimeZoneChange = onTimeZoneChange,
        onCalculationMethodChange = onCalculationMethodChange,
        onSaveNearestMosque = { name ->
            context?.let { localContext ->
                storageScope.launch {
                    withContext(Dispatchers.IO) {
                        LocalPrayerPlaceStore.saveMosqueName(localContext, name)
                    }
                    nearestMosqueName = name.trim()
                    storageRefreshKey++
                }
            }
        },
        onClearNotificationHistory = {
            context?.let { localContext ->
                storageScope.launch {
                    withContext(Dispatchers.IO) {
                        LocalStorageStore.clearNotificationHistory(localContext)
                    }
                    storageRefreshKey++
                }
            }
        },
        onClearDzikirWidgetSelection = {
            context?.let { localContext ->
                storageScope.launch {
                    withContext(Dispatchers.IO) {
                        LocalStorageStore.clearDzikirWidgetSelection(localContext)
                        DzikirWidgetReceiver.updateAllWidgets(localContext)
                    }
                    storageRefreshKey++
                }
            }
        },
        onProfileClick = onProfileClick,
        onTargetDaysChange = { targetDays = it },
        onSaveKhatam = {
            context?.let { localContext ->
                storageScope.launch {
                    withContext(Dispatchers.IO) {
                        TilawahData.setTargetDays(localContext, targetDays)
                    }
                    khatamRefreshKey++
                }
            }
        },
        onStartNextKhatam = {
            context?.let { localContext ->
                storageScope.launch {
                    withContext(Dispatchers.IO) {
                        TilawahData.startNextKhatamPlan(localContext, targetDays)
                    }
                    khatamRefreshKey++
                }
            }
        },
        onResetDzikir = onResetDzikir,
        onChangeAzan = { onChangeAzan?.invoke() }
    )
}

/**
 * Stateless Mubin settings surface for production and src/debug previews. No
 * ViewModel, GPS, alarm scheduling, audio playback, or preferences are started
 * from this function.
 */
@Composable
internal fun SettingsScreenContent(
    uiState: UiState,
    userName: String,
    permissionState: SettingsPermissionState,
    azanSummary: SettingsAzanSummary?,
    khatamState: KhatamSettingsUiState,
    calculationMethod: PrayerCalculationMethod,
    nearestMosqueName: String,
    storageSummary: LocalStorageSummary?,
    targetDays: Int,
    canSaveKhatam: Boolean,
    canChangeAzan: Boolean,
    onToggleAlarm: (Boolean) -> Unit,
    onTogglePrepAlarm: (Boolean) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onRefreshLocation: () -> Unit,
    onRequestDndPermission: () -> Unit,
    onTimeZoneChange: (String?) -> Unit,
    onCalculationMethodChange: (PrayerCalculationMethod) -> Unit,
    onSaveNearestMosque: (String) -> Unit,
    onClearNotificationHistory: () -> Unit,
    onClearDzikirWidgetSelection: () -> Unit,
    onProfileClick: () -> Unit,
    onTargetDaysChange: (Int) -> Unit,
    onSaveKhatam: () -> Unit,
    onStartNextKhatam: () -> Unit,
    onResetDzikir: (() -> Unit)?,
    onChangeAzan: () -> Unit
) {
    var showDzikirResetConfirmation by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(SettingsMubinColors.Canvas)
            .verticalScroll(rememberScrollState())
    ) {
        SettingsHeroAndIdentity(
            uiState = uiState,
            userName = userName,
            onProfileClick = onProfileClick
        )

        Column(
            modifier = Modifier.padding(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SettingsSectionHeader(
                    title = "Alarm & Notifikasi",
                    trailing = "Prioritas tinggi"
                )
                AlarmAndNotificationCard(
                    uiState = uiState,
                    onToggleAlarm = onToggleAlarm,
                    onTogglePrepAlarm = onTogglePrepAlarm,
                    onToggleDnd = onToggleDnd
                )
                AndroidPermissionSummaryCard(permissionState = permissionState)
                if (uiState.isDndEnabled && permissionState.dndGranted != true) {
                    DndPermissionCard(onClick = onRequestDndPermission)
                }
                AzanSettingCard(
                    summary = azanSummary,
                    enabled = canChangeAzan,
                    onClick = onChangeAzan
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SettingsSectionHeader(title = "Lokasi & Metode")
                LocationSummaryCard(
                    uiState = uiState,
                    onRefreshLocation = onRefreshLocation
                )
                TimeZoneSettingCard(
                    selectedTimeZoneId = if (uiState.isTimeZoneOverridden) uiState.timeZoneId else null,
                    detectedTimeZoneId = uiState.detectedTimeZoneId,
                    onTimeZoneChange = onTimeZoneChange
                )
                CalculationMethodCard(
                    method = calculationMethod,
                    onMethodChange = onCalculationMethodChange
                )
                NearestMosqueCard(
                    currentName = nearestMosqueName,
                    locationHint = uiState.locationAddress,
                    onSave = onSaveNearestMosque
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SettingsSectionHeader(title = "Bacaan Terarah (Khatam)")
                KhatamTargetCard(
                    state = khatamState,
                    targetDays = targetDays,
                    canSave = canSaveKhatam,
                    onTargetDaysChange = onTargetDaysChange,
                    onSave = onSaveKhatam,
                    onStartNextPlan = onStartNextKhatam
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SettingsSectionHeader(title = "Data")
                DzikirResetCard(
                    enabled = onResetDzikir != null,
                    onClick = { showDzikirResetConfirmation = true }
                )
                LocalStorageCard(
                    summary = storageSummary,
                    onClearNotificationHistory = onClearNotificationHistory,
                    onClearDzikirWidgetSelection = onClearDzikirWidgetSelection
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SettingsSectionHeader(title = "Tentang Aplikasi")
                AboutMubinCard(method = calculationMethod)
                SettingsFooter()
            }
        }
    }

    if (showDzikirResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showDzikirResetConfirmation = false },
            title = {
                Text(
                    text = "Reset Dzikir aktif?",
                    color = SettingsMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Hanya progress Dzikir hari ini dan counter Setelah Sholat pada slot aktif yang akan direset. Riwayat hari sebelumnya tidak dihapus.",
                    color = SettingsMubinColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetDzikir?.invoke()
                        showDzikirResetConfirmation = false
                    },
                    enabled = onResetDzikir != null
                ) {
                    Text(
                        text = "Reset",
                        color = SettingsMubinColors.Red,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDzikirResetConfirmation = false }) {
                    Text(
                        text = "Batal",
                        color = SettingsMubinColors.Hero,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun SettingsHeroAndIdentity(
    uiState: UiState,
    userName: String,
    onProfileClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(SettingsMubinColors.Hero)
        ) {
            // The approved decorative pattern remains confined to the green hero.
            Image(
                painter = painterResource(R.drawable.mubin_ornament_pattern),
                contentDescription = null,
                colorFilter = ColorFilter.tint(SettingsMubinColors.Gold),
                contentScale = ContentScale.Crop,
                alpha = 0.04f,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                Text(
                    text = "PENGATURAN",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Atur aplikasi sesuai kebutuhan ibadahmu",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.76f)
                )
            }
        }

        SettingsIdentityCard(
            uiState = uiState,
            userName = userName,
            onClick = onProfileClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun SettingsIdentityCard(
    uiState: UiState,
    userName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = userName.trim().ifBlank { "Pengguna" }
    val subtitle = settingsIdentitySubtitle(uiState)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("local_profile")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = SettingsMubinColors.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SettingsMubinColors.CardBorder),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(SettingsMubinColors.Hero),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = settingsAvatarInitial(title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = SettingsMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Profil Lokal · $subtitle",
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsMubinColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                modifier = Modifier.size(34.dp),
                color = SettingsMubinColors.GoldSoft,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Buka Profil Lokal",
                        tint = SettingsMubinColors.GoldDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(Locale("id", "ID")),
            style = MaterialTheme.typography.labelSmall,
            color = SettingsMubinColors.GoldDark,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = SettingsMubinColors.TextTertiary
            )
        }
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SettingsMubinColors.Card),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SettingsMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column { content() }
    }
}

@Composable
private fun AlarmAndNotificationCard(
    uiState: UiState,
    onToggleAlarm: (Boolean) -> Unit,
    onTogglePrepAlarm: (Boolean) -> Unit,
    onToggleDnd: (Boolean) -> Unit
) {
    SettingsCard {
        SettingsToggleRow(
            icon = Icons.Default.NotificationsActive,
            title = "Alarm Pengingat Sholat",
            subtitle = "Notifikasi dan suara azan saat waktu sholat",
            checked = uiState.isAlarmEnabled,
            onCheckedChange = onToggleAlarm
        )
        SettingsDivider()
        SettingsToggleRow(
            icon = Icons.Default.AccessTime,
            title = "Alarm Bangunkan (20 menit sebelum)",
            subtitle = "Notifikasi 20 menit sebelum adzan",
            checked = uiState.isPrepAlarmEnabled,
            onCheckedChange = onTogglePrepAlarm
        )
        SettingsDivider()
        SettingsToggleRow(
            icon = Icons.Default.Vibration,
            title = "Mode Fokus saat Sholat",
            subtitle = "DND otomatis saat adzan selama 30 menit",
            checked = uiState.isDndEnabled,
            onCheckedChange = onToggleDnd
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconTile(icon = icon)
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = SettingsMubinColors.Hero,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SettingsMubinColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SettingsMubinColors.Hero,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD9DDD8)
            )
        )
    }
}

@Composable
private fun AndroidPermissionSummaryCard(permissionState: SettingsPermissionState) {
    SettingsCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = SettingsMubinColors.TileText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Status Perizinan Android",
                    style = MaterialTheme.typography.labelMedium,
                    color = SettingsMubinColors.Hero,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PermissionStatusChip(
                    label = permissionLabel("Notifikasi", permissionState.notificationsGranted),
                    isGranted = permissionState.notificationsGranted,
                    modifier = Modifier.weight(1f)
                )
                PermissionStatusChip(
                    label = permissionLabel("Alarm tepat", permissionState.exactAlarmGranted),
                    isGranted = permissionState.exactAlarmGranted,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            PermissionStatusChip(
                label = permissionLabel("Izin DND", permissionState.dndGranted),
                isGranted = permissionState.dndGranted
            )
        }
    }
}

@Composable
private fun PermissionStatusChip(
    label: String,
    isGranted: Boolean?,
    modifier: Modifier = Modifier
) {
    val colors = when (isGranted) {
        true -> Triple(SettingsMubinColors.Tile, SettingsMubinColors.TileBorder, SettingsMubinColors.TileText)
        false -> Triple(SettingsMubinColors.WarningSoft, SettingsMubinColors.Gold.copy(alpha = 0.45f), SettingsMubinColors.Warning)
        null -> Triple(SettingsMubinColors.SurfaceSoft, SettingsMubinColors.CardBorder, SettingsMubinColors.TextSecondary)
    }
    Surface(
        modifier = modifier,
        color = colors.first,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colors.second)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isGranted == true) Icons.Default.Check else Icons.Default.Info,
                contentDescription = null,
                tint = colors.third,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.third,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DndPermissionCard(onClick: () -> Unit) {
    SettingsCard(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        SettingsNavigationRow(
            icon = Icons.Default.Security,
            title = "Izin DND belum diberikan",
            subtitle = "Tap untuk membuka pengaturan sistem",
            accent = SettingsMubinColors.Warning,
            showChevron = true
        )
    }
}

@Composable
private fun AzanSettingCard(
    summary: SettingsAzanSummary?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val subtitle = summary?.let { "${it.name} · ${it.description}" }
        ?: "Pilih suara azan bawaan yang tersimpan di perangkat"
    SettingsCard(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        SettingsNavigationRow(
            icon = Icons.Default.PlayArrow,
            title = "Suara Azan",
            subtitle = subtitle,
            accent = if (summary == null) SettingsMubinColors.TextTertiary else SettingsMubinColors.GoldDark,
            showChevron = true
        )
    }
}

@Composable
private fun LocationSummaryCard(
    uiState: UiState,
    onRefreshLocation: () -> Unit
) {
    val coordinateValue = formatCoordinates(uiState.latitude, uiState.longitude)
    val accuracyValue = uiState.locationAccuracyMeters?.let { "Akurasi ±${it.toInt()} meter" }
        ?: if (uiState.isLocationAvailable) "Akurasi belum tersedia" else "Lokasi belum tersedia"

    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIconTile(icon = Icons.Default.LocationOn)
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lokasi Saat Ini",
                    style = MaterialTheme.typography.titleSmall,
                    color = SettingsMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = uiState.locationAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsMubinColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            RefreshLocationButton(
                isLoading = uiState.isLoading,
                onClick = onRefreshLocation
            )
        }
        SettingsDivider()
        SettingsNavigationRow(
            icon = Icons.Default.MyLocation,
            title = "Koordinat",
            subtitle = if (coordinateValue == null) accuracyValue else "$coordinateValue · $accuracyValue",
            accent = SettingsMubinColors.TileText,
            showChevron = false
        )
        SettingsDivider()
        SettingsNavigationRow(
            icon = Icons.Default.AccessTime,
            title = "Terakhir diperbarui",
            subtitle = formatLocationUpdatedAt(uiState.locationUpdatedAtMillis, uiState.timeZoneId),
            accent = SettingsMubinColors.TileText,
            showChevron = false
        )
    }
}

@Composable
private fun RefreshLocationButton(
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !isLoading, onClick = onClick),
        color = if (isLoading) SettingsMubinColors.SurfaceSoft else SettingsMubinColors.Card,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (isLoading) SettingsMubinColors.CardBorder else SettingsMubinColors.HeroMuted
        )
    ) {
        Text(
            text = if (isLoading) "Memuat" else "Perbarui",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (isLoading) SettingsMubinColors.TextTertiary else SettingsMubinColors.Hero,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TimeZoneSettingCard(
    selectedTimeZoneId: String?,
    detectedTimeZoneId: String,
    onTimeZoneChange: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectionLabel = selectedTimeZoneId?.let(PrayerTimeZoneResolver::label)
        ?: "Otomatis · ${PrayerTimeZoneResolver.label(detectedTimeZoneId)}"

    Box(modifier = Modifier.fillMaxWidth()) {
        SettingsCard(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable { expanded = true }
        ) {
            SettingsNavigationRow(
                icon = Icons.Default.AccessTime,
                title = "Zona Waktu",
                subtitle = selectionLabel,
                accent = SettingsMubinColors.TileText,
                showChevron = true
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Otomatis · ${PrayerTimeZoneResolver.label(detectedTimeZoneId)}") },
                onClick = {
                    onTimeZoneChange(null)
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("WIB · Asia/Jakarta") },
                onClick = {
                    onTimeZoneChange(PrayerTimeZoneResolver.WIB)
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("WITA · Asia/Makassar") },
                onClick = {
                    onTimeZoneChange(PrayerTimeZoneResolver.WITA)
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("WIT · Asia/Jayapura") },
                onClick = {
                    onTimeZoneChange(PrayerTimeZoneResolver.WIT)
                    expanded = false
                }
            )
        }
    }
}

@Composable
private fun CalculationMethodCard(
    method: PrayerCalculationMethod,
    onMethodChange: (PrayerCalculationMethod) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calculation_method")
                .clip(RoundedCornerShape(24.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SettingsMubinColors.Card),
            border = BorderStroke(1.dp, SettingsMubinColors.CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsIconTile(
                        icon = Icons.Default.Tune,
                        modifier = Modifier.size(28.dp),
                        iconSize = 16.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Metode Perhitungan",
                            style = MaterialTheme.typography.labelMedium,
                            color = SettingsMubinColors.Hero,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = method.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = SettingsMubinColors.TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Pilih metode perhitungan salat",
                        tint = SettingsMubinColors.TextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(11.dp))
                Text(
                    text = method.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsMubinColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(9.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalculationMetric(
                        label = "FAJR",
                        value = "Sudut ${-method.fajrAltitude}°",
                        modifier = Modifier.weight(1f)
                    )
                    CalculationMetric(
                        label = "ISYA",
                        value = "Sudut ${-method.ishaAltitude}°",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            PrayerCalculationMethod.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(option.displayName, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = option.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = SettingsMubinColors.TextSecondary
                            )
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (option == method) Icons.Default.Check else Icons.Default.Tune,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        onMethodChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CalculationMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SettingsMubinColors.SurfaceSoft,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, SettingsMubinColors.CardBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SettingsMubinColors.TextTertiary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = SettingsMubinColors.Hero,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NearestMosqueCard(
    currentName: String,
    locationHint: String,
    onSave: (String) -> Unit
) {
    var draftName by remember(currentName) { mutableStateOf(currentName) }
    val fallbackLabel = locationHint
        .takeIf { it.isNotBlank() && it != "Mendeteksi lokasi..." }
        ?.let { "Jika dikosongkan, detail notifikasi akan menampilkan sekitar $it." }
        ?: "Isi nama masjid agar detail notifikasi tidak perlu mengira lokasi."

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SettingsMubinColors.Card),
        border = BorderStroke(1.dp, SettingsMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsIconTile(
                    icon = Icons.Default.LocationOn,
                    modifier = Modifier.size(32.dp),
                    iconSize = 17.dp
                )
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Masjid Terdekat (Lokal)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SettingsMubinColors.Hero,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Dipakai pada detail notifikasi salat",
                        style = MaterialTheme.typography.labelSmall,
                        color = SettingsMubinColors.TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = draftName,
                onValueChange = { draftName = it.take(96) },
                label = { Text("Nama masjid terdekat") },
                placeholder = { Text("Contoh: Masjid Al-Ikhlas") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nearest_mosque_name"),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SettingsMubinColors.Hero,
                    unfocusedBorderColor = SettingsMubinColors.TileBorder,
                    cursorColor = SettingsMubinColors.GoldDark
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = fallbackLabel,
                style = MaterialTheme.typography.labelSmall,
                color = SettingsMubinColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("save_nearest_mosque")
                    .clip(RoundedCornerShape(11.dp))
                    .clickable { onSave(draftName) },
                color = SettingsMubinColors.Hero,
                shape = RoundedCornerShape(11.dp)
            ) {
                Text(
                    text = if (draftName.trim().isBlank()) "Gunakan area lokasi" else "Simpan nama masjid",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun KhatamTargetCard(
    state: KhatamSettingsUiState,
    targetDays: Int,
    canSave: Boolean,
    onTargetDaysChange: (Int) -> Unit,
    onSave: () -> Unit,
    onStartNextPlan: () -> Unit
) {
    val completion = state.completionPercent?.coerceIn(0f, 100f)
    var customTargetText by remember(targetDays) { mutableStateOf(targetDays.toString()) }
    val customTargetDays = customTargetText.toIntOrNull()
    val isCustomTargetValid = customTargetDays?.let { it in 1..3650 } == true
    val remainingForNextPlan = if (state.isPlanComplete) {
        TilawahData.TOTAL_QURAN_VERSES
    } else {
        state.versesRemaining ?: TilawahData.TOTAL_QURAN_VERSES
    }
    val estimatedVersesPerDay = TilawahData.calculateDailyQuota(remainingForNextPlan, targetDays)
    val activeVersesPerDay = state.activeDailyQuota ?: TilawahData.calculateDailyQuota(
        state.versesRemaining ?: TilawahData.TOTAL_QURAN_VERSES,
        state.calendarDaysRemaining ?: state.activeTargetDays
    )
    val hasSameScheduledTarget = state.pendingTargetDays == targetDays
    val shouldCancelScheduledTarget = state.pendingTargetDays != null && targetDays == state.activeTargetDays
    val canSaveSelection = if (state.isPlanComplete) {
        canSave && isCustomTargetValid
    } else {
        canSave && isCustomTargetValid && !hasSameScheduledTarget &&
            (targetDays != state.activeTargetDays || state.pendingTargetDays != null)
    }
    val saveLabel = when {
        state.isPlanComplete -> "Mulai rencana baru"
        hasSameScheduledTarget -> "Target sudah terjadwal"
        shouldCancelScheduledTarget -> "Batalkan perubahan terjadwal"
        targetDays == state.activeTargetDays -> "Target aktif saat ini"
        else -> "Simpan target untuk besok"
    }

    SettingsCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Target Khatam",
                        style = MaterialTheme.typography.titleSmall,
                        color = SettingsMubinColors.Hero,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Rencana aktif: ${state.activeTargetDays} hari · $activeVersesPerDay ayat per hari",
                        style = MaterialTheme.typography.bodySmall,
                        color = SettingsMubinColors.TextSecondary
                    )
                }
                if (completion != null) {
                    Surface(
                        color = SettingsMubinColors.GoldSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SettingsMubinColors.Gold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${completion.toInt()}% selesai",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = SettingsMubinColors.GoldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (completion != null) {
                Spacer(modifier = Modifier.height(11.dp))
                LinearProgressIndicator(
                    progress = { completion / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(7.dp)),
                    color = SettingsMubinColors.GoldDark,
                    trackColor = SettingsMubinColors.CardDivider
                )
                Spacer(modifier = Modifier.height(6.dp))
                val progressLabel = buildString {
                    state.versesRead?.let { append("${formatInteger(it)} ayat dibaca") }
                    state.versesRemaining?.let {
                        if (isNotEmpty()) append(" · ")
                        append("${formatInteger(it)} tersisa")
                    }
                }.ifBlank { "Progress lokal tersimpan di perangkat" }
                Text(
                    text = progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsMubinColors.TextSecondary
                )
                if (state.isPlanComplete) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Alhamdulillah, khatam ini sudah tercatat. Pilih durasi lalu mulai rencana baru tanpa menghapus total maupun streak lokal.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SettingsMubinColors.GoldDark,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 17.sp
                    )
                }
            }

            if (state.deadlineLabel != null) {
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                    text = "Deadline aktif: ${state.deadlineLabel}" +
                        state.calendarDaysRemaining?.let { " · $it hari tersisa" }.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsMubinColors.TextTertiary
                )
            }
            if (state.pendingTargetDays != null && state.pendingEffectiveLabel != null) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Target ${state.pendingTargetDays} hari dijadwalkan mulai ${state.pendingEffectiveLabel}.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsMubinColors.GoldDark,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "RENCANA BERIKUTNYA · $targetDays HARI · ±$estimatedVersesPerDay AYAT/HARI",
                style = MaterialTheme.typography.labelSmall,
                color = SettingsMubinColors.TextTertiary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KhatamPresetButton(
                    label = "30 hari",
                    selected = targetDays == 30,
                    modifier = Modifier.weight(1f),
                    onClick = { onTargetDaysChange(30) }
                )
                KhatamPresetButton(
                    label = "6 bulan",
                    selected = targetDays == 180,
                    modifier = Modifier.weight(1f),
                    onClick = { onTargetDaysChange(180) }
                )
                KhatamPresetButton(
                    label = "1 tahun",
                    selected = targetDays == 365,
                    modifier = Modifier.weight(1f),
                    onClick = { onTargetDaysChange(365) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = customTargetText,
                onValueChange = { input ->
                    customTargetText = input
                    input.toIntOrNull()?.takeIf { it in 1..3650 }?.let(onTargetDaysChange)
                },
                label = { Text("Durasi target berikutnya (hari)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SettingsMubinColors.Hero,
                    unfocusedBorderColor = SettingsMubinColors.TileBorder,
                    cursorColor = SettingsMubinColors.GoldDark
                )
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = if (state.isPlanComplete) {
                    "Durasi ini akan dipakai untuk rencana khatam baru yang dimulai sekarang. Total khatam dan streak lokal tetap tersimpan."
                } else {
                    "Pilihan baru berlaku pada hari lokal berikutnya; deadline aktif hari ini tidak berubah."
                },
                style = MaterialTheme.typography.labelSmall,
                color = SettingsMubinColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        enabled = canSaveSelection,
                        onClick = if (state.isPlanComplete) onStartNextPlan else onSave
                    ),
                color = if (canSaveSelection) SettingsMubinColors.Hero else SettingsMubinColors.TextTertiary,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = saveLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun KhatamPresetButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (selected) SettingsMubinColors.Gold else SettingsMubinColors.Card,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (selected) SettingsMubinColors.Gold else SettingsMubinColors.TileBorder
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(vertical = 9.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) SettingsMubinColors.Hero else SettingsMubinColors.TextSecondary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DzikirResetCard(
    enabled: Boolean,
    onClick: () -> Unit
) {
    SettingsCard {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                color = SettingsMubinColors.RedSoft,
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = SettingsMubinColors.Red,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Reset Progress Dzikir",
                    style = MaterialTheme.typography.titleSmall,
                    color = SettingsMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Reset Dzikir hari ini dan slot Setelah Sholat aktif saja",
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsMubinColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(enabled = enabled, onClick = onClick),
                color = SettingsMubinColors.SurfaceSoft,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, SettingsMubinColors.CardBorder)
            ) {
                Text(
                    text = "Reset",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) SettingsMubinColors.Red else SettingsMubinColors.TextTertiary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LocalStorageCard(
    summary: LocalStorageSummary?,
    onClearNotificationHistory: () -> Unit,
    onClearDzikirWidgetSelection: () -> Unit
) {
    var confirmNotifications by remember { mutableStateOf(false) }
    var confirmWidgetSelection by remember { mutableStateOf(false) }
    val notificationCount = summary?.notificationCount ?: 0
    val widgetCount = summary?.dzikirWidgetCount ?: 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SettingsMubinColors.Card),
        border = BorderStroke(1.dp, SettingsMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingsIconTile(icon = Icons.Default.Security)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manajemen Penyimpanan Lokal",
                        style = MaterialTheme.typography.titleSmall,
                        color = SettingsMubinColors.Hero,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = summary?.let {
                            "${formatLocalStorageBytes(it.preferenceBytes)} preferensi · ${it.notificationCount} riwayat"
                        } ?: "Menghitung data perangkat…",
                        style = MaterialTheme.typography.bodySmall,
                        color = SettingsMubinColors.TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(11.dp))
            Text(
                text = "Pilihan dan riwayat tetap di perangkat. Hanya dua data non-ibadah di bawah yang dapat dibersihkan secara terpisah.",
                style = MaterialTheme.typography.labelSmall,
                color = SettingsMubinColors.TextSecondary,
                lineHeight = 17.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StorageActionButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.DeleteOutline,
                    label = if (notificationCount == 0) "Riwayat kosong" else "Hapus riwayat",
                    enabled = notificationCount > 0,
                    onClick = { confirmNotifications = true }
                )
                StorageActionButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.MenuBook,
                    label = if (widgetCount == 0) "Widget kosong" else "Kosongkan Widget",
                    enabled = widgetCount > 0,
                    onClick = { confirmWidgetSelection = true }
                )
            }
        }
    }

    if (confirmNotifications) {
        AlertDialog(
            onDismissRequest = { confirmNotifications = false },
            title = { Text("Hapus riwayat notifikasi?") },
            text = {
                Text("Catatan notifikasi lokal akan dihapus. Pengaturan alarm dan catatan ibadah tidak berubah.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearNotificationHistory()
                        confirmNotifications = false
                    }
                ) { Text("Hapus", color = SettingsMubinColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmNotifications = false }) {
                    Text("Batal", color = SettingsMubinColors.Hero)
                }
            }
        )
    }
    if (confirmWidgetSelection) {
        AlertDialog(
            onDismissRequest = { confirmWidgetSelection = false },
            title = { Text("Kosongkan pilihan Widget?") },
            text = {
                Text("Daftar Zikir pada Widget akan dikosongkan. Progress Dzikir harian tidak dihapus.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearDzikirWidgetSelection()
                        confirmWidgetSelection = false
                    }
                ) { Text("Kosongkan", color = SettingsMubinColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWidgetSelection = false }) {
                    Text("Batal", color = SettingsMubinColors.Hero)
                }
            }
        )
    }
}

@Composable
private fun StorageActionButton(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        color = if (enabled) SettingsMubinColors.SurfaceSoft else SettingsMubinColors.CardDivider,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SettingsMubinColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) SettingsMubinColors.Hero else SettingsMubinColors.TextTertiary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) SettingsMubinColors.Hero else SettingsMubinColors.TextTertiary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AboutMubinCard(method: PrayerCalculationMethod) {
    SettingsCard {
        SettingsNavigationRow(
            icon = Icons.Default.Info,
            title = "Versi",
            subtitle = "Versi aplikasi yang terpasang",
            accent = SettingsMubinColors.TileText,
            showChevron = false,
            trailingText = "v2.0.0"
        )
        SettingsDivider()
        SettingsNavigationRow(
            icon = Icons.Default.Security,
            title = "Penyimpanan Lokal",
            subtitle = "Pilihan dan progress ibadah tersimpan di perangkat Anda.",
            accent = SettingsMubinColors.TileText,
            showChevron = false
        )
        SettingsDivider()
        SettingsNavigationRow(
            icon = Icons.Default.MenuBook,
            title = "Sumber Waktu",
            subtitle = "${method.displayName} · perhitungan astronomis lokal",
            accent = SettingsMubinColors.TileText,
            showChevron = false,
            trailingText = method.displayName
        )
        SettingsDivider()
        SettingsNavigationRow(
            icon = Icons.Default.Tune,
            title = "Fitur",
            subtitle = "Sholat, Tilawah, Dzikir, Doa, Mushaf, Puasa, dan DND Fokus",
            accent = SettingsMubinColors.TileText,
            showChevron = false
        )
    }
}

@Composable
private fun SettingsFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "MUBIN · SholatApp · v2.0.0",
            style = MaterialTheme.typography.labelSmall,
            color = SettingsMubinColors.TextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Pengaturan tersimpan di perangkat",
            style = MaterialTheme.typography.labelSmall,
            color = SettingsMubinColors.TextTertiary
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    showChevron: Boolean,
    trailingText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconTile(icon = icon, tint = accent)
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = SettingsMubinColors.Hero,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accent.takeIf { it == SettingsMubinColors.GoldDark } ?: SettingsMubinColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingText != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = SettingsMubinColors.SurfaceSoft,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = trailingText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = SettingsMubinColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        } else if (showChevron) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = SettingsMubinColors.TextTertiary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SettingsIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = SettingsMubinColors.TileText,
    iconSize: androidx.compose.ui.unit.Dp = 19.dp
) {
    Surface(
        modifier = modifier.size(36.dp),
        color = SettingsMubinColors.Tile,
        shape = RoundedCornerShape(10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SettingsMubinColors.CardDivider)
    )
}

internal fun settingsAvatarInitial(name: String): String =
    name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"

internal fun settingsIdentitySubtitle(uiState: UiState): String = when {
    uiState.isLocationAvailable && uiState.locationAddress.isNotBlank() ->
        "${uiState.locationAddress} · ${uiState.calculationMethod.displayName}"
    uiState.isLoading -> "Lokasi sedang diperbarui · ${uiState.calculationMethod.displayName}"
    else -> "Lokasi belum tersedia · ${uiState.calculationMethod.displayName}"
}

internal fun formatCoordinates(latitude: Double, longitude: Double): String? =
    if (latitude != 0.0 || longitude != 0.0) {
        String.format(Locale.US, "%.4f, %.4f", latitude, longitude)
    } else {
        null
    }

internal fun settingsPermissionState(context: Context?): SettingsPermissionState {
    if (context == null) {
        return SettingsPermissionState(
            notificationsGranted = null,
            exactAlarmGranted = null,
            dndGranted = null
        )
    }

    val appNotificationsEnabled = (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
        ?.areNotificationsEnabled() == true
    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        appNotificationsEnabled &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
        appNotificationsEnabled
    }
    val exactAlarmGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
    } else {
        true
    }
    return SettingsPermissionState(
        notificationsGranted = notificationsGranted,
        exactAlarmGranted = exactAlarmGranted,
        dndGranted = DndHelper.hasDndPermission(context)
    )
}

private fun permissionLabel(label: String, granted: Boolean?): String = when (granted) {
    true -> "$label diizinkan"
    false -> "$label perlu izin"
    null -> "$label belum diperiksa"
}

internal fun formatLocationUpdatedAt(updatedAtMillis: Long, timeZoneId: String): String {
    if (updatedAtMillis <= 0L) return "Belum tersedia"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
    }.format(Date(updatedAtMillis))
}

private fun formatInteger(value: Int): String =
    NumberFormat.getIntegerInstance(Locale("id", "ID")).format(value)
