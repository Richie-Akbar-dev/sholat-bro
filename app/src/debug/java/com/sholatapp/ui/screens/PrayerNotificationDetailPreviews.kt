package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.ui.theme.SholatAppTheme

private const val PRAYER_NOTIFICATION_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"

/** Preview-safe visual contract for the local prayer detail bottom sheet. */
@Preview(
    name = "Detail notifikasi salat · jurnal",
    showBackground = true,
    showSystemUi = true,
    device = PRAYER_NOTIFICATION_PREVIEW_DEVICE
)
@Composable
fun PrayerNotificationDetailPreviewCalmPremium() {
    SholatAppTheme {
        PrayerNotificationDetailSheet(
            detail = PrayerNotificationDetail(
                prayerName = "Ashar",
                prayerTime = "14:52",
                title = "Waktunya Ashar!",
                type = "prayer",
                timestampMillis = 1_791_278_920_000L
            ),
            mosqueName = "Masjid Al-Akbar Surabaya",
            timeZoneId = "Asia/Jakarta",
            onDismiss = {},
            onOpenJournal = {}
        )
    }
}
