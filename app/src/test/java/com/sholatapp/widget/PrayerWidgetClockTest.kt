package com.sholatapp.widget

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI

class PrayerWidgetClockTest {

    @Test
    fun `additional prayer hands use the full twelve-hour clock position`() {
        // 00:00 points to 12 o'clock, 03:00 to 3 o'clock, and 06:30 sits
        // halfway between the 6 and 7 markers. This prevents the old
        // minute-only marker bug (for example, 12:10 pointing at 2 o'clock).
        assertEquals(-PI / 2.0, PrayerWidgetReceiver.prayerTimeAngle(0), 0.00001)
        assertEquals(0.0, PrayerWidgetReceiver.prayerTimeAngle(3 * 60 * 60), 0.00001)
        assertEquals(PI * 7.0 / 12.0, PrayerWidgetReceiver.prayerTimeAngle(6 * 60 * 60 + 30 * 60), 0.00001)
    }
}
