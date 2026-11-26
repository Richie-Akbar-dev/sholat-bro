package com.sholatapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.ui.theme.SholatAppTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val MUTABAAH_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"

/**
 * Android Studio-only fixtures. These call stateless screen surfaces with
 * in-memory data; previews never start a ViewModel, preferences, GPS, compass
 * sensor, alarm, audio player, notification API, or production service.
 */
@Preview(
    name = "Kiblat · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = MUTABAAH_PREVIEW_DEVICE
)
@Composable
fun KiblatScreenPreviewCalmPremium() {
    val latitude = -7.2575
    val longitude = 112.7521
    SholatAppTheme {
        KiblatScreenContent(
            data = KiblatDisplayData(
                latitude = latitude,
                longitude = longitude,
                locationName = "Contoh lokasi",
                qiblaBearing = PrayerCalculator.calculateQiblaDirection(latitude, longitude),
                distanceKm = calculateDistanceToMecca(latitude, longitude),
                azimuth = 18f
            ),
            isLocationAvailable = true,
            compassUiState = KiblatCompassUiState(
                isAvailable = true,
                needsCalibration = false,
                statusLabel = "Siap",
                statusDescription = "Fixture pratinjau"
            ),
            isLoadingLocation = false,
            onRefreshLocation = {},
            onBack = {}
        )
    }
}

@Preview(
    name = "Mutaba’ah · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = MUTABAAH_PREVIEW_DEVICE
)
@Composable
fun MutabaahChecklistPreviewCalmPremium() {
    val fixture = MutabaahChecklistUiState(
        completionPercent = 25,
        completedCount = 2,
        totalCount = 8,
        streak = 1,
        items = listOf(
            MutabaahChecklistItemUi(
                id = "preview_subuh",
                title = "Sholat Subuh",
                categoryLabel = "Sholat Fardhu",
                isSunnah = false,
                isCompleted = true,
                isSynchronized = true
            ),
            MutabaahChecklistItemUi(
                id = "preview_dzuhur",
                title = "Sholat Dzuhur",
                categoryLabel = "Sholat Fardhu",
                isSunnah = false,
                isCompleted = false,
                isSynchronized = true
            ),
            MutabaahChecklistItemUi(
                id = "preview_dhuha",
                title = "Sholat Dhuha",
                categoryLabel = "Sholat Sunnah",
                isSunnah = true,
                isCompleted = true,
                isSynchronized = false
            ),
            MutabaahChecklistItemUi(
                id = "preview_tadabbur",
                title = "Tadabbur Al-Qur'an (1 ayah)",
                categoryLabel = "Al-Qur'an",
                isSunnah = false,
                isCompleted = false,
                isSynchronized = false
            )
        )
    )
    SholatAppTheme {
        MutabaahPreviewFrame(selectedTab = IbadahTab.MUTABAAH) {
            MutabaahChecklistContent(state = fixture, onToggleItem = {})
        }
    }
}

@Preview(
    name = "Statistik Mutaba’ah · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = MUTABAAH_PREVIEW_DEVICE
)
@Composable
fun MutabaahStatsPreviewCalmPremium() {
    val fixture = previewHeatmapFixture()
    SholatAppTheme {
        MutabaahPreviewFrame(selectedTab = IbadahTab.STATS) {
            StatsScreenContent(
                state = WorshipStatsUiState(
                    heatmapData = fixture,
                    totalRequired = 8,
                    activeDays = fixture.count { it.second > 0 },
                    completeDays = fixture.count { it.second >= 8 }
                )
            )
        }
    }
}

@Composable
private fun MutabaahPreviewFrame(
    selectedTab: IbadahTab,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MutabaahMubinColors.Canvas)
    ) {
        IbadahHero(onBack = {})
        IbadahTabs(selectedTab = selectedTab, onSelect = {})
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

private fun previewHeatmapFixture(): List<Pair<String, Int>> {
    val formatter = SimpleDateFormat("yyyyMMdd", Locale.US)
    return List(91) { index ->
        val calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -(90 - index)) }
        val completed = when {
            index % 11 == 0 -> 8
            index % 5 == 0 -> 6
            index % 3 == 0 -> 3
            index % 2 == 0 -> 1
            else -> 0
        }
        formatter.format(calendar.time) to completed
    }
}
