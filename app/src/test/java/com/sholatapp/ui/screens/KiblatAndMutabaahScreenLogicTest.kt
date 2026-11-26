package com.sholatapp.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KiblatAndMutabaahScreenLogicTest {

    @Test
    fun `distance to Kaabah remains calculated with the existing Haversine contract`() {
        val distance = calculateDistanceToMecca(
            lat = -7.2575,
            lng = 112.7521
        )

        assertEquals(8_561.73, distance, 0.02)
        assertEquals("Barat Laut", bearingDirection(294.03))
    }

    @Test
    fun `mutabaah progress is bounded and wording stays neutral`() {
        assertEquals(0f, mutabaahProgressFraction(-8), 0f)
        assertEquals(1f, mutabaahProgressFraction(140), 0f)
        assertEquals(
            "Pilih amalan yang ingin Anda catat hari ini",
            mutabaahProgressDescription(completed = 0, total = 8)
        )
        assertEquals(
            "Semua catatan hari ini sudah lengkap",
            mutabaahProgressDescription(completed = 8, total = 8)
        )
    }

    @Test
    fun `heatmap keeps a ninety one day Sunday to Saturday rendering grid`() {
        val weeks = buildHeatmapWeeks(emptyList())

        assertEquals(91, weeks.sumOf { it.size })
        assertTrue(weeks.all { it.size in 1..7 })
        assertTrue(weeks.size >= 13)
    }
}
