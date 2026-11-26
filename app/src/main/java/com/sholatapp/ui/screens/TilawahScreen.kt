package com.sholatapp.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sholatapp.data.QuranLocalData
import com.sholatapp.data.QuranVerse
import com.sholatapp.data.TilawahAyahRef
import com.sholatapp.data.TilawahData
import com.sholatapp.data.TilawahProgressInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Scheduled Mushaf reader opened from Beranda. It remains a distinct reading
 * experience: Arabic, Latin, and Indonesian meaning follow the active local
 * khatam plan, while the separate Al-Qur'an reader provides full-surah browsing.
 */
@Composable
fun MushafScheduleScreen(
    context: Context,
    onBack: () -> Unit
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    var planDateKey by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Read the location-aware plan day away from composition. The value only
    // changes at the actual local date boundary, so expensive plan/streak work
    // is not repeated once per clock tick while this screen remains open.
    LaunchedEffect(context) {
        while (true) {
            val snapshot = withContext(Dispatchers.IO) {
                TilawahData.currentPlanDateKey(context) to
                    TilawahData.millisUntilNextPlanMidnight(context)
            }
            if (snapshot.first != planDateKey) planDateKey = snapshot.first
            // The active plan, portion, and streak must rotate at the exact
            // local prayer-location midnight rather than a drifting poll.
            delay(snapshot.second + 25L)
        }
    }

    val plan by produceState<MushafSchedulePlan?>(
        initialValue = null,
        key1 = refreshKey,
        key2 = planDateKey
    ) {
        val expectedDateKey = planDateKey
        if (expectedDateKey != null) {
            value = withContext(Dispatchers.IO) {
                val progress = TilawahData.getProgress(context)
                MushafSchedulePlan(
                    dateKey = expectedDateKey,
                    progress = progress,
                    portion = TilawahData.getTodayPortion(context)
                )
            }
        }
    }

    val portion = plan?.portion.orEmpty()
    val verses by produceState<List<QuranVerse>?>(
        initialValue = null,
        key1 = plan?.dateKey,
        key2 = portion
    ) {
        value = if (plan == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { QuranLocalData.getPortion(context, portion) }.getOrDefault(emptyList())
            }
        }
    }

    val loadedPlan = plan
    if (loadedPlan == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(QuranMubinColors.Canvas),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = QuranMubinColors.Hero)
        }
        return
    }

    MushafScheduleContent(
        progress = loadedPlan.progress,
        portion = loadedPlan.portion,
        verses = verses,
        onBack = onBack,
        onConfirmToday = {
            scope.launch {
                withContext(Dispatchers.IO) { TilawahData.markTodayAsRead(context) }
                refreshKey++
            }
        }
    )
}

/** A complete local plan snapshot; loaded outside Compose's UI dispatcher. */
private data class MushafSchedulePlan(
    val dateKey: String,
    val progress: TilawahProgressInfo,
    val portion: List<TilawahAyahRef>
)

/**
 * Stateless visual boundary for scheduled local reading. Preferences, current
 * date, and local Quran asset loading stay in [MushafScheduleScreen].
 */
