package com.sholatapp.data

import android.content.Context

/** One locally persisted resume point in the complete Al-Qur'an reader. */
data class QuranReadingProgress(
    val surahNumber: Int,
    val verseNumber: Int
)

/**
 * Keeps only the user's most recently visible ayah in app-private preferences.
 * This is intentionally separate from the scheduled Tilawah target: opening a
 * catalog surah never changes the daily khatam plan, and vice versa.
 */
object QuranReadingProgressStore {
    private const val PREFERENCES_NAME = "quran_reading_progress"
    private const val KEY_SURAH_NUMBER = "last_surah_number"
    private const val KEY_VERSE_NUMBER = "last_verse_number"

    fun getLastRead(context: Context): QuranReadingProgress? {
        val preferences = context.applicationContext.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        )
        val progress = QuranReadingProgress(
            surahNumber = preferences.getInt(KEY_SURAH_NUMBER, 0),
            verseNumber = preferences.getInt(KEY_VERSE_NUMBER, 0)
        )
        return progress.takeIf(::isValid)
    }

    fun record(context: Context, surahNumber: Int, verseNumber: Int): QuranReadingProgress {
        val progress = QuranReadingProgress(surahNumber = surahNumber, verseNumber = verseNumber)
        require(isValid(progress)) { "Reading progress must reference an existing ayah" }
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SURAH_NUMBER, progress.surahNumber)
            .putInt(KEY_VERSE_NUMBER, progress.verseNumber)
            .apply()
        return progress
    }

    private fun isValid(progress: QuranReadingProgress): Boolean {
        val surah = QuranMetadata.getAllSurahs().firstOrNull {
            it.number == progress.surahNumber
        } ?: return false
        return progress.verseNumber in 1..surah.ayahCount
    }
}
