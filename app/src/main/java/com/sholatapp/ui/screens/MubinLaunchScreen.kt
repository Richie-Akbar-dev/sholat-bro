package com.sholatapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.graphicsLayer
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.delay

private const val MUBIN_WELCOME_DURATION_MS = 1_100L

/** Duration shared with the root crossfade that removes this screen. */
const val MUBIN_SPLASH_EXIT_DURATION_MS = 360

/**
 * Minimal Mubin launch welcome shown before onboarding or the main application.
 * The supplied leaf asset is rendered as a soft-gold wordmark without changing
 * the original transparent PNG.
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
            .background(MubinColors.DeepForest),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = brandVisible,
            enter = fadeIn(animationSpec = tween(durationMillis = 460)) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = tween(durationMillis = 460)
                )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(122.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.mubin_ornament_leaf),
                        contentDescription = "Logo Mubin",
                        colorFilter = ColorFilter.tint(MubinColors.SoftGold),
                        // The original asset deliberately includes generous
                        // transparent canvas; scale only its rendering here.
                        modifier = Modifier
                            .size(76.dp)
                            .graphicsLayer(scaleX = 3.8f, scaleY = 1.25f)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "MUBIN",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MubinColors.SoftGold,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp
                )
            }
        }
    }
}
