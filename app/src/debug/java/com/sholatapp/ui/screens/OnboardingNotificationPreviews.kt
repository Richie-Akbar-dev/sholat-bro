package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.notification.NotificationHistoryItem
import com.sholatapp.ui.theme.SholatAppTheme

private const val ONBOARDING_NOTIFICATION_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"

private val notificationPreviewItems = listOf(
    NotificationHistoryItem(
        id = 1L,
        timestampMillis = 1_791_278_920_000L,
        title = "Waktunya Ashar!",
        message = "Sudah masuk waktu Ashar pukul 14:52. Segera laksanakan sholat.",
        type = "prayer"
    ),
    NotificationHistoryItem(
        id = 2L,
        timestampMillis = 1_791_277_720_000L,
        title = "Bangun! Subuh dalam 20 menit",
        message = "Waktu Subuh pukul 04:21. Segera bersiap-siap dan berwudhu.",
        type = "prep"
    )
)

/**
 * Android Studio-only fixtures. They call the stateless visual surfaces with
 * in-memory values and never touch preferences, notifications, alarms, GPS,
 * sensors, ViewModels, or production services.
 */
@Preview(
    name = "Onboarding · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = ONBOARDING_NOTIFICATION_PREVIEW_DEVICE
)
@Composable
fun WelcomeScreenPreviewCalmPremium() {
    SholatAppTheme {
        WelcomeScreenContent(
            name = "Aisyah",
            isVisible = true,
            onNameChange = {},
            onSubmit = {}
        )
    }
}

@Preview(
    name = "Riwayat notifikasi · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = ONBOARDING_NOTIFICATION_PREVIEW_DEVICE
)
@Composable
fun NotificationHistoryPreviewCalmPremium() {
    SholatAppTheme {
        NotificationHistoryContent(
            items = notificationPreviewItems,
            timestampLabel = { item ->
                if (item.id == 1L) "Selasa, 06 Okt 2026 • 14:52" else "Selasa, 06 Okt 2026 • 04:01"
            },
            onBack = {},
            onClear = {},
            onOpenPrayerDetail = {}
        )
    }
}

@Preview(
    name = "Riwayat notifikasi · kosong",
    showBackground = true,
    showSystemUi = true,
    device = ONBOARDING_NOTIFICATION_PREVIEW_DEVICE
)
@Composable
fun NotificationHistoryEmptyPreviewCalmPremium() {
    SholatAppTheme {
        NotificationHistoryContent(
            items = emptyList(),
            timestampLabel = { "" },
            onBack = {},
            onClear = {},
            onOpenPrayerDetail = {}
        )
    }
}
