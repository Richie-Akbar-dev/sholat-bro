package com.sholatapp.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.QuranLocalData
import com.sholatapp.data.QuranMetadata
import com.sholatapp.data.QuranReadingProgress
import com.sholatapp.data.QuranReadingProgressStore
import com.sholatapp.data.QuranVerse
import com.sholatapp.model.SurahInfo
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

/** Shared Calm Premium Utility tokens for the separate Mushaf and Al-Qur'an readers. */
internal object QuranMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroMuted = Color(0xFF1B4D3E)
    val HeroTextMuted = Color(0xFFC7DBD1)
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFA97C0E)
    val GoldSoft = Color(0xFFFFF5D8)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val Tile = Color(0xFFE8F0EA)
    val SurfaceSoft = Color(0xFFF8F7F3)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF818A85)
    val Arabic = Color(0xFF143A2E)
    val Success = Color(0xFF27734E)
    val SuccessSoft = Color(0xFFE8F4EC)
}

/**
 * Complete Al-Qur'an reader opened from Zikir & Doa. It remains separate from
 * the scheduled Mushaf: this reader exposes Arabic, Latin, and Indonesian
 * translation from the same bundled local Quran data.
 */
@Composable
fun QuranScreen(
    context: Context,
    onBack: () -> Unit
) {
    val allSurahs = remember { QuranMetadata.getAllSurahs() }
    val dailyJuz = remember { QuranMetadata.getDailyJuz() }
    val todaySurahs = remember(dailyJuz) { QuranMetadata.getSurahsInJuz(dailyJuz) }
    var selectedSurahNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedVerseNumber by rememberSaveable { mutableStateOf(1) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val persistenceScope = rememberCoroutineScope()
    val readingWriteMutex = remember { Mutex() }
    var lastReading by remember(context) { mutableStateOf<QuranReadingProgress?>(null) }
    var readingMutationVersion by remember(context) { mutableIntStateOf(0) }
    var readingWriteVersion by remember(context) { mutableIntStateOf(0) }

    // Resume position is private local persistence, so load it outside
    // composition. A newly opened ayah always wins over an older in-flight read.
    LaunchedEffect(context) {
        val loadVersion = readingMutationVersion
        val savedProgress = withContext(Dispatchers.IO) {
            QuranReadingProgressStore.getLastRead(context)
        }
        if (loadVersion == readingMutationVersion) lastReading = savedProgress
    }

    fun persistReadingProgress(surahNumber: Int, verseNumber: Int) {
        val progress = QuranReadingProgress(surahNumber = surahNumber, verseNumber = verseNumber)
        readingMutationVersion++
        readingWriteVersion++
        val writeVersion = readingWriteVersion
        lastReading = progress
        persistenceScope.launch {
            withContext(Dispatchers.IO) {
                readingWriteMutex.withLock {
                    if (readingWriteVersion == writeVersion) {
                        QuranReadingProgressStore.record(context, surahNumber, verseNumber)
                    }
                }
            }
        }
    }

    val filteredSurahs = remember(allSurahs, searchQuery) {
        filterQuranSurahs(allSurahs, searchQuery)
    }
    val selectedSurah = selectedSurahNumber?.let { number ->
        allSurahs.firstOrNull { it.number == number }
    }

    fun openSurah(surah: SurahInfo, verseNumber: Int) {
        val safeVerse = verseNumber.coerceIn(1, surah.ayahCount)
        selectedSurahNumber = surah.number
        selectedVerseNumber = safeVerse
        persistReadingProgress(surah.number, safeVerse)
    }

    BackHandler(enabled = selectedSurah != null) {
        selectedSurahNumber = null
    }

    if (selectedSurah == null) {
        QuranBrowserContent(
            allSurahs = allSurahs,
            filteredSurahs = filteredSurahs,
            dailyJuz = dailyJuz,
            todaySurahs = todaySurahs,
            searchQuery = searchQuery,
            lastReading = lastReading,
            onBack = onBack,
            onSearchQueryChange = { searchQuery = it },
            onClearSearch = { searchQuery = "" },
            onSelectSurah = { openSurah(it, verseNumber = 1) },
            onContinueReading = { surah, verseNumber -> openSurah(surah, verseNumber) }
        )
    } else {
        QuranSurahReader(
            context = context,
            surah = selectedSurah,
            resumeVerseNumber = selectedVerseNumber,
            onBack = { selectedSurahNumber = null },
            onReadingPositionChanged = { verseNumber ->
                persistReadingProgress(
                    surahNumber = selectedSurah.number,
                    verseNumber = verseNumber
                )
            }
        )
    }
}

/** Stateless Al-Qur'an catalog surface for production and debug previews. */
@Composable
internal fun QuranBrowserContent(
    allSurahs: List<SurahInfo>,
    filteredSurahs: List<SurahInfo>,
    dailyJuz: Int,
    todaySurahs: List<SurahInfo>,
    searchQuery: String,
    lastReading: QuranReadingProgress?,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectSurah: (SurahInfo) -> Unit,
    onContinueReading: (SurahInfo, Int) -> Unit
) {
    val continueSurah = resolveQuranContinueSurah(allSurahs, lastReading)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QuranMubinColors.Canvas)
    ) {
        QuranCatalogHero(
            surahCount = allSurahs.size,
            ayahCount = allSurahs.sumOf { it.ayahCount },
            searchQuery = searchQuery,
            onBack = onBack,
            onSearchQueryChange = onSearchQueryChange,
            onClearSearch = onClearSearch
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (continueSurah != null && lastReading != null) {
                item {
                    QuranContinueReadingCard(
                        surah = continueSurah,
                        verseNumber = lastReading.verseNumber,
                        onClick = { onContinueReading(continueSurah, lastReading.verseNumber) }
                    )
                }
            }
            item {
                QuranDailyJuzCard(
                    dailyJuz = dailyJuz,
                    surahs = todaySurahs,
                    onClick = { todaySurahs.firstOrNull()?.let(onSelectSurah) }
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Surah",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = QuranMubinColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = quranSearchResultLabel(searchQuery, filteredSurahs.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = QuranMubinColors.TextSecondary
                    )
                }
            }
            if (filteredSurahs.isEmpty()) {
                item {
                    QuranSearchEmptyState(searchQuery = searchQuery)
                }
            } else {
                items(filteredSurahs, key = { it.number }) { surah ->
                    QuranSurahRow(
                        surah = surah,
                        highlighted = todaySurahs.any { it.number == surah.number },
                        onClick = { onSelectSurah(surah) }
                    )
                }
            }
            item {
                Text(
                    text = "Data lokal Mushaf Standar Indonesia — Kementerian Agama RI.",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuranMubinColors.TextTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun QuranCatalogHero(
    surahCount: Int,
    ayahCount: Int,
    searchQuery: String,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Hero),
        border = BorderStroke(1.dp, QuranMubinColors.HeroMuted.copy(alpha = 0.72f))
    ) {
        Box {
            QuranHeroOrnament(
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 188.dp, top = 2.dp)
            )
            Column(
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(13.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AL-QUR'AN",
                            style = MaterialTheme.typography.titleLarge,
                            color = QuranMubinColors.Gold,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = quranCatalogSubtitle(surahCount, ayahCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = QuranMubinColors.HeroTextMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                QuranCatalogSearchField(
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onClearSearch = onClearSearch
                )
            }
        }
    }
}

@Composable
private fun QuranCatalogSearchField(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = QuranMubinColors.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        TextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            placeholder = {
                Text(
                    text = "Cari nama atau nomor surah",
                    style = MaterialTheme.typography.bodyMedium,
                    color = QuranMubinColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = QuranMubinColors.TextSecondary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = onClearSearch) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus pencarian",
                            tint = QuranMubinColors.TextSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = QuranMubinColors.TextPrimary),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = QuranMubinColors.Card,
                unfocusedContainerColor = QuranMubinColors.Card,
                disabledContainerColor = QuranMubinColors.Card,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = QuranMubinColors.Hero
            )
        )
    }
}

