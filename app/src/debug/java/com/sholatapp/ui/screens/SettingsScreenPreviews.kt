package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.calculation.PrayerCalculationMethod
import com.sholatapp.data.LocalStorageSummary
import com.sholatapp.ui.theme.SholatAppTheme
import com.sholatapp.viewmodel.UiState

private const val SETTINGS_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"
private const val SETTINGS_PREVIEW_UPDATED_AT = 1_791_278_920_000L

private val settingsPreviewUiState = UiState(
    isLoading = false,
    locationAddress = "Surabaya, Jawa Timur",
    latitude = -7.2575,
    longitude = 112.7521,
    isLocationAvailable = true,
    isAlarmEnabled = true,
    isPrepAlarmEnabled = true,
    isDndEnabled = false,
    timeZoneId = "Asia/Jakarta",
    detectedTimeZoneId = "Asia/Jakarta",
    locationUpdatedAtMillis = SETTINGS_PREVIEW_UPDATED_AT,
    locationAccuracyMeters = 8f
)

/**
 * Android Studio-only Settings fixture. It calls the stateless surface with
 * in-memory data and deliberately starts no preferences, ViewModel, GPS,
 * sensor, alarm, audio player, notification API, or production service.
 */
@Preview(
    name = "Pengaturan · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = SETTINGS_PREVIEW_DEVICE
)
@Composable
fun SettingsScreenPreviewCalmPremium() {
    SholatAppTheme {
        SettingsScreenContent(
            uiState = settingsPreviewUiState,
            userName = "Akbar",
            permissionState = SettingsPermissionState(
                notificationsGranted = true,
                exactAlarmGranted = true,
                dndGranted = false
            ),
            azanSummary = SettingsAzanSummary(
                name = "Mishary Alafasy",
                description = "Adzan oleh Mishary Rashid Alafasy"
            ),
            khatamState = KhatamSettingsUiState(
                activeTargetDays = 365,
                activeDailyQuota = 18,
                completionPercent = 42f,
                versesRead = 2_619,
                versesRemaining = 3_617,
                isPlanComplete = false,
                deadlineLabel = "06 Oktober 2027",
                calendarDaysRemaining = 365,
                pendingTargetDays = 180,
                pendingEffectiveLabel = "07 Oktober 2026"
            ),
            calculationMethod = PrayerCalculationMethod.KEMENAG_RI,
            nearestMosqueName = "Masjid Al-Akbar Surabaya",
            storageSummary = LocalStorageSummary(
                preferenceBytes = 26_112L,
                notificationCount = 8,
                dzikirWidgetCount = 3
            ),
            targetDays = 180,
            canSaveKhatam = true,
            canChangeAzan = true,
            onToggleAlarm = {},
            onTogglePrepAlarm = {},
            onToggleDnd = {},
            onRefreshLocation = {},
            onRequestDndPermission = {},
            onTimeZoneChange = {},
            onCalculationMethodChange = {},
            onSaveNearestMosque = {},
            onClearNotificationHistory = {},
            onClearDzikirWidgetSelection = {},
            onProfileClick = {},
            onTargetDaysChange = {},
            onSaveKhatam = {},
            onStartNextKhatam = {},
            onResetDzikir = {},
            onChangeAzan = {}
        )
    }
}

/**
 * This preview exercises only the visual picker contract. Its callbacks are
 * in-memory no-ops, so previewing it never opens or plays bundled Azan audio.
 */
@Preview(
    name = "Pengaturan · pemilih Azan lokal",
    showBackground = true,
    showSystemUi = true,
    device = SETTINGS_PREVIEW_DEVICE
)
@Composable
fun AzanPickerPreviewCalmPremium() {
    SholatAppTheme {
        AzanPickerContent(
            options = listOf(
                AzanPickerOptionUi(
                    id = "makkah",
                    name = "Makkah",
                    description = "Adzan Masjidil Haram, Mekkah"
                ),
                AzanPickerOptionUi(
                    id = "madinah",
                    name = "Madinah",
                    description = "Adzan Masjid Nabawi, Madinah"
                ),
                AzanPickerOptionUi(
                    id = "mishary",
                    name = "Mishary Alafasy",
                    description = "Adzan oleh Mishary Rashid Alafasy"
                )
            ),
            selectedId = "mishary",
            previewId = null,
            onSelect = {},
            onPreview = {},
            onConfirm = {},
            onSkip = {}
        )
    }
}
