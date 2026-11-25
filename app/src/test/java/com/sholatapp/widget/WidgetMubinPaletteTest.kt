package com.sholatapp.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetMubinPaletteTest {

    @Test
    fun `widget palette retains approved Mubin core tokens`() {
        assertEquals(0xFF0F291E.toInt(), WidgetMubinPalette.DeepForest)
        assertEquals(0xFF17382B.toInt(), WidgetMubinPalette.HeroSurface)
        assertEquals(0xFFD4AF37.toInt(), WidgetMubinPalette.SoftGold)
        assertEquals(0xFFF4F1EA.toInt(), WidgetMubinPalette.WarmOffWhite)
        assertEquals(0x4DF4F1EA.toInt(), WidgetMubinPalette.CountdownTrack)
    }

    @Test
    fun `checked and pending prayer text use legible intentional colors`() {
        assertEquals(WidgetMubinPalette.SoftGold, widgetPrayerNameColor(false))
        assertEquals(WidgetMubinPalette.GoldLight, widgetPrayerNameColor(true))
        assertEquals(WidgetMubinPalette.WarmOffWhite, widgetPrayerTimeColor(false))
        assertEquals(WidgetMubinPalette.GoldLight, widgetPrayerTimeColor(true))
        assertEquals(WidgetMubinPalette.WarmOffWhite, widgetPrayerCheckColor(false))
        assertEquals(WidgetMubinPalette.SoftGold, widgetPrayerCheckColor(true))
    }
}