@Composable
private fun QuranDailyJuzCard(
    dailyJuz: Int,
    surahs: List<SurahInfo>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = surahs.isNotEmpty(), onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        border = BorderStroke(1.dp, QuranMubinColors.Gold.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuranSoftIconTile(
                icon = Icons.Default.MenuBook,
                tint = QuranMubinColors.GoldDark,
                size = 46.dp
            )
            Spacer(modifier = Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Juz hari ini · $dailyJuz",
                    style = MaterialTheme.typography.titleSmall,
                    color = QuranMubinColors.Hero,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (surahs.isEmpty()) {
                        "Porsi surah belum tersedia"
                    } else {
                        surahs.joinToString(", ") { it.nameIndonesian }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = QuranMubinColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = QuranMubinColors.GoldSoft
            ) {
                Text(
                    text = "Buka",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = QuranMubinColors.GoldDark,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun QuranContinueReadingCard(
    surah: SurahInfo,
    verseNumber: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Hero),
        border = BorderStroke(1.dp, QuranMubinColors.Gold.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = QuranMubinColors.Gold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Lanjutkan membaca",
                    style = MaterialTheme.typography.labelMedium,
                    color = QuranMubinColors.HeroTextMuted
                )
                Text(
                    text = surah.nameIndonesian,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = quranReadingProgressLabel(surah, verseNumber),
                    style = MaterialTheme.typography.bodySmall,
                    color = QuranMubinColors.Gold,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Lanjutkan ${surah.nameIndonesian}",
                tint = QuranMubinColors.Gold,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun QuranSearchEmptyState(searchQuery: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, QuranMubinColors.CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = QuranMubinColors.Gold,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Surah belum ditemukan",
                style = MaterialTheme.typography.titleSmall,
                color = QuranMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Coba nama atau nomor lain untuk “$searchQuery”.",
                style = MaterialTheme.typography.bodySmall,
                color = QuranMubinColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QuranSurahRow(
    surah: SurahInfo,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        border = BorderStroke(
            1.dp,
            if (highlighted) QuranMubinColors.Gold.copy(alpha = 0.48f) else QuranMubinColors.CardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuranNumberBadge(number = surah.number, highlighted = highlighted)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = surah.nameIndonesian,
                    style = MaterialTheme.typography.bodyLarge,
                    color = QuranMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${surah.revelationType} · ${surah.ayahCount} ayat",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuranMubinColors.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = surah.nameArabic,
                color = if (highlighted) QuranMubinColors.GoldDark else QuranMubinColors.Arabic,
                fontFamily = QuranArabicFont,
                fontSize = 21.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 112.dp)
            )
        }
    }
}

@Composable
private fun QuranNumberBadge(number: Int, highlighted: Boolean) {
    Box(
        modifier = Modifier.size(42.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val side = size.minDimension * 0.54f
            val color = if (highlighted) QuranMubinColors.GoldDark else QuranMubinColors.GoldDark.copy(alpha = 0.72f)
            rotate(45f, center) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
            drawRoundRect(
                color = color.copy(alpha = 0.7f),
                topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
                size = Size(side, side),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.25.dp.toPx())
            )
        }
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = QuranMubinColors.Hero,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun QuranSurahReader(
    context: Context,
    surah: SurahInfo,
    resumeVerseNumber: Int,
    onBack: () -> Unit,
    onReadingPositionChanged: (Int) -> Unit
) {
    val verses by produceState<List<QuranVerse>?>(initialValue = null, key1 = surah.number) {
        // A selected surah is parsed from the bundled asset off the main thread.
        value = withContext(Dispatchers.IO) {
            runCatching { QuranLocalData.getSurah(context, surah.number) }.getOrDefault(emptyList())
        }
    }

    QuranReaderContent(
        surah = surah,
        verses = verses,
        onBack = onBack,
        resumeVerseNumber = resumeVerseNumber,
        onReadingPositionChanged = onReadingPositionChanged
    )
}

/** Stateless selected-surah surface. Local asset loading remains in [QuranSurahReader]. */
@Composable
internal fun QuranReaderContent(
    surah: SurahInfo,
    verses: List<QuranVerse>?,
    onBack: () -> Unit,
    resumeVerseNumber: Int = 1,
    onReadingPositionChanged: (Int) -> Unit = {}
) {
    val listState = rememberLazyListState()
    var hasAppliedResumePoint by remember(surah.number, resumeVerseNumber) {
        mutableStateOf(false)
    }
    val latestOnReadingPositionChanged by rememberUpdatedState(onReadingPositionChanged)

    LaunchedEffect(surah.number, verses, resumeVerseNumber) {
        val loadedVerses = verses ?: return@LaunchedEffect
        val resumeIndex = loadedVerses.indexOfFirst { it.number == resumeVerseNumber }
        if (resumeIndex > 0) {
            listState.scrollToItem(resumeIndex)
        }
        hasAppliedResumePoint = true
    }

    LaunchedEffect(surah.number, verses, hasAppliedResumePoint) {
        val loadedVerses = verses ?: return@LaunchedEffect
        if (loadedVerses.isEmpty() || !hasAppliedResumePoint) return@LaunchedEffect
        snapshotFlow {
            loadedVerses.getOrNull(listState.firstVisibleItemIndex)?.number
        }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { verseNumber ->
                latestOnReadingPositionChanged(verseNumber)
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QuranMubinColors.Canvas)
    ) {
        QuranReaderHero(surah = surah, onBack = onBack)

        when {
            verses == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = QuranMubinColors.Gold)
                }
            }
            verses.isEmpty() -> {
                QuranReaderMissingContent()
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(verses, key = { it.number }) { verse ->
                        QuranVerseCard(verse = verse)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranReaderHero(surah: SurahInfo, onBack: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Hero),
        border = BorderStroke(1.dp, QuranMubinColors.HeroMuted.copy(alpha = 0.72f))
    ) {
        Box {
            QuranHeroOrnament(
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 188.dp, top = 2.dp)
            )
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = RoundedCornerShape(13.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Daftar surah",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = surah.nameArabic,
                        style = MaterialTheme.typography.titleLarge,
                        color = QuranMubinColors.Gold,
                        fontFamily = QuranArabicFont,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${surah.number}. ${surah.nameIndonesian} · ${surah.ayahCount} ayat · ${surah.revelationType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = QuranMubinColors.HeroTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuranReaderMissingContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        QuranSoftIconTile(icon = Icons.Default.MenuBook, tint = QuranMubinColors.Hero, size = 46.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Data surah ini tidak dapat dimuat. Coba buka kembali.",
            style = MaterialTheme.typography.bodyMedium,
            color = QuranMubinColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun QuranVerseCard(verse: QuranVerse) {
    var isTranslationExpanded by rememberSaveable(verse.surahNumber, verse.number) {
        mutableStateOf(false)
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isTranslationExpanded) 90f else 0f,
        label = "translationArrow"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, QuranMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = QuranMubinColors.GoldSoft,
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text(
                        text = "${verse.surahNumber}:${verse.number}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = QuranMubinColors.GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ayat ${verse.number}",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuranMubinColors.TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(13.dp))
            Text(
                text = verse.arabic,
                modifier = Modifier.fillMaxWidth(),
                color = QuranMubinColors.Arabic,
                fontFamily = QuranArabicFont,
                fontSize = 29.sp,
                lineHeight = 46.sp,
                textAlign = TextAlign.Right
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = verse.latin,
                style = MaterialTheme.typography.bodyMedium,
                color = QuranMubinColors.TextSecondary,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )

            if (verse.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(13.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isTranslationExpanded = !isTranslationExpanded },
                    color = if (isTranslationExpanded) QuranMubinColors.GoldSoft else QuranMubinColors.Tile,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isTranslationExpanded) QuranMubinColors.Gold.copy(alpha = 0.52f)
                        else Color(0xFFD5E3D8)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Arti bahasa Indonesia",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            color = QuranMubinColors.Hero,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = if (isTranslationExpanded) {
                                "Tutup arti ayat"
                            } else {
                                "Buka arti ayat"
                            },
                            tint = QuranMubinColors.Hero,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(arrowRotation)
                        )
                    }
                }

                if (isTranslationExpanded) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = QuranMubinColors.SurfaceSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QuranMubinColors.CardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = verse.translation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = QuranMubinColors.TextPrimary,
                                lineHeight = 22.sp
                            )
                            if (verse.footnote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Catatan: ${verse.footnote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QuranMubinColors.TextSecondary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuranSoftIconTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    size: androidx.compose.ui.unit.Dp
) {
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = QuranMubinColors.Tile
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun QuranHeroOrnament(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val line = Color.White.copy(alpha = 0.045f)
        val side = size.minDimension / 4f
        for (row in 0..3) {
            for (column in 0..3) {
                val center = Offset(
                    x = column * side + side * 0.45f,
                    y = row * side + side * 0.43f
                )
                rotate(45f, center) {
                    drawRoundRect(
                        color = line,
                        topLeft = Offset(center.x - side * 0.28f, center.y - side * 0.28f),
                        size = Size(side * 0.56f, side * 0.56f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }
    }
}

internal fun quranCatalogSubtitle(surahCount: Int, ayahCount: Int): String {
    val formattedAyahCount = NumberFormat.getIntegerInstance(Locale("id", "ID")).format(ayahCount)
    return "$surahCount Surah · $formattedAyahCount Ayat"
}

/** Filters only the in-memory 114-surah catalog; no asset or network read occurs here. */
internal fun filterQuranSurahs(
    allSurahs: List<SurahInfo>,
    query: String
): List<SurahInfo> {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isEmpty()) return allSurahs

    val foldedQuery = trimmedQuery.lowercase(Locale.ROOT)
    val requestedNumber = foldedQuery.toIntOrNull()
    return allSurahs.filter { surah ->
        surah.number == requestedNumber ||
            surah.nameIndonesian.lowercase(Locale.ROOT).contains(foldedQuery) ||
            surah.nameArabic.contains(trimmedQuery)
    }
}

internal fun resolveQuranContinueSurah(
    allSurahs: List<SurahInfo>,
    progress: QuranReadingProgress?
): SurahInfo? {
    if (progress == null) return null
    return allSurahs.firstOrNull { surah ->
        surah.number == progress.surahNumber && progress.verseNumber in 1..surah.ayahCount
    }
}

internal fun quranSearchResultLabel(searchQuery: String, resultCount: Int): String =
    if (searchQuery.isBlank()) "Urutan Mushaf" else "$resultCount hasil"

internal fun quranReadingProgressLabel(surah: SurahInfo, verseNumber: Int): String =
    "Ayat $verseNumber dari ${surah.ayahCount}"
