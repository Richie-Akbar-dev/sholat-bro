package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.ui.theme.SholatAppTheme

/** Android Studio-only review surface for the supplied leaf-and-wordmark splash. */
@Preview(
    name = "Mubin · layar pembuka",
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=411dp,height=891dp,dpi=420"
)
@Composable
fun MubinLaunchScreenPreview() {
    SholatAppTheme {
        MubinLaunchScreen(onFinished = {})
    }
}
