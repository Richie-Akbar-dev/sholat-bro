package com.sholatapp.ui.screens

import com.sholatapp.data.QuranMetadata
import com.sholatapp.data.QuranReadingProgress
import com.sholatapp.data.TilawahAyahRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuranMushafScreenLogicTest {

    @Test
    fun `catalog metadata stays localized and complete`() {
        assertEquals("114 Surah · 6.236 Ayat", quranCatalogSubtitle(114, 6236))
    }

    @Test
    fun `catalog search matches local number Indonesian and Arabic names`() {
        val catalog = QuranMetadata.getAllSurahs()

        assertEquals(listOf(2), filterQuranSurahs(catalog, "2").map { it.number })
        assertEquals(listOf(112), filterQuranSurahs(catalog, "ikhlas").map { it.number })
        assertEquals(listOf(112), filterQuranSurahs(catalog, "الإخلاص").map { it.number })
        assertEquals(114, filterQuranSurahs(catalog, "  ").size)
        assertEquals(emptyList<Int>(), filterQuranSurahs(catalog, "tidak-ada").map { it.number })
    }

    @Test
    fun `continue reading resolves only a valid locally stored ayah`() {
        val catalog = QuranMetadata.getAllSurahs()
        val valid = QuranReadingProgress(surahNumber = 1, verseNumber = 4)
        val surah = resolveQuranContinueSurah(catalog, valid)

        assertEquals("Al-Fatihah", surah?.nameIndonesian)
        assertEquals("Ayat 4 dari 7", quranReadingProgressLabel(requireNotNull(surah), 4))
        assertEquals("1 hasil", quranSearchResultLabel("fatihah", 1))
        assertEquals("Urutan Mushaf", quranSearchResultLabel("", 114))
        assertNull(resolveQuranContinueSurah(catalog, QuranReadingProgress(1, 8)))
        assertNull(resolveQuranContinueSurah(catalog, QuranReadingProgress(115, 1)))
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
