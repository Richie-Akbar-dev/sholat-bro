package com.sholatapp.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.DzikirData
import com.sholatapp.model.DzikirCategory
import com.sholatapp.model.DzikirItem
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.DarkColors
import kotlinx.coroutines.delay

/**
 * Daily dzikir screen. "Setelah Sholat" has its own storage window per fardhu
 * prayer, while the other categories retain their normal daily progress.
 */
@Composable
fun DzikirScreen(
    prayerSchedule: PrayerSchedule? = null,
    onQuranClick: () -> Unit = {},
    onDoaClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("dzikir_prefs", Context.MODE_PRIVATE)
    }
    val allDzikir = remember { DzikirData.getAllDzikir() }
    var selectedCategory by remember { mutableStateOf(DzikirCategory.PAGI) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // A short tick lets an open screen switch to the next salat window without
    // needing a relaunch. The coroutine is cancelled when this screen leaves.
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowMillis = System.currentTimeMillis()
        }
    }

    val todayKey = remember(nowMillis, prayerSchedule?.timeZoneId) {
        dzikirDateKey(prayerSchedule, nowMillis)
    }
    val afterPrayerWindow = remember(prayerSchedule, nowMillis / 30_000L) {
        resolveDzikirPrayerWindow(prayerSchedule, nowMillis)
    }

    fun storageKey(item: DzikirItem): String = when (item.category) {
        DzikirCategory.SETELAH_SHOLAT -> "after_prayer_${afterPrayerWindow.key}_${item.id}"
        else -> "${todayKey}_${item.id}"
    }

    val progressMap = remember(todayKey, afterPrayerWindow.key) {
        mutableStateMapOf<String, Int>().apply {
            allDzikir.forEach { item ->
                this[item.id] = prefs.getInt(storageKey(item), 0)
            }
        }
    }

    val totalCompleted = allDzikir.count { item ->
        (progressMap[item.id] ?: 0) >= item.targetCount
    }
    val filteredItems = allDzikir.filter { it.category == selectedCategory }
    val completedInCategory = filteredItems.count { item ->
        (progressMap[item.id] ?: 0) >= item.targetCount
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkColors.PrimaryDark)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dzikir Harian",
                        style = MaterialTheme.typography.headlineSmall,
                        color = DarkColors.Gold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$totalCompleted/${allDzikir.size} dzikir selesai hari ini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DarkColors.TextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onQuranClick, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = DarkColors.Gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Al-Qur'an",
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkColors.Gold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = onDoaClick, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = DarkColors.Gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Doa",
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkColors.Gold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DzikirCategory.entries.forEach { category ->
                    val isSelected = category == selectedCategory
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { selectedCategory = category },
                        color = if (isSelected) DarkColors.Gold else DarkColors.Surface,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = category.displayName,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color.Black else DarkColors.TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            if (selectedCategory == DzikirCategory.SETELAH_SHOLAT) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = DarkColors.Surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = DarkColors.Gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Slot aktif: setelah ${afterPrayerWindow.prayerName} (${afterPrayerWindow.prayerTime}). Counter dimulai ulang saat waktu salat berikutnya masuk.",
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkColors.TextSecondary
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = {
                if (filteredItems.isEmpty()) 0f else completedInCategory.toFloat() / filteredItems.size
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = DarkColors.Gold,
            trackColor = DarkColors.Border,
            strokeCap = StrokeCap.Round
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredItems, key = { it.id }) { item ->
                DzikirCard(
                    item = item,
                    currentCount = progressMap[item.id] ?: 0,
                    onCount = { newCount ->
                        progressMap[item.id] = newCount
                        prefs.edit().putInt(storageKey(item), newCount).apply()
                        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        if (vibrator?.hasVibrator() == true) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                vibrator.vibrate(VibrationEffect.createOneShot(30, 100))
                            } else {
                                @Suppress("DEPRECATION")
                                vibrator.vibrate(30)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DzikirCard(
    item: DzikirItem,
    currentCount: Int,
    onCount: (Int) -> Unit,
) {
    val isCompleted = currentCount >= item.targetCount
    val progress = if (item.targetCount > 0) currentCount.toFloat() / item.targetCount else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(300),
        label = "progress"
    )
    val cardColor by animateColorAsState(
        targetValue = if (isCompleted) DarkColors.SurfaceVariant else DarkColors.Surface,
        animationSpec = tween(300),
        label = "cardColor"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top row: Arabic + counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.arabic,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isCompleted) DarkColors.Gold else DarkColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.latin,
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkColors.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Counter button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCompleted) DarkColors.Primary else DarkColors.Gold.copy(alpha = 0.15f),
                            CircleShape
                        )
                        .border(
                            2.dp,
                            if (isCompleted) DarkColors.PrimaryLight else DarkColors.Gold,
                            CircleShape
                        )
                        .clickable(enabled = !isCompleted) {
                            onCount(currentCount + 1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selesai",
                            tint = DarkColors.PrimaryLight,
                            modifier = Modifier.size(32.dp)
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$currentCount",
                                style = MaterialTheme.typography.headlineSmall,
                                color = DarkColors.Gold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "/${item.targetCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DarkColors.TextTertiary
                            )
                        }
                    }
                }
            }

            // Translation
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodySmall,
                color = DarkColors.TextTertiary
            )

            // Progress bar
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (isCompleted) DarkColors.PrimaryLight else DarkColors.Gold,
                trackColor = DarkColors.Border,
                strokeCap = StrokeCap.Round
            )
        }
    }
}
