package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.SholatAppTheme
import com.sholatapp.viewmodel.UiState

private const val PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"
private const val PREVIEW_TIME_ZONE = "Asia/Jakarta"

private val homePreviewSchedule = PrayerSchedule(
    date = "20261029",
    locationName = "Surabaya, Jawa Timur",
    latitude = -7.2575,
    longitude = 112.7521,
    fajr = PrayerInfo("Subuh", PrayerInfo.FAJR, 4, 8),
    sunrise = PrayerInfo("Syuruq", PrayerInfo.SUNRISE, 5, 24),
    dhuhr = PrayerInfo("Dzuhur", PrayerInfo.DHUHR, 11, 28),
    asr = PrayerInfo("Ashar", PrayerInfo.ASR, 14, 45),
    maghrib = PrayerInfo("Maghrib", PrayerInfo.MAGHRIB, 17, 27),
    isha = PrayerInfo("Isya", PrayerInfo.ISHA, 18, 37),
    timeZoneId = PREVIEW_TIME_ZONE
)

private val homeReadyPreviewState = UiState(
    isLoading = false,
    locationAddress = "Surabaya, Jawa Timur",
    latitude = -7.2575,
    longitude = 112.7521,
    isLocationAvailable = true,
    prayerSchedule = homePreviewSchedule,
    countdownSeconds = 5_115,
    checkedPrayers = setOf(PrayerInfo.FAJR),
    currentTimeStr = "15:03",
    timeZoneId = PREVIEW_TIME_ZONE,
    detectedTimeZoneId = PREVIEW_TIME_ZONE,
    locationAccuracyMeters = 8f
)

/**
 * Android Studio-only visual fixture. This source is in src/debug and is not
 * compiled into the release APK. It supplies no GPS, alarm, sensor, or audio.
 */
@Preview(
    name = "Beranda · jadwal tersedia",
    showBackground = true,
    showSystemUi = true,
    device = PREVIEW_DEVICE
)
@Composable
fun HomeScreenPreviewJadwalTersedia() {
    SholatAppTheme {
        HomeScreenContent(
            uiState = homeReadyPreviewState,
            mutabaahCompletionPercent = 64,
            userName = "Akbar",
            onRefreshLocation = {},
            onKiblatClick = {},
            onDzikirClick = {},
            onMutabaahClick = {},
            onNotificationClick = {},
            onSettingsClick = {},
            onSalatClick = {},
            onMushafClick = {},
            onCheckPrayer = {},
            onUncheckPrayer = {}
        )
    }
}

@Preview(
    name = "Beranda · lokasi perlu diperbarui",
    showBackground = true,
    showSystemUi = true,
    device = PREVIEW_DEVICE
)
@Composable
fun HomeScreenPreviewLokasiBelumTersedia() {
    SholatAppTheme {
        HomeScreenContent(
            uiState = UiState(
                isLoading = false,
                locationAddress = "Lokasi belum tersedia",
                isLocationAvailable = false,
                errorMessage = "Izinkan lokasi atau perbarui lokasi untuk menampilkan jadwal salat."
            ),
            userName = "Akbar",
            onRefreshLocation = {},
            onKiblatClick = {},
            onDzikirClick = {},
            onMutabaahClick = {},
            onNotificationClick = {},
            onSettingsClick = {},
            onSalatClick = {},
            onMushafClick = {},
            onCheckPrayer = {},
            onUncheckPrayer = {}
        )
    }
}
