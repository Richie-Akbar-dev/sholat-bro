package com.sholatapp.ui.theme
import androidx.compose.ui.graphics.Color

/**
 * Approved Calm Premium Utility tokens for Mubin surfaces added or redesigned
 * after the design-system adoption. Legacy [DarkColors] remains available while
 * screens are aligned page by page.
 */
object MubinColors {
    val DeepForest = Color(0xFF0F291E)
    val SoftGold = Color(0xFFD4AF37)
    val WarmOffWhite = Color(0xFFF4F1EA)
    val SurfaceCard = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF111815)
    val TextSecondary = Color(0xFF5C6661)
    val HeroSurface = Color(0xFF17382B)
    val HeroSurfaceMuted = Color(0xFF204535)
    val Divider = Color(0xFFE5E2DA)
}

// Islamic Dark Theme - Deep green with gold accents
object DarkColors {
    // Background colors
    val Background = Color(0xFF0A1A0A)        // Very dark green-black
    val Surface = Color(0xFF112211)             // Dark green surface
    val SurfaceVariant = Color(0xFF1A2E1A)     // Slightly lighter surface
    val CardBackground = Color(0xFF152615)      // Card background
    
    // Primary - Islamic green tones
    val Primary = Color(0xFF2E7D32)             // Islamic green
    val PrimaryLight = Color(0xFF4CAF50)        // Light green
    val PrimaryDark = Color(0xFF1B5E20)         // Deep green
    val PrimaryContainer = Color(0xFF1A3A1A)    // Green container
    
    // Accent - Gold
    val Gold = Color(0xFFD4A843)                // Rich gold
    val GoldLight = Color(0xFFFFD54F)          // Light gold
    val GoldDark = Color(0xFFB8860B)           // Dark gold
    
    // Text colors
    val TextPrimary = Color(0xFFE8F5E9)         // Very light green-white
    val TextSecondary = Color(0xFFA5D6A7)       // Muted green text
    val TextTertiary = Color(0xFF6B9B6B)        // Dimmed text
    val TextOnPrimary = Color(0xFFFFFFFF)       // White on primary
    
    // Status colors
    val ActivePrayer = Color(0xFF4CAF50)        // Green for current/active
    val NextPrayer = Color(0xFFD4A843)          // Gold for next prayer
    val PassedPrayer = Color(0xFF4A4A4A)        // Grey for passed prayers
    
    // Border and divider
    val Border = Color(0xFF2A3F2A)
    val Divider = Color(0xFF1E3018)
    
    // Special
    val QiblaAccent = Color(0xFFD4A843)         // Gold for Qibla indicator
    val CountdownBg = Color(0xFF0D2B0D)         // Countdown background
    val ShadowColor = Color(0x40000000)         // Subtle shadow
}