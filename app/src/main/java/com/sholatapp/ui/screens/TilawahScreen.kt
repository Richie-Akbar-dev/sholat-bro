package com.sholatapp.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.QuranLocalData
import com.sholatapp.data.QuranVerse
import com.sholatapp.data.TilawahAyahRef
import com.sholatapp.data.TilawahData
import com.sholatapp.ui.theme.DarkColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

private object MushafPlanColors {
    val Background = Color(0xFF0A1A0A)
    val Surface = Color(0xFF112211)
    val Card = Color(0xFF142A18)
    val Gold = Color(0xFFD4AF37)
    val GoldSoft = Color(0x33D4AF37)
    val Green = Color(0xFF4CAF50)
    val Muted = Color(0xFFA5D6A7)
}

/**
 * Scheduled Mushaf reader opened from Beranda. It intentionally shows Arabic
 * and Latin only; the separate Al-Qur'an reader keeps the Indonesian meaning.
 */
@Composable
fun MushafScheduleScreen(
    context: Context,
    onBack: () -> Unit
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val todayMarker = remember(nowMillis) {
        TilawahData.currentPlanDateKey(context)
    }

    // Refresh the calendar-dependent quota and prayer-day label while this
    // screen stays open. Leaving this composable cancels the loop automatically.
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            nowMillis = System.currentTimeMillis()
        }
    }

    val progress = remember(refreshKey, todayMarker) { TilawahData.getProgress(context) }
    val portion = remember(refreshKey, todayMarker, progress.startVerse, progress.versesPerDay) {
        TilawahData.getTodayPortion(context)
    }
    val verses by produceState<List<QuranVerse>?>(
        initialValue = null,
        key1 = portion,
        key2 = todayMarker
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching { QuranLocalData.getPortion(context, portion) }.getOrDefault(emptyList())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MushafPlanColors.Background)
            .safeDrawingPadding()
    ) {
        MushafTopBar(
            title = "Mushaf",
            subtitle = "Porsi khatam terjadwal",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                verses == null -> item {
                    LoadingMushafContent()
                }
                verses!!.isEmpty() && progress.versesRemaining > 0 -> item {
                    MissingMushafContent()
                }
                verses!!.isEmpty() -> item {
                    CompletedMushafContent()
                }
                else -> {
                    items(verses!!, key = { "${it.surahNumber}:${it.number}" }) { verse ->
                        ScheduledVerseCard(verse = verse)
                    }
                }
            }

            if (progress.versesRemaining > 0 && verses?.isNotEmpty() == true) {
                item {
                    HoldToConfirmCard(
                        isCompleted = progress.todayRead,
                        onConfirm = {
                            TilawahData.markTodayAsRead(context)
                            refreshKey++
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun MushafTopBar(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkColors.PrimaryDark)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = MushafPlanColors.Gold)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MushafPlanColors.Gold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MushafPlanColors.Muted
            )
        }
    }
}

@Composable
private fun KhatamProgressCard(progress: com.sholatapp.data.TilawahProgressInfo) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MushafPlanColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MushafPlanColors.GoldSoft)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Progress Khatam",
                        style = MaterialTheme.typography.labelLarge,
                        color = MushafPlanColors.Muted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${"%.1f".format(Locale.US, progress.completionPercent)}%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MushafPlanColors.Gold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    color = MushafPlanColors.GoldSoft,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${progress.versesRead}/${TilawahData.TOTAL_QURAN_VERSES} ayat",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MushafPlanColors.Gold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress.completionPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = MushafPlanColors.Gold,
                trackColor = MushafPlanColors.Surface
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Target: ${TilawahData.formatDate(progress.deadlineDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = MushafPlanColors.Muted
            )
            Text(
                text = if (progress.versesRemaining == 0) {
                    "Alhamdulillah, khatam telah selesai."
                } else {
                    "${progress.calendarDaysRemaining} hari kalender tersisa • ${progress.versesRemaining} ayat tersisa"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MushafPlanColors.Muted
            )
        }
    }
}

@Composable
private fun TodayPortionHeader(portion: List<TilawahAyahRef>, completed: Boolean) {
    Column {
        Text(
            text = if (completed) "Porsi Hari Ini" else "Bacaan Hari Ini",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (completed) {
                "Alhamdulillah, porsi hari ini sudah ditandai selesai."
            } else {
                "Arab dan latin untuk target khatam Anda."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MushafPlanColors.Muted
        )
        if (portion.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = portion.joinToString(" • ") { ref ->
                    if (ref.ayahStart == ref.ayahEnd) {
                        "${ref.surahName} ${ref.ayahStart}"
                    } else {
                        "${ref.surahName} ${ref.ayahStart}–${ref.ayahEnd}"
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MushafPlanColors.Gold
            )
        }
    }
}

@Composable
private fun ScheduledVerseCard(verse: QuranVerse) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MushafPlanColors.Surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MushafPlanColors.GoldSoft)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "${verse.surahNumber}:${verse.number}",
                style = MaterialTheme.typography.labelSmall,
                color = MushafPlanColors.Gold,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = verse.arabic,
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                fontFamily = QuranArabicFont,
                fontSize = 28.sp,
                lineHeight = 45.sp,
                textAlign = TextAlign.Right
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = verse.latin,
                style = MaterialTheme.typography.bodyMedium,
                color = MushafPlanColors.Muted,
                lineHeight = 22.sp
            )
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
        colors = CardDefaults.cardColors(containerColor = MushafPlanColors.Card),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MushafPlanColors.GoldSoft)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isCompleted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, tint = MushafPlanColors.Green)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Porsi hari ini sudah selesai",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = "Saat seluruh bacaan hari ini selesai, tahan tombol berikut selama 5 detik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MushafPlanColors.Muted
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isHolding = true
                                    tryAwaitRelease()
                                    isHolding = false
                                }
                            )
                        },
                    color = if (isHolding) MushafPlanColors.GoldSoft else MushafPlanColors.Surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MushafPlanColors.Gold)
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
                            color = MushafPlanColors.Gold,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { holdProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = MushafPlanColors.Gold,
                            trackColor = DarkColors.Border
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Text(
                            text = if (isHolding) {
                                "${((1f - holdProgress) * 5f).toInt().coerceAtLeast(1)} detik tersisa"
                            } else {
                                "Lepaskan sebelum selesai untuk membatalkan"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MushafPlanColors.Muted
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
        CircularProgressIndicator(color = MushafPlanColors.Gold)
    }
}

@Composable
private fun MissingMushafContent() {
    Text(
        text = "Data Mushaf lokal tidak dapat dimuat. Coba buka kembali layar ini.",
        style = MaterialTheme.typography.bodyMedium,
        color = MushafPlanColors.Muted,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun CompletedMushafContent() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.MenuBook, null, tint = MushafPlanColors.Gold, modifier = Modifier.size(40.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Semoga Allah menerima tilawah Anda.",
            style = MaterialTheme.typography.bodyMedium,
            color = MushafPlanColors.Muted
        )
    }
}

private const val HOLD_CONFIRM_DURATION_MILLIS = 5_000L
private const val HOLD_CONFIRM_STEPS = 50
