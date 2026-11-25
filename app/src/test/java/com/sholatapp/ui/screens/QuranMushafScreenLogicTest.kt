package com.sholatapp.ui.screens

import com.sholatapp.data.TilawahAyahRef
import org.junit.Assert.assertEquals
import org.junit.Test

class QuranMushafScreenLogicTest {

    @Test
    fun `catalog metadata stays localized and complete`() {
        assertEquals("114 Surah · 6.236 Ayat", quranCatalogSubtitle(114, 6236))
    }

    @Test
    fun `scheduled progress is always safe for a linear indicator`() {
        assertEquals(0f, tilawahProgressFraction(-1f), 0f)
        assertEquals(0.45f, tilawahProgressFraction(45f), 0f)
        assertEquals(1f, tilawahProgressFraction(120f), 0f)
    }

    @Test
    fun `scheduled portion labels preserve local ayah boundaries`() {
        val boundaryPortion = listOf(
            ayahRef("Al-Fatihah", ayahStart = 6, ayahEnd = 7),
            ayahRef("Al-Baqarah", ayahStart = 1, ayahEnd = 4)
        )

        assertEquals("Al-Fatihah hingga Al-Baqarah", tilawahPortionPrimaryLabel(boundaryPortion))
        assertEquals(
            "Al-Fatihah 6–7 · Al-Baqarah 1–4",
            tilawahPortionSummary(boundaryPortion)
        )
        assertEquals("Al-Fatihah", tilawahPortionPrimaryLabel(boundaryPortion.take(1)))
        assertEquals(
            "Tidak ada ayat tersisa pada rencana aktif.",
            tilawahPortionSummary(emptyList())
        )
    }

    private fun ayahRef(name: String, ayahStart: Int, ayahEnd: Int): TilawahAyahRef =
        TilawahAyahRef(
            surahNumber = 1,
            surahName = name,
            surahNameArabic = "",
            ayahStart = ayahStart,
            ayahEnd = ayahEnd,
            globalStart = ayahStart,
            globalEnd = ayahEnd
        )
}
