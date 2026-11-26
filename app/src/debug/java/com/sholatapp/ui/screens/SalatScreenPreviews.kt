package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.SholatAppTheme
import com.sholatapp.viewmodel.UiState

private const val SALAT_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"
private const val SALAT_PREVIEW_ZONE = "Asia/Jakarta"

private val salatPreviewSchedule = PrayerSchedule(
    date = "6/10/2026",
    locationName = "Kec. Sukajadi, Bandung",
    latitude = -6.8902,
    longitude = 107.5955,
    timeZoneId = SALAT_PREVIEW_ZONE,
    fajr = PrayerInfo("Subuh", PrayerInfo.FAJR, 4, 24),
    sunrise = PrayerInfo("Syuruq", PrayerInfo.SUNRISE, 5, 42),
    dhuhr = PrayerInfo("Dzuhur", PrayerInfo.DHUHR, 11, 44),
    asr = PrayerInfo("Ashar", PrayerInfo.ASR, 14, 54),
    maghrib = PrayerInfo("Maghrib", PrayerInfo.MAGHRIB, 17, 50),
    isha = PrayerInfo("Isya", PrayerInfo.ISHA, 18, 58)
)

/** Debug-only fixture for the deep-forest Salat surface and seven-day strip. */
@Preview(
    name = "Salat · jadwal satu minggu",
    showBackground = true,
    showSystemUi = true,
    device = SALAT_PREVIEW_DEVICE
)
@Composable
fun SalatScreenPreviewJadwalSatuMinggu() {
    SholatAppTheme {
        SalatScreenContent(
            uiState = UiState(
                isLoading = false,
                locationAddress = "Kec. Sukajadi, Bandung",
                latitude = -6.8902,
                longitude = 107.5955,
                isLocationAvailable = true,
                prayerSchedule = salatPreviewSchedule,
                countdownSeconds = 5_640,
                currentTimeStr = "16:14",
                timeZoneId = SALAT_PREVIEW_ZONE,
                detectedTimeZoneId = SALAT_PREVIEW_ZONE
            ),
            onRefreshLocation = {}
        )
    }
}

/** Debug-only recovery state; no GPS or ViewModel is started by this preview. */
@Preview(
    name = "Salat · lokasi perlu diperbarui",
    showBackground = true,
    showSystemUi = true,
    device = SALAT_PREVIEW_DEVICE
)
@Composable
fun SalatScreenPreviewLokasiBelumTersedia() {
    SholatAppTheme {
        SalatScreenContent(
            uiState = UiState(
                isLoading = false,
                locationAddress = "Lokasi belum tersedia",
                isLocationAvailable = false,
                errorMessage = "Izinkan lokasi untuk menghitung jadwal salat wilayah Anda."
            ),
            onRefreshLocation = {}
        )
    }
}
