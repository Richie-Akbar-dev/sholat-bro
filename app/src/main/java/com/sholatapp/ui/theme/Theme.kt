package com.sholatapp.ui.theme

import android.app.Activity
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val MubinColorScheme = lightColorScheme(
    primary = MubinColors.DeepForest,
    onPrimary = Color.White,
    primaryContainer = MubinColors.HeroSurface,
    onPrimaryContainer = Color.White,
    secondary = MubinColors.SoftGold,
    onSecondary = MubinColors.TextPrimary,
    secondaryContainer = Color(0xFFF4E9C8),
    onSecondaryContainer = MubinColors.TextPrimary,
    tertiary = MubinColors.HeroSurfaceMuted,
    onTertiary = Color.White,
    tertiaryContainer = MubinColors.HeroSurface,
    onTertiaryContainer = Color.White,
    background = MubinColors.WarmOffWhite,
    onBackground = MubinColors.TextPrimary,
    surface = MubinColors.SurfaceCard,
    onSurface = MubinColors.TextPrimary,
    surfaceVariant = Color(0xFFF0EEE7),
    onSurfaceVariant = MubinColors.TextSecondary,
    outline = Color(0xFFCAC7BF),
    outlineVariant = MubinColors.Divider,
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

@Composable
fun SholatAppTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = MubinColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = MubinColors.DeepForest.toArgb()
            window.navigationBarColor = MubinColors.SurfaceCard.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}