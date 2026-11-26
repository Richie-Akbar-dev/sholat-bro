package com.sholatapp.data

import android.content.Context
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap

/** One locally bundled Quran verse, shared by the full reader and Mushaf plan. */
data class QuranVerse(
    val surahNumber: Int,
    val number: Int,
    val arabic: String,
    val latin: String,
    val translation: String,
    val footnote: String
)

/**
 * Thin asset-backed repository for the complete local Quran data.
 *
 * Each surah is an individual asset. That keeps startup light: opening one
 * surah does not parse all 6,236 verses, while both reading experiences still
 * use exactly the same local source of truth.
 */
object QuranLocalData {
    private const val ASSET_DIRECTORY = "quran"
    private val cache = ConcurrentHashMap<Int, List<QuranVerse>>()

    fun getSurah(context: Context, surahNumber: Int): List<QuranVerse> {
        require(surahNumber in 1..114) { "Surah number must be between 1 and 114" }
        return cache[surahNumber] ?: loadSurah(context.applicationContext, surahNumber).also {
            cache.putIfAbsent(surahNumber, it)
        }
    }

    fun getPortion(context: Context, refs: List<TilawahAyahRef>): List<QuranVerse> {
        return refs.flatMap { ref ->
            getSurah(context, ref.surahNumber).filter { verse ->
                verse.number in ref.ayahStart..ref.ayahEnd
            }
        }
    }

    /** Visible for future data-refresh flows and instrumentation checks. */
    fun clearMemoryCache() {
        cache.clear()
    }

    private fun loadSurah(context: Context, surahNumber: Int): List<QuranVerse> {
        val raw = context.assets.open("$ASSET_DIRECTORY/$surahNumber.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val json = JSONArray(raw)
        return List(json.length()) { index ->
            val verse = json.getJSONObject(index)
            QuranVerse(
                surahNumber = surahNumber,
                number = verse.getInt("number"),
                arabic = verse.getString("arabic"),
                latin = verse.getString("latin"),
                translation = verse.getString("translation"),
                footnote = verse.optString("footnote")
            )
        }
    }
}