@Composable
internal fun MushafScheduleContent(
    progress: TilawahProgressInfo,
    portion: List<TilawahAyahRef>,
    verses: List<QuranVerse>?,
    onBack: () -> Unit,
    onConfirmToday: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QuranMubinColors.Canvas)
    ) {
        MushafScheduleHero(
            progress = progress,
            portion = portion,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                KhatamProgressCard(progress = progress)
            }
            item {
                TodayPortionHeader(
                    portion = portion,
                    completed = progress.todayRead
                )
            }

            when {
                verses == null -> item { LoadingMushafContent() }
                verses.isEmpty() && progress.versesRemaining > 0 -> item { MissingMushafContent() }
                verses.isEmpty() -> item { CompletedMushafContent() }
                else -> {
                    items(verses, key = { "${it.surahNumber}:${it.number}" }) { verse ->
                        ScheduledVerseCard(verse = verse)
                    }
                }
            }

            if (progress.versesRemaining > 0 && verses?.isNotEmpty() == true) {
                item {
                    HoldToConfirmCard(
                        isCompleted = progress.todayRead,
                        onConfirm = onConfirmToday
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafScheduleHero(
    progress: TilawahProgressInfo,
    portion: List<TilawahAyahRef>,
    onBack: () -> Unit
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
            Column(modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 18.dp)) {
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
                            text = "MUSHAF",
                            style = MaterialTheme.typography.titleLarge,
                            color = QuranMubinColors.Gold,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = "Porsi khatam terjadwal",
                            style = MaterialTheme.typography.bodySmall,
                            color = QuranMubinColors.HeroTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f))
                    ) {
                        Text(
                            text = if (progress.todayRead) "PORSI HARI INI SELESAI" else "BACAAN HARI INI",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = QuranMubinColors.Gold,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (progress.currentStreak > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = QuranMubinColors.Gold.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, QuranMubinColors.Gold.copy(alpha = 0.24f))
                        ) {
                            Text(
                                text = "${progress.currentStreak} hari beruntun",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = QuranMubinColors.Gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = tilawahPortionPrimaryLabel(portion),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tilawahPortionSummary(portion),
                    style = MaterialTheme.typography.bodySmall,
                    color = QuranMubinColors.HeroTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Progress khatam",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall,
                                color = QuranMubinColors.HeroTextMuted
                            )
                            Text(
                                text = formatTilawahPercent(progress.completionPercent),
                                style = MaterialTheme.typography.titleSmall,
                                color = QuranMubinColors.Gold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { tilawahProgressFraction(progress.completionPercent) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = QuranMubinColors.Gold,
                            trackColor = Color.White.copy(alpha = 0.16f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KhatamProgressCard(progress: TilawahProgressInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, QuranMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(17.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuranSoftIconTile(
                    icon = Icons.Default.MenuBook,
                    tint = QuranMubinColors.Hero,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Progress Khatam",
                        style = MaterialTheme.typography.titleMedium,
                        color = QuranMubinColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${progress.versesRead}/${TilawahData.TOTAL_QURAN_VERSES} ayat telah tercatat",
                        style = MaterialTheme.typography.bodySmall,
                        color = QuranMubinColors.TextSecondary
                    )
                }
                Surface(
                    color = QuranMubinColors.GoldSoft,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = formatTilawahPercent(progress.completionPercent),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = QuranMubinColors.GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(15.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MushafMetric(
                    modifier = Modifier.weight(1f),
                    label = "Porsi hari ini",
                    value = "${progress.versesPerDay} ayat"
                )
                MushafMetric(
                    modifier = Modifier.weight(1f),
                    label = "Sisa bacaan",
                    value = "${progress.versesRemaining} ayat"
                )
            }
            Spacer(modifier = Modifier.height(13.dp))
            Text(
                text = "Target: ${TilawahData.formatDate(progress.deadlineDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = QuranMubinColors.TextSecondary
            )
            Text(
                text = if (progress.versesRemaining == 0) {
                    "Alhamdulillah, khatam telah selesai."
                } else {
                    "${progress.calendarDaysRemaining} hari kalender tersisa"
                },
                style = MaterialTheme.typography.bodySmall,
                color = QuranMubinColors.TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun MushafMetric(
    modifier: Modifier,
    label: String,
    value: String
) {
    Surface(
        modifier = modifier,
        color = QuranMubinColors.SurfaceSoft,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = QuranMubinColors.TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = QuranMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun TodayPortionHeader(portion: List<TilawahAyahRef>, completed: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, QuranMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (completed) "Porsi Hari Ini" else "Bacaan Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                color = QuranMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (completed) {
                    "Alhamdulillah, porsi hari ini sudah ditandai selesai."
                } else {
                    "Arab, latin, dan arti Indonesia untuk target khatam Anda."
                },
                style = MaterialTheme.typography.bodySmall,
                color = QuranMubinColors.TextSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (portion.isNotEmpty()) {
                Spacer(modifier = Modifier.height(11.dp))
                Surface(
                    color = QuranMubinColors.Tile,
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Text(
                        text = tilawahPortionSummary(portion),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = QuranMubinColors.Hero,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun ScheduledVerseCard(verse: QuranVerse) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, QuranMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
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
            Spacer(modifier = Modifier.height(11.dp))
            Text(
                text = verse.arabic,
                modifier = Modifier.fillMaxWidth(),
                color = QuranMubinColors.Arabic,
                fontFamily = QuranArabicFont,
                fontSize = 28.sp,
                lineHeight = 45.sp,
                textAlign = TextAlign.Right
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = verse.latin,
                style = MaterialTheme.typography.bodyMedium,
                color = QuranMubinColors.TextSecondary,
                lineHeight = 22.sp
            )
            if (verse.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(13.dp))
                Surface(
                    color = QuranMubinColors.SurfaceSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QuranMubinColors.CardBorder)
                ) {
                    Column(modifier = Modifier.padding(13.dp)) {
                        Text(
                            text = "Arti bahasa Indonesia",
                            style = MaterialTheme.typography.labelSmall,
                            color = QuranMubinColors.Hero,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = verse.translation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = QuranMubinColors.TextPrimary,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(top = 5.dp)
                        )
                        if (verse.footnote.isNotBlank()) {
                            Text(
                                text = "Catatan: ${verse.footnote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = QuranMubinColors.TextSecondary,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(top = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldToConfirmCard(
    isCompleted: Boolean,
    onConfirm: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isHolding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var holdSession by remember { mutableIntStateOf(0) }

    // A hold must be continuous and visible. Going to Home or locking the
    // device cancels it, so a completion cannot happen in the background.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                isHolding = false
                holdSession++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isHolding, isCompleted, holdSession) {
        if (!isHolding || isCompleted) {
            holdProgress = 0f
            return@LaunchedEffect
        }

        repeat(HOLD_CONFIRM_STEPS) { step ->
            delay(HOLD_CONFIRM_DURATION_MILLIS / HOLD_CONFIRM_STEPS.toLong())
            holdProgress = (step + 1) / HOLD_CONFIRM_STEPS.toFloat()
        }

        if (isHolding && !isCompleted) {
            holdProgress = 1f
            onConfirm()
            isHolding = false
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, QuranMubinColors.Gold.copy(alpha = 0.44f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isCompleted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QuranSoftIconTile(
                        icon = Icons.Default.CheckCircle,
                        tint = QuranMubinColors.Success,
                        size = 34.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Porsi hari ini sudah selesai",
                            style = MaterialTheme.typography.titleSmall,
                            color = QuranMubinColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Catatan tilawah tersimpan secara lokal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = QuranMubinColors.TextSecondary
                        )
                    }
                }
            } else {
                Text(
                    text = "Saat seluruh bacaan hari ini selesai, tahan tombol berikut selama 5 detik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = QuranMubinColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(13.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isHolding = true
                                    tryAwaitRelease()
                                    isHolding = false
                                }
                            )
                        },
                    color = if (isHolding) QuranMubinColors.GoldSoft else QuranMubinColors.Hero,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isHolding) QuranMubinColors.Gold else QuranMubinColors.Hero
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isHolding) {
                                "Terus tahan untuk menyelesaikan porsi"
                            } else {
                                "Tahan 5 detik untuk menandai selesai"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isHolding) QuranMubinColors.Hero else Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { holdProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (isHolding) QuranMubinColors.GoldDark else QuranMubinColors.Gold,
                            trackColor = if (isHolding) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f)
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = if (isHolding) {
                                "${((1f - holdProgress) * 5f).toInt().coerceAtLeast(1)} detik tersisa"
                            } else {
                                "Lepaskan sebelum selesai untuk membatalkan"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHolding) QuranMubinColors.TextSecondary else QuranMubinColors.HeroTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingMushafContent() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = QuranMubinColors.Gold)
    }
}

@Composable
private fun MissingMushafContent() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.Card),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, QuranMubinColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            QuranSoftIconTile(icon = Icons.Default.Info, tint = QuranMubinColors.Hero, size = 34.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Data Mushaf lokal tidak dapat dimuat. Coba buka kembali layar ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = QuranMubinColors.TextSecondary
            )
        }
    }
}

@Composable
private fun CompletedMushafContent() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = QuranMubinColors.SuccessSoft),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFFD2E5D9))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            QuranSoftIconTile(icon = Icons.Default.MenuBook, tint = QuranMubinColors.Success, size = 42.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Semoga Allah menerima tilawah Anda.",
                style = MaterialTheme.typography.bodyMedium,
                color = QuranMubinColors.TextPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun tilawahProgressFraction(percent: Float): Float = percent.coerceIn(0f, 100f) / 100f

internal fun formatTilawahPercent(percent: Float): String =
    String.format(Locale("id", "ID"), "%.1f%%", percent.coerceIn(0f, 100f))

internal fun tilawahPortionPrimaryLabel(portion: List<TilawahAyahRef>): String = when {
    portion.isEmpty() -> "Porsi bacaan telah selesai"
    portion.size == 1 -> portion.first().surahName
    else -> "${portion.first().surahName} hingga ${portion.last().surahName}"
}

internal fun tilawahPortionSummary(portion: List<TilawahAyahRef>): String = when {
    portion.isEmpty() -> "Tidak ada ayat tersisa pada rencana aktif."
    else -> portion.joinToString(" · ") { ref ->
        if (ref.ayahStart == ref.ayahEnd) {
            "${ref.surahName} ${ref.ayahStart}"
        } else {
            "${ref.surahName} ${ref.ayahStart}–${ref.ayahEnd}"
        }
    }
}

private const val HOLD_CONFIRM_DURATION_MILLIS = 5_000L
private const val HOLD_CONFIRM_STEPS = 50
