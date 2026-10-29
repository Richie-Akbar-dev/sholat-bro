package com.sholatapp.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.QuranLocalData
import com.sholatapp.data.QuranMetadata
import com.sholatapp.data.QuranVerse
import com.sholatapp.model.SurahInfo
import com.sholatapp.ui.theme.DarkColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Complete Al-Qur'an reader opened from Dzikir. Unlike the scheduled Mushaf,
 * it includes Arabic, Latin transliteration, and Indonesian translation.
 */
@Composable
fun QuranScreen(
    context: Context,
    onBack: () -> Unit
) {
    val allSurahs = remember { QuranMetadata.getAllSurahs() }
    var selectedSurahNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    val selectedSurah = selectedSurahNumber?.let { number -> allSurahs.firstOrNull { it.number == number } }

    BackHandler(enabled = selectedSurah != null) {
        selectedSurahNumber = null
    }

    if (selectedSurah == null) {
        QuranBrowser(
            allSurahs = allSurahs,
            onBack = onBack,
            onSelectSurah = { selectedSurahNumber = it.number }
        )
    } else {
        QuranSurahReader(
            context = context,
            surah = selectedSurah,
            onBack = { selectedSurahNumber = null }
        )
    }
}

/** Compatibility entry point for code that still uses the previous file's name. */
@Composable
private fun QuranBrowser(
    allSurahs: List<SurahInfo>,
    onBack: () -> Unit,
    onSelectSurah: (SurahInfo) -> Unit
) {
    val dailyJuz = remember { QuranMetadata.getDailyJuz() }
    val todaySurahs = remember(dailyJuz) { QuranMetadata.getSurahsInJuz(dailyJuz) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkColors.Background)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkColors.PrimaryDark)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = DarkColors.Gold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Al-Qur'an",
                    style = MaterialTheme.typography.titleLarge,
                    color = DarkColors.Gold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Arab, latin, dan terjemahan Indonesia",
                    style = MaterialTheme.typography.bodySmall,
                    color = DarkColors.TextSecondary
                )
            }
        }

        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { todaySurahs.firstOrNull()?.let(onSelectSurah) },
            color = DarkColors.Surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DarkColors.Border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.MenuBook, null, tint = DarkColors.Gold, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Juz hari ini: $dailyJuz",
                        style = MaterialTheme.typography.labelLarge,
                        color = DarkColors.Gold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = todaySurahs.joinToString(", ") { it.nameIndonesian },
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(allSurahs, key = { it.number }) { surah ->
                val isToday = todaySurahs.any { it.number == surah.number }
                QuranSurahRow(
                    surah = surah,
                    highlighted = isToday,
                    onClick = { onSelectSurah(surah) }
                )
            }
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Data lokal Mushaf Standar Indonesia — Kementerian Agama RI.",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkColors.TextTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun QuranSurahRow(
    surah: SurahInfo,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) DarkColors.Gold.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = if (highlighted) DarkColors.Gold.copy(alpha = 0.18f) else DarkColors.SurfaceVariant,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "${surah.number}",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) DarkColors.Gold else DarkColors.TextSecondary,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = surah.nameIndonesian,
                style = MaterialTheme.typography.bodyLarge,
                color = DarkColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${surah.ayahCount} ayat • ${surah.revelationType}",
                style = MaterialTheme.typography.labelSmall,
                color = DarkColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = surah.nameArabic,
            color = if (highlighted) DarkColors.Gold else DarkColors.TextPrimary,
            fontFamily = QuranArabicFont,
            fontSize = 19.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 112.dp)
        )
    }
}

@Composable
private fun QuranSurahReader(
    context: Context,
    surah: SurahInfo,
    onBack: () -> Unit
) {
    val verses by produceState<List<QuranVerse>?>(initialValue = null, key1 = surah.number) {
        value = withContext(Dispatchers.IO) {
            runCatching { QuranLocalData.getSurah(context, surah.number) }.getOrDefault(emptyList())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkColors.Background)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkColors.PrimaryDark)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Daftar surah", tint = DarkColors.Gold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${surah.number}. ${surah.nameArabic}",
                    style = MaterialTheme.typography.titleLarge,
                    color = DarkColors.Gold,
                    fontWeight = FontWeight.Bold,
                    fontFamily = QuranArabicFont
                )
                Text(
                    text = "${surah.nameIndonesian} • ${surah.ayahCount} ayat • ${surah.revelationType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkColors.TextSecondary
                )
            }
        }

        when {
            verses == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DarkColors.Gold)
                }
            }
            verses!!.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Data surah ini tidak dapat dimuat. Coba buka kembali.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(verses!!, key = { it.number }) { verse ->
                        QuranVerseCard(verse = verse)
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun QuranVerseCard(verse: QuranVerse) {
    var isTranslationExpanded by rememberSaveable(verse.surahNumber, verse.number) {
        mutableStateOf(false)
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isTranslationExpanded) 90f else 0f,
        label = "translationArrow"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = DarkColors.Surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DarkColors.Border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                color = DarkColors.Gold.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "${verse.surahNumber}:${verse.number}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkColors.Gold,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = verse.arabic,
                modifier = Modifier.fillMaxWidth(),
                color = DarkColors.TextPrimary,
                fontFamily = QuranArabicFont,
                fontSize = 29.sp,
                lineHeight = 46.sp,
                textAlign = TextAlign.Right
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = verse.latin,
                style = MaterialTheme.typography.bodyMedium,
                color = DarkColors.Gold,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            )

            if (verse.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isTranslationExpanded = !isTranslationExpanded },
                    color = if (isTranslationExpanded) {
                        DarkColors.Gold.copy(alpha = 0.16f)
                    } else {
                        DarkColors.PrimaryDark
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isTranslationExpanded) DarkColors.Gold.copy(alpha = 0.55f)
                        else DarkColors.Border
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Arti",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkColors.Gold,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = if (isTranslationExpanded) {
                                "Tutup arti ayat"
                            } else {
                                "Buka arti ayat"
                            },
                            tint = DarkColors.Gold,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(arrowRotation)
                        )
                    }
                }

                if (isTranslationExpanded) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = DarkColors.Gold.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DarkColors.Gold.copy(alpha = 0.30f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = verse.translation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE3EEE5),
                                lineHeight = 22.sp
                            )
                            if (verse.footnote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Catatan: ${verse.footnote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DarkColors.TextSecondary,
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
