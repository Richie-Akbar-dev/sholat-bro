package com.sholatapp.widget

/**
 * Non-Compose ARGB tokens shared by RemoteViews and Canvas-backed Widgets.
 * They mirror the approved Mubin palette without adding a UI framework to
 * receiver code that can run while the application process is not open.
 */
internal object WidgetMubinPalette {
    val DeepForest = 0xFF0F291E.toInt()
    val HeroSurface = 0xFF17382B.toInt()
    val SoftGold = 0xFFD4AF37.toInt()
    val GoldLight = 0xFFF5D061.toInt()
    val WarmOffWhite = 0xFFF4F1EA.toInt()
    val HeroTextMuted = 0xFFC7DBD1.toInt()
    val GoldMuted = 0xFFB38E2F.toInt()
    val CountdownTrack = 0x4DF4F1EA.toInt()
    val CountdownShadow = 0x80000000.toInt()
}

internal fun widgetPrayerNameColor(isChecked: Boolean): Int =
    if (isChecked) WidgetMubinPalette.GoldLight else WidgetMubinPalette.SoftGold

internal fun widgetPrayerTimeColor(isChecked: Boolean): Int =
    if (isChecked) WidgetMubinPalette.GoldLight else WidgetMubinPalette.WarmOffWhite

internal fun widgetPrayerCheckColor(isChecked: Boolean): Int =
    if (isChecked) WidgetMubinPalette.SoftGold else WidgetMubinPalette.WarmOffWhite
