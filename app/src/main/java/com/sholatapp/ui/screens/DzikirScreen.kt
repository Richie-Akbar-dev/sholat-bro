package com.sholatapp.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.data.DzikirData
import com.sholatapp.model.DzikirCategory
import com.sholatapp.model.DzikirItem
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.delay

private object DzikirMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val Gold = MubinColors.SoftGold
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val HeroTextMuted = Color(0xFFE1E9E3)
    val GoldSoft = Color(0xFFF4E9C8)
    val CompleteSurface = Color(0xFFE6F1E9)
    val CompleteText = Color(0xFF2F6D48)
}

/**
 * Daily dzikir with an entirely local source of truth. "Setelah Sholat" keeps
 * one progress window per fardhu prayer; the other categories retain their
 * normal daily progress. The visual migration must not change those keys.
 */
@Composable
fun DzikirScreen(
    prayerSchedule: PrayerSchedule? = null,
    onQuranClick: () -> Unit = {},
    onDoaClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("dzikir_prefs", Context.MODE_PRIVATE)
    }
    val allDzikir = remember { DzikirData.getAllDzikir() }
    var selectedCategory by remember { mutableStateOf(DzikirCategory.PAGI) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Keep the active post-prayer slot aligned with the schedule without
    // requiring a server, an alarm, or a screen relaunch.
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
                this[item.id] = preferences.getInt(storageKey(item), 0)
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

    DzikirScreenContent(
        selectedCategory = selectedCategory,
        filteredItems = filteredItems,
        totalItemCount = allDzikir.size,
        totalCompleted = totalCompleted,
        completedInCategory = completedInCategory,
        afterPrayerWindow = afterPrayerWindow,
        countFor = { item -> progressMap[item.id] ?: 0 },
        onCategorySelected = { selectedCategory = it },
        onCount = { item ->
            val nextCount = (progressMap[item.id] ?: 0) + 1
            progressMap[item.id] = nextCount
            preferences.edit().putInt(storageKey(item), nextCount).apply()
            triggerDzikirHaptic(context)
        },
        onQuranClick = onQuranClick,
        onDoaClick = onDoaClick
    )
}

/**
 * Stateless visual surface for the production wrapper and debug-only previews.
 * It deliberately has no SharedPreferences, ViewModel, GPS, alarm, or audio
 * side effect of its own.
 */
@Composable
internal fun DzikirScreenContent(
    selectedCategory: DzikirCategory,
    filteredItems: List<DzikirItem>,
    totalItemCount: Int,
    totalCompleted: Int,
    completedInCategory: Int,
    afterPrayerWindow: DzikirPrayerWindow,
    countFor: (DzikirItem) -> Int,
    onCategorySelected: (DzikirCategory) -> Unit,
    onCount: (DzikirItem) -> Unit,
    onQuranClick: () -> Unit,
    onDoaClick: () -> Unit
) {
    val dailyProgress = if (totalItemCount == 0) 0f else totalCompleted.toFloat() / totalItemCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DzikirMubinColors.Canvas)
    ) {
        DzikirHero(
            selectedCategory = selectedCategory,
            totalCompleted = totalCompleted,
            totalItemCount = totalItemCount,
            onCategorySelected = onCategorySelected,
            onQuranClick = onQuranClick,
            onDoaClick = onDoaClick
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DzikirProgressCard(
                    completed = totalCompleted,
                    total = totalItemCount,
                    progress = dailyProgress
                )
            }

            if (selectedCategory == DzikirCategory.SETELAH_SHOLAT) {
                item {
                    AfterPrayerWindowCard(afterPrayerWindow = afterPrayerWindow)
                }
            }

            item {
                DzikirListHeading(
                    category = selectedCategory,
                    completed = completedInCategory,
                    total = filteredItems.size
                )
            }

            items(filteredItems, key = { it.id }) { item ->
                DzikirCard(
                    item = item,
                    currentCount = countFor(item),
                    onCount = { onCount(item) }
                )
            }
        }
    }
}

