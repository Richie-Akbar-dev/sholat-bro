package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.SholatAppTheme
import com.sholatapp.viewmodel.UiState
import java.util.Calendar
import java.util.TimeZone

private const val PUASA_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"

private val puasaPreviewTimeZone = TimeZone.getTimeZone("Asia/Jakarta")

/**
 * Fixed, in-memory fixture for visual review only. It deliberately does not
 * instantiate the production ViewModel, preferences, GPS, alarms, audio, or
 * any other service. Prayer times and marked dates are sample preview state,
 * not displayed as production religious data.
 */
private val puasaPreviewSchedule = PrayerSchedule(
    date = "15/9/2026",
    locationName = "Surabaya",
    latitude = -7.2575,
    longitude = 112.7521,
    timeZoneId = puasaPreviewTimeZone.id,
    fajr = previewPrayer("Subuh", PrayerInfo.FAJR, 4, 41),
    sunrise = previewPrayer("Syuruq", PrayerInfo.SUNRISE, 5, 52),
    dhuhr = previewPrayer("Dzuhur", PrayerInfo.DHUHR, 11, 25),
    asr = previewPrayer("Ashar", PrayerInfo.ASR, 14, 41),
    maghrib = previewPrayer("Maghrib", PrayerInfo.MAGHRIB, 17, 52),
    isha = previewPrayer("Isya", PrayerInfo.ISHA, 19, 2)
)

private val puasaPreviewNowMillis = Calendar.getInstance(puasaPreviewTimeZone).apply {
    clear()
    set(2026, Calendar.SEPTEMBER, 15, 13, 39, 13)
}.timeInMillis

private val puasaPreviewFastedDates = setOf(
    "20260901", "20260903", "20260904", "20260906", "20260907", "20260908",
    "20260909", "20260910", "20260911", "20260912", "20260913", "20260914"
)

@Preview(
    name = "Puasa · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = PUASA_PREVIEW_DEVICE
)
@Composable
fun PuasaScreenPreviewCalmPremium() {
    SholatAppTheme {
        PuasaScreenContent(
            uiState = UiState(
                isLoading = false,
                locationAddress = "Surabaya",
                isLocationAvailable = true,
                prayerSchedule = puasaPreviewSchedule,
                timeZoneId = puasaPreviewTimeZone.id
            ),
            allFastedDates = puasaPreviewFastedDates,
            nowMillis = puasaPreviewNowMillis,
            onToggleFastingToday = {},
            onRefreshLocation = {},
            onDoaClick = {}
        )
    }
}

private fun previewPrayer(name: String, key: String, hour: Int, minute: Int): PrayerInfo =
    PrayerInfo(name = name, nameKey = key, hour = hour, minute = minute)
