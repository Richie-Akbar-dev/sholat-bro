package com.sholatapp.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.MutabaahData
import com.sholatapp.data.WorshipActivityStore
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.viewmodel.MutabaahViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** All statistics remain computed from the existing local Mutaba'ah data. */
internal data class WorshipStatsUiState(
    val heatmapData: List<Pair<String, Int>>,
    val totalRequired: Int,
    val activeDays: Int,
    val completeDays: Int
)

@Composable
fun StatsScreen(
    mutabaahViewModel: MutabaahViewModel = viewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val mutabaahState by mutabaahViewModel.uiState.collectAsState()
    var state by remember {
        mutableStateOf(
            WorshipStatsUiState(
                heatmapData = emptyList(),
                totalRequired = MutabaahData.getAllItems().size,
                activeDays = 0,
                completeDays = 0
            )
        )
    }

    // `revision` advances whenever Salat, Dzikir, Mushaf, or manual entries
    // write their shared local source. Re-scan the ninety-day history off the
    // UI thread so Statistik updates while it is already open.
    LaunchedEffect(context, mutabaahState.revision) {
        state = withContext(Dispatchers.IO) { loadWorshipStatsUiState(context) }
    }
    StatsScreenContent(state = state)
}

/** Stateless statistics surface for production and Android Studio debug previews. */
@Composable
internal fun StatsScreenContent(state: WorshipStatsUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MutabaahMubinColors.Canvas)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "Ringkasan kebiasaan",
                style = MaterialTheme.typography.titleLarge,
                color = MutabaahMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "90 hari aktivitas yang tersimpan secara lokal",
                style = MaterialTheme.typography.bodySmall,
                color = MutabaahMubinColors.TextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatsMetricCard(
                modifier = Modifier.weight(1f),
                value = state.activeDays.toString(),
                label = "Hari aktif",
                valueColor = MutabaahMubinColors.Hero
            )
            StatsMetricCard(
                modifier = Modifier.weight(1f),
                value = state.completeDays.toString(),
                label = "Hari lengkap",
                valueColor = MutabaahMubinColors.GoldDark
            )
            StatsMetricCard(
                modifier = Modifier.weight(1f),
                value = state.totalRequired.toString(),
                label = "Checklist",
                valueColor = MutabaahMubinColors.TextPrimary
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MutabaahMubinColors.Card),
            border = BorderStroke(1.dp, MutabaahMubinColors.CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(17.dp)) {
                Text(
                    text = "Kalender ibadah",
                    style = MaterialTheme.typography.titleMedium,
                    color = MutabaahMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Warna menunjukkan bagian checklist yang selesai setiap hari.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutabaahMubinColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(15.dp))
                HeatmapCanvas(
                    data = state.heatmapData,
                    totalRequired = state.totalRequired
                )
                Spacer(modifier = Modifier.height(12.dp))
                HeatmapLegend()
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MutabaahMubinColors.SuccessSoft,
            border = BorderStroke(1.dp, Color(0xFFD2E5D9))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    modifier = Modifier.size(30.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MutabaahMubinColors.Tile
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MutabaahMubinColors.Hero,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Ringkasan ini mengikuti aktivitas Salat, Dzikir, Mushaf, dan catatan manual yang tersimpan di perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutabaahMubinColors.TextSecondary,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

@Composable
private fun StatsMetricCard(
    modifier: Modifier,
    value: String,
    label: String,
    valueColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MutabaahMubinColors.Card),
        border = BorderStroke(1.dp, MutabaahMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutabaahMubinColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HeatmapCanvas(
    data: List<Pair<String, Int>>,
    totalRequired: Int
) {
    val textMeasurer = rememberTextMeasurer()
    val dayLabels = listOf("S", "S", "R", "K", "J", "S", "M")
    val cellSize = 14.dp
    val cellGap = 3.dp
    val leftMargin = 18.dp
    val weeks = remember(data) { buildHeatmapWeeks(data) }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height((cellSize + cellGap) * 7)
    ) {
        val cellPx = cellSize.toPx()
        val gapPx = cellGap.toPx()
        val leftPx = leftMargin.toPx()

        dayLabels.forEachIndexed { index, label ->
            val y = index * (cellPx + gapPx)
            val layout = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    color = MutabaahMubinColors.TextTertiary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(0f, y + cellPx / 2f - layout.size.height / 2f)
            )
        }

        weeks.forEachIndexed { weekIndex, week ->
            week.forEachIndexed { dayIndex, (_, count) ->
                val x = leftPx + weekIndex * (cellPx + gapPx)
                val y = dayIndex * (cellPx + gapPx)
                drawRoundRect(
                    color = statsHeatmapColor(count, totalRequired),
                    topLeft = Offset(x, y),
                    size = Size(cellPx, cellPx),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun HeatmapLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Sedikit",
            style = MaterialTheme.typography.labelSmall,
            color = MutabaahMubinColors.TextSecondary
        )
        Spacer(modifier = Modifier.width(5.dp))
        heatmapLegendColors().forEach { color ->
            Canvas(modifier = Modifier.size(12.dp)) {
                drawRoundRect(
                    color = color,
                    size = Size(12.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
        }
        Text(
            text = "Lengkap",
            style = MaterialTheme.typography.labelSmall,
            color = MutabaahMubinColors.TextSecondary
        )
    }
}

/** Keeps the original local date window and Sunday-to-Saturday grouping. */
internal fun buildHeatmapWeeks(data: List<Pair<String, Int>>): List<List<Pair<String, Int>>> {
    val weeks = mutableListOf<MutableList<Pair<String, Int>>>()
    var currentWeek = mutableListOf<Pair<String, Int>>()
    val startCalendar = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, -(89 + get(Calendar.DAY_OF_WEEK) - 1))
    }
    val formatter = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    val dataMap = data.toMap()

    for (index in 0 until 91) {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = startCalendar.timeInMillis
            add(Calendar.DAY_OF_MONTH, index)
        }
        val key = formatter.format(calendar.time)
        currentWeek.add(key to (dataMap[key] ?: 0))
        if (calendar.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY) {
            weeks.add(currentWeek)
            currentWeek = mutableListOf()
        }
    }
    if (currentWeek.isNotEmpty()) weeks.add(currentWeek)
    return weeks
}

internal fun statsHeatmapColor(count: Int, totalRequired: Int): Color {
    val percent = if (totalRequired > 0) count.toFloat() / totalRequired else 0f
    return when {
        count <= 0 -> Color(0xFFE9E8E2)
        percent < 0.25f -> Color(0xFFD8E9DC)
        percent < 0.5f -> Color(0xFFABD5B4)
        percent < 0.75f -> Color(0xFF659A74)
        percent < 1f -> MutabaahMubinColors.HeroMuted
        else -> MutabaahMubinColors.Gold
    }
}

private fun heatmapLegendColors(): List<Color> = listOf(
    Color(0xFFE9E8E2),
    Color(0xFFD8E9DC),
    Color(0xFFABD5B4),
    Color(0xFF659A74),
    MutabaahMubinColors.HeroMuted,
    MutabaahMubinColors.Gold
)

private fun loadWorshipStatsUiState(context: Context): WorshipStatsUiState {
    val heatmapData = loadHeatmapData(context)
    val totalRequired = MutabaahData.getAllItems().size
    return WorshipStatsUiState(
        heatmapData = heatmapData,
        totalRequired = totalRequired,
        activeDays = heatmapData.count { it.second > 0 },
        completeDays = heatmapData.count { it.second >= totalRequired }
    )
}

/** Reads the same ninety-day local store data used by the prior statistics screen. */
internal fun loadHeatmapData(context: Context): List<Pair<String, Int>> {
    val result = mutableListOf<Pair<String, Int>>()
    val timeZone = PrayerLocationStore.loadLocation(context)?.timeZone ?: TimeZone.getDefault()
    val formatter = SimpleDateFormat("yyyyMMdd", Locale.US).apply { this.timeZone = timeZone }
    val knownIds = MutabaahData.getAllItems().mapTo(mutableSetOf()) { it.id }
    for (index in 0 until 91) {
        val calendar = Calendar.getInstance(timeZone).apply { add(Calendar.DAY_OF_MONTH, -index) }
        val dateKey = formatter.format(calendar.time)
        val count = WorshipActivityStore.completedIds(context, dateKey).count { it in knownIds }
        if (count > 0) result.add(dateKey to count)
    }
    return result.reversed()
}