@Composable
private fun DzikirHero(
    selectedCategory: DzikirCategory,
    totalCompleted: Int,
    totalItemCount: Int,
    onCategorySelected: (DzikirCategory) -> Unit,
    onQuranClick: () -> Unit,
    onDoaClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(DzikirMubinColors.Hero)
    ) {
        Image(
            painter = painterResource(R.drawable.mubin_ornament_pattern),
            contentDescription = null,
            colorFilter = ColorFilter.tint(DzikirMubinColors.Gold),
            contentScale = ContentScale.Crop,
            alpha = 0.04f,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier.padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Text(
                text = "Zikir & Doa",
                style = MaterialTheme.typography.labelMedium,
                color = DzikirMubinColors.Gold,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Zikir Harian",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Ketenangan hati dengan mengingat Allah",
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.HeroTextMuted
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroActionChip(
                    label = "Al-Qur'an",
                    icon = Icons.Default.MenuBook,
                    onClick = onQuranClick,
                    modifier = Modifier.weight(1f)
                )
                HeroActionChip(
                    label = "Kumpulan Doa",
                    icon = Icons.Default.MenuBook,
                    onClick = onDoaClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DzikirCategory.entries.forEach { category ->
                    DzikirCategoryChip(
                        category = category,
                        selected = category == selectedCategory,
                        onClick = { onCategorySelected(category) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "$totalCompleted dari $totalItemCount zikir selesai hari ini",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun HeroActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = Color.White.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DzikirMubinColors.Gold,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DzikirCategoryChip(
    category: DzikirCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = if (selected) DzikirMubinColors.Gold else Color.White.copy(alpha = 0.10f),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) DzikirMubinColors.Gold else Color.White.copy(alpha = 0.14f)
        )
    ) {
        Text(
            text = category.displayName,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) DzikirMubinColors.Hero else Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun DzikirProgressCard(
    completed: Int,
    total: Int,
    progress: Float
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DzikirMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DzikirMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DzikirMubinColors.GoldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = DzikirMubinColors.Hero,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Progres harian",
                        style = MaterialTheme.typography.labelMedium,
                        color = DzikirMubinColors.TextSecondary
                    )
                    Text(
                        text = "$completed dari $total zikir terselesaikan",
                        style = MaterialTheme.typography.titleSmall,
                        color = DzikirMubinColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = DzikirMubinColors.Hero,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = DzikirMubinColors.Gold,
                trackColor = DzikirMubinColors.GoldSoft,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun AfterPrayerWindowCard(afterPrayerWindow: DzikirPrayerWindow) {
    Surface(
        color = DzikirMubinColors.GoldSoft.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DzikirMubinColors.Gold.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = DzikirMubinColors.Hero,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Slot setelah ${afterPrayerWindow.prayerName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = DzikirMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Aktif sejak ${afterPrayerWindow.prayerTime}; counter berganti saat waktu salat berikutnya masuk.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DzikirMubinColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun DzikirListHeading(
    category: DzikirCategory,
    completed: Int,
    total: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = category.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = DzikirMubinColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Surface(
            color = DzikirMubinColors.Hero.copy(alpha = 0.08f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "$completed/$total selesai",
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                color = DzikirMubinColors.Hero,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DzikirCard(
    item: DzikirItem,
    currentCount: Int,
    onCount: () -> Unit
) {
    val isCompleted = currentCount >= item.targetCount
    val progress = if (item.targetCount > 0) {
        currentCount.toFloat() / item.targetCount.toFloat()
    } else {
        0f
    }.coerceIn(0f, 1f)
    val containerColor by animateColorAsState(
        targetValue = if (isCompleted) DzikirMubinColors.CompleteSurface else DzikirMubinColors.Card,
        animationSpec = tween(220),
        label = "dzikirCardColor"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isCompleted) DzikirMubinColors.CompleteText.copy(alpha = 0.24f) else DzikirMubinColors.CardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Target ${item.targetCount}×",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCompleted) DzikirMubinColors.CompleteText else DzikirMubinColors.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = item.arabic,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = QuranArabicFont,
                            fontSize = 28.sp,
                            lineHeight = 44.sp
                        ),
                        color = DzikirMubinColors.TextPrimary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))
                DzikirCounter(
                    currentCount = currentCount,
                    targetCount = item.targetCount,
                    completed = isCompleted,
                    onCount = onCount
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.latin,
                style = MaterialTheme.typography.bodyMedium,
                color = DzikirMubinColors.Hero,
                fontWeight = FontWeight.Medium,
                fontStyle = FontStyle.Italic,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.TextSecondary,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = if (isCompleted) DzikirMubinColors.CompleteText else DzikirMubinColors.Gold,
                trackColor = if (isCompleted) {
                    DzikirMubinColors.CompleteText.copy(alpha = 0.15f)
                } else {
                    DzikirMubinColors.GoldSoft
                },
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun DzikirCounter(
    currentCount: Int,
    targetCount: Int,
    completed: Boolean,
    onCount: () -> Unit
) {
    val counterColor by animateColorAsState(
        targetValue = if (completed) DzikirMubinColors.CompleteText else DzikirMubinColors.Hero,
        animationSpec = tween(220),
        label = "dzikirCounterColor"
    )

    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(CircleShape)
            .background(if (completed) DzikirMubinColors.CompleteSurface else DzikirMubinColors.GoldSoft)
            .border(2.dp, counterColor.copy(alpha = 0.50f), CircleShape)
            .clickable(enabled = !completed, onClick = onCount),
        contentAlignment = Alignment.Center
    ) {
        if (completed) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Dzikir selesai",
                tint = counterColor,
                modifier = Modifier.size(30.dp)
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = currentCount.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = counterColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "/$targetCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = DzikirMubinColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

private fun triggerDzikirHaptic(context: Context) {
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    if (vibrator?.hasVibrator() != true) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(30, 100))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(30)
    }
}
