package com.sholatapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.fadeIn
import androidx.compose.animation.core.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.ui.theme.DarkColors
import kotlinx.coroutines.delay

private const val MUBIN_WELCOME_DURATION_MS = 1_100L

/**
 * Minimal launch welcome shown before onboarding or the main application.
 * The Arabic mim is intentionally a temporary wordmark until a final Mubin logo
 * is supplied; no image/logo asset is implied by this placeholder.
 */
@Composable
fun MubinLaunchScreen(
    onFinished: () -> Unit
) {
    var brandVisible by remember { mutableStateOf(false) }
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(Unit) {
        brandVisible = true
        if (!isPreview) {
            delay(MUBIN_WELCOME_DURATION_MS)
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkColors.Background),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = brandVisible,
            enter = fadeIn() + scaleIn(initialScale = 0.92f)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier
                        .size(132.dp)
                        .shadow(elevation = 16.dp, shape = CircleShape),
                    shape = CircleShape,
                    color = DarkColors.PrimaryDark,
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = DarkColors.Gold.copy(alpha = 0.62f)
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "م",
                            color = DarkColors.Gold,
                            fontFamily = QuranArabicFont,
                            fontSize = 104.sp,
                            lineHeight = 104.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Mubin",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}
