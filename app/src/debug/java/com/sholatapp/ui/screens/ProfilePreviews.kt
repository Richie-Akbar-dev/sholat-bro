package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.data.LocalProfileSummary
import com.sholatapp.ui.theme.SholatAppTheme

private const val PROFILE_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"

@Preview(
    name = "Profil lokal · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = PROFILE_PREVIEW_DEVICE
)
@Composable
fun ProfileScreenPreviewCalmPremium() {
    SholatAppTheme {
        ProfileScreenContent(
            userName = "Aisyah",
            summary = LocalProfileSummary(
                totalKhatam = 2,
                totalFastingDays = 14,
                mutabaahStreak = 6,
                tilawahStreak = 9
            ),
            onBack = {}
        )
    }
}
