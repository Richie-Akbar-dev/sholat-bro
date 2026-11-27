package com.sholatapp.data

/**
 * Pure local Tasbih rules shared by the Compose surface and regression tests.
 *
 * The segment rotation intentionally mirrors the supplied Tasbih reference:
 * each 33-count round advances to the next phrase and repeats after three
 * rounds, while the displayed traditional labels remain 33, 33, and 34.
 */
const val TASBIH_TARGET_COUNT = 999
const val TASBIH_ROUND_COUNT = 33

enum class TasbihTab(
    val storageValue: String,
    val label: String
) {
    ARAB("arab", "Arab"),
    TERJEMAHAN("terjemahan", "Terjemahan"),
    TRANSLITERASI("transliterasi", "Transliterasi"),
    KETERANGAN("keterangan", "Keterangan");

    companion object {
        fun fromStorageValue(value: String?): TasbihTab =
            entries.firstOrNull { it.storageValue == value } ?: TRANSLITERASI
    }
}

data class TasbihSegment(
    val key: String,
    val label: String,
    val countLabel: Int,
    val arabic: String,
    val translation: String,
    val transliteration: String,
    val description: String
)

val tasbihSegments: List<TasbihSegment> = listOf(
    TasbihSegment(
        key = "subhanallah",
        label = "Subḥāna-llāh",
        countLabel = 33,
        arabic = "سُبْحَانَ اللّٰهِ",
        translation = "Maha Suci Allah",
        transliteration = "Subḥāna-llāh",
        description = "Menyucikan Allah dari segala kekurangan. Dibaca 33 kali setiap putaran."
    ),
    TasbihSegment(
        key = "alhamdulillah",
        label = "Al-ḥamdu li-llāh",
        countLabel = 33,
        arabic = "الْحَمْدُ لِلّٰهِ",
        translation = "Segala puji bagi Allah",
        transliteration = "Al-ḥamdu li-llāh",
        description = "Memuji Allah atas segala nikmat yang diberikan. Dibaca 33 kali."
    ),
    TasbihSegment(
        key = "allahuakbar",
        label = "Allāhu akbar",
        countLabel = 34,
        arabic = "اللّٰهُ أَكْبَرُ",
        translation = "Allah Maha Besar",
        transliteration = "Allāhu akbar",
        description = "Mengagungkan Allah atas kebesaran-Nya. Dibaca 34 kali."
    )
)

/** State persisted locally for the standalone Tasbih focus surface. */
data class TasbihLocalState(
    val currentCount: Int = 1,
    val activeTab: TasbihTab = TasbihTab.TRANSLITERASI,
    val cleanMode: Boolean = false
)

/** Advances from 999 to 1, exactly like the supplied web reference. */
fun nextTasbihCount(currentCount: Int): Int = when (currentCount) {
    in 1 until TASBIH_TARGET_COUNT -> currentCount + 1
    TASBIH_TARGET_COUNT -> 1
    else -> 1
}

/** Clamps malformed persisted values without ever rendering a zero-count Tasbih. */
fun normalizeTasbihCount(currentCount: Int): Int =
    currentCount.takeIf { it in 1..TASBIH_TARGET_COUNT } ?: 1

/**
 * Each 33-count round advances the active phrase and repeats after 99 counts.
 * This intentionally preserves the reference's 33-round segmentation.
 */
fun tasbihSegmentIndexForCount(currentCount: Int): Int {
    val normalized = normalizeTasbihCount(currentCount)
    return ((normalized - 1) / TASBIH_ROUND_COUNT) % tasbihSegments.size
}

fun tasbihSegmentForCount(currentCount: Int): TasbihSegment =
    tasbihSegments[tasbihSegmentIndexForCount(currentCount)]

/** First count used when a phrase line is selected, matching the web interaction. */
fun tasbihSegmentStartCount(segmentIndex: Int): Int {
    val normalizedIndex = Math.floorMod(segmentIndex, tasbihSegments.size)
    return normalizedIndex * TASBIH_ROUND_COUNT + 1
}

fun isTasbihRoundComplete(currentCount: Int): Boolean =
    currentCount in 1..TASBIH_TARGET_COUNT && currentCount % TASBIH_ROUND_COUNT == 0

fun tasbihProgress(currentCount: Int): Float =
    normalizeTasbihCount(currentCount).toFloat() / TASBIH_TARGET_COUNT.toFloat()

fun TasbihSegment.textFor(tab: TasbihTab): String = when (tab) {
    TasbihTab.ARAB -> arabic
    TasbihTab.TERJEMAHAN -> translation
    TasbihTab.TRANSLITERASI -> transliteration
    TasbihTab.KETERANGAN -> description
}
