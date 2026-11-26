package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.data.QuranMetadata
import com.sholatapp.data.QuranReadingProgress
import com.sholatapp.data.QuranVerse
import com.sholatapp.data.TilawahAyahRef
import com.sholatapp.data.TilawahProgressInfo
import com.sholatapp.model.SurahInfo
import com.sholatapp.ui.theme.SholatAppTheme

private const val QURAN_MUSHAF_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"

/**
 * Android Studio-only Quran fixtures. They render the same stateless content
 * surfaces as production without reading preferences, assets, sensors, GPS,
 * alarms, or any other Android service. The displayed ayah is copied verbatim
 * from the bundled local Quran asset solely for visual review.
 */
private val quranPreviewSurah = SurahInfo(
    number = 1,
    nameIndonesian = "Al-Fatihah",
    nameArabic = "الفاتحة",
    ayahCount = 7,
    juzStart = 1,
    revelationType = "Makkiyah"
)

private val quranPreviewVerse = QuranVerse(
    surahNumber = 1,
    number = 1,
    arabic = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
    latin = "Bismillāhir-raḥmānir-raḥīm(i).",
    translation = "Dengan nama Allah Yang Maha Pengasih lagi Maha Penyayang.",
    footnote = ""
)

private val mushafPreviewPortion = listOf(
    TilawahAyahRef(
        surahNumber = 1,
        surahName = "Al-Fatihah",
        surahNameArabic = "الفاتحة",
        ayahStart = 1,
        ayahEnd = 7,
        globalStart = 1,
        globalEnd = 7
    ),
    TilawahAyahRef(
        surahNumber = 2,
        surahName = "Al-Baqarah",
        surahNameArabic = "البقرة",
        ayahStart = 1,
        ayahEnd = 10,
        globalStart = 8,
        globalEnd = 17
    )
)

private val mushafPreviewProgress = TilawahProgressInfo(
    startVerse = 1,
    versesPerDay = 17,
    targetDays = 365,
    totalReadDays = 12,
    currentStreak = 3,
    todayRead = false,
    completionPercent = 3.4f,
    versesRead = 212,
    versesRemaining = 6024,
    deadlineDate = "20271006",
    calendarDaysRemaining = 365
)

@Preview(
    name = "Al-Qur'an · katalog Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = QURAN_MUSHAF_PREVIEW_DEVICE
)
@Composable
fun QuranBrowserPreviewCalmPremium() {
    val allSurahs = QuranMetadata.getAllSurahs()
    SholatAppTheme {
        QuranBrowserContent(
            allSurahs = allSurahs,
            filteredSurahs = allSurahs,
            dailyJuz = 1,
            todaySurahs = allSurahs.take(2),
            searchQuery = "",
            lastReading = QuranReadingProgress(surahNumber = 2, verseNumber = 5),
            onBack = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onSelectSurah = {},
            onContinueReading = { _, _ -> }
        )
    }
}

@Preview(
    name = "Al-Qur'an · pembaca surah Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = QURAN_MUSHAF_PREVIEW_DEVICE
)
@Composable
fun QuranReaderPreviewCalmPremium() {
    SholatAppTheme {
        QuranReaderContent(
            surah = quranPreviewSurah,
            verses = listOf(quranPreviewVerse),
            onBack = {}
        )
    }
}

@Preview(
    name = "Mushaf terjadwal · Calm Premium Utility",
    showBackground = true,
    showSystemUi = true,
    device = QURAN_MUSHAF_PREVIEW_DEVICE
)
@Composable
fun MushafSchedulePreviewCalmPremium() {
    SholatAppTheme {
        MushafScheduleContent(
            progress = mushafPreviewProgress,
            portion = mushafPreviewPortion,
            verses = listOf(quranPreviewVerse),
            onBack = {},
            onConfirmToday = {}
        )
    }
}
