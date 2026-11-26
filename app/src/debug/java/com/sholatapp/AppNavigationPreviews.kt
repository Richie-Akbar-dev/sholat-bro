package com.sholatapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.ui.theme.SholatAppTheme

private const val NAVIGATION_PREVIEW_DEVICE = "spec:width=360dp,height=800dp,dpi=420"

/** Visual check for the smallest common phone width and the compact Zikir label. */
@Preview(
    name = "Navigasi Mubin · Zikir aktif",
    showBackground = true,
    showSystemUi = true,
    device = NAVIGATION_PREVIEW_DEVICE
)
@Composable
fun BottomNavBarZikirPreview() {
    SholatAppTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MubinColors.WarmOffWhite),
            contentAlignment = Alignment.BottomCenter
        ) {
            BottomNavBar(selectedTab = AppTab.ZIKIR_DOA, onTabSelected = {})
        }
    }
}

@Preview(
    name = "Navigasi Mubin · Salat aktif",
    showBackground = true,
    showSystemUi = true,
    device = NAVIGATION_PREVIEW_DEVICE
)
@Composable
fun BottomNavBarSalatPreview() {
    SholatAppTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MubinColors.WarmOffWhite),
            contentAlignment = Alignment.BottomCenter
        ) {
            BottomNavBar(selectedTab = AppTab.SALAT, onTabSelected = {})
        }
    }
}
