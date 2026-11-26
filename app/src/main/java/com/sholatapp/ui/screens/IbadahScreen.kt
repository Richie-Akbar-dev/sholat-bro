package com.sholatapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sholatapp.model.MutabaahItem
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.viewmodel.MutabaahUiState
import com.sholatapp.viewmodel.MutabaahViewModel

/** Shared Calm Premium Utility tokens for the Mutaba'ah and Statistik surfaces. */
internal object MutabaahMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroMuted = Color(0xFF1B4D3E)
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFA97C0E)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val Divider = MubinColors.Divider
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF818A85)
    val Tile = Color(0xFFE8F0EA)
    val Success = Color(0xFF27734E)
    val SuccessSoft = Color(0xFFE8F4EC)
    val GoldSoft = Color(0xFFFFF5D8)
    val NeutralSoft = Color(0xFFF8F7F3)
}

enum class IbadahTab(val label: String, val icon: ImageVector) {
    MUTABAAH("Mutaba’ah", Icons.Default.List),
    STATS("Statistik", Icons.Default.BarChart)
}

/** Preview-safe representation of one existing Mutaba'ah source item. */
internal data class MutabaahChecklistItemUi(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val isSunnah: Boolean,
    val isCompleted: Boolean,
    val isSynchronized: Boolean
)

/** Rendering state only; production values continue to be owned by the ViewModel/store. */
internal data class MutabaahChecklistUiState(
    val completionPercent: Int,
    val completedCount: Int,
    val totalCount: Int,
    val streak: Int,
    val items: List<MutabaahChecklistItemUi>
)

@Composable
fun IbadahScreen(
    onBack: (() -> Unit)? = null,
    mutabaahViewModel: MutabaahViewModel = viewModel()
) {
    var selectedTab by remember { mutableStateOf(IbadahTab.MUTABAAH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MutabaahMubinColors.Canvas)
    ) {
        IbadahHero(onBack = onBack)
        IbadahTabs(
            selectedTab = selectedTab,
            onSelect = { selectedTab = it }
        )
        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                IbadahTab.MUTABAAH -> MutabaahContent(viewModel = mutabaahViewModel)
                IbadahTab.STATS -> StatsScreen(mutabaahViewModel = mutabaahViewModel)
            }
        }
    }
}

@Composable
internal fun IbadahHero(onBack: (() -> Unit)?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        colors = CardDefaults.cardColors(containerColor = MutabaahMubinColors.Hero),
        border = BorderStroke(1.dp, MutabaahMubinColors.HeroMuted.copy(alpha = 0.7f))
    ) {
        Box {
            MutabaahHeroOrnament(
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 192.dp, top = 2.dp)
            )
            Column(modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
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
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MUTABA’AH",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = "Catatan ibadah yang tersimpan di perangkat",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC7DBD1)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IbadahTabs(
    selectedTab: IbadahTab,
    onSelect: (IbadahTab) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        color = MutabaahMubinColors.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MutabaahMubinColors.CardBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            IbadahTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(tab) },
                    color = if (selected) MutabaahMubinColors.Hero else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (selected) Color.White else MutabaahMubinColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else MutabaahMubinColors.TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

// ==================== MUTABAAH CONTENT ====================
@Composable
private fun MutabaahContent(viewModel: MutabaahViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }

    MutabaahChecklistContent(
        state = uiState.toChecklistUiState(),
        onToggleItem = viewModel::toggleItem
    )
}

/** Stateless list surface for the local Mutaba'ah state and debug previews. */
@Composable
internal fun MutabaahChecklistContent(
    state: MutabaahChecklistUiState,
    onToggleItem: (String) -> Unit
) {
    val groupedItems = remember(state.items) { state.items.groupBy { it.categoryLabel } }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MutabaahMubinColors.Canvas),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            top = 2.dp,
            end = 16.dp,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MutabaahProgressCard(state = state)
        }
        groupedItems.forEach { (categoryLabel, items) ->
            item(key = "header_$categoryLabel") {
                MutabaahSectionHeader(
                    title = categoryLabel,
                    count = items.count { it.isCompleted },
                    total = items.size
                )
            }
            item(key = "group_$categoryLabel") {
                MutabaahGroupedCard(
                    items = items,
                    onToggleItem = onToggleItem
                )
            }
        }
    }
}

@Composable
private fun MutabaahProgressCard(state: MutabaahChecklistUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MutabaahMubinColors.Card),
        border = BorderStroke(1.dp, MutabaahMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(17.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                MutabaahSoftIconTile(
                    icon = Icons.Default.CheckCircle,
                    tint = MutabaahMubinColors.Hero,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Langkah hari ini",
                        style = MaterialTheme.typography.titleMedium,
                        color = MutabaahMubinColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = mutabaahProgressDescription(state.completedCount, state.totalCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutabaahMubinColors.TextSecondary
                    )
                }
                Surface(
                    color = MutabaahMubinColors.GoldSoft,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${state.completionPercent.coerceIn(0, 100)}%",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MutabaahMubinColors.GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { mutabaahProgressFraction(state.completionPercent) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MutabaahMubinColors.Hero,
                trackColor = MutabaahMubinColors.Tile
            )
            Spacer(modifier = Modifier.height(15.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MutabaahMetric(
                    modifier = Modifier.weight(1f),
                    value = "${state.completedCount}/${state.totalCount}",
                    label = "Selesai"
                )
                MutabaahMetric(
                    modifier = Modifier.weight(1f),
                    value = "${state.streak}",
                    label = "Hari lengkap"
                )
            }
        }
    }
}

@Composable
private fun MutabaahMetric(
    modifier: Modifier,
    value: String,
    label: String
) {
    Surface(
        modifier = modifier,
        color = MutabaahMubinColors.NeutralSoft,
        shape = RoundedCornerShape(13.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MutabaahMubinColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutabaahMubinColors.TextSecondary
            )
        }
    }
}

@Composable
private fun MutabaahSectionHeader(
    title: String,
    count: Int,
    total: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MutabaahMubinColors.Hero,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "$count/$total",
            style = MaterialTheme.typography.labelMedium,
            color = MutabaahMubinColors.TextSecondary
        )
    }
}

@Composable
private fun MutabaahGroupedCard(
    items: List<MutabaahChecklistItemUi>,
    onToggleItem: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MutabaahMubinColors.Card),
        border = BorderStroke(1.dp, MutabaahMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            items.forEachIndexed { index, item ->
                MutabaahItemRow(
                    item = item,
                    onClick = { onToggleItem(item.id) }
                )
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        color = MutabaahMubinColors.Divider,
                        modifier = Modifier.padding(start = 62.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MutabaahItemRow(
    item: MutabaahChecklistItemUi,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !item.isSynchronized, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(29.dp),
            shape = CircleShape,
            color = if (item.isCompleted) MutabaahMubinColors.Hero else Color.Transparent,
            border = BorderStroke(
                1.5.dp,
                if (item.isCompleted) MutabaahMubinColors.Hero else Color(0xFFC7CEC9)
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (item.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selesai",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (item.isCompleted) MutabaahMubinColors.Hero else MutabaahMubinColors.TextPrimary,
                fontWeight = if (item.isCompleted) FontWeight.SemiBold else FontWeight.Medium
            )
            if (item.isSynchronized) {
                Text(
                    text = "Tersinkron otomatis",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutabaahMubinColors.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (item.isSunnah) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = MutabaahMubinColors.GoldSoft,
                shape = RoundedCornerShape(9.dp)
            ) {
                Text(
                    text = "Sunnah",
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutabaahMubinColors.GoldDark,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MutabaahSoftIconTile(
    icon: ImageVector,
    tint: Color,
    size: androidx.compose.ui.unit.Dp
) {
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = MutabaahMubinColors.Tile
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

@Composable
private fun MutabaahHeroOrnament(modifier: Modifier = Modifier) {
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

private fun MutabaahUiState.toChecklistUiState(): MutabaahChecklistUiState =
    MutabaahChecklistUiState(
        completionPercent = completionPercent,
        completedCount = completedIds.size,
        totalCount = allItems.size,
        streak = streak,
        items = allItems.map { it.toChecklistItemUi(completedIds, synchronizedItemIds) }
    )

private fun MutabaahItem.toChecklistItemUi(
    completedIds: Set<String>,
    synchronizedItemIds: Set<String>
): MutabaahChecklistItemUi = MutabaahChecklistItemUi(
    id = id,
    title = title,
    categoryLabel = category.displayName,
    isSunnah = isSunnah,
    isCompleted = id in completedIds,
    isSynchronized = id in synchronizedItemIds
)

internal fun mutabaahProgressFraction(percent: Int): Float = percent.coerceIn(0, 100) / 100f

internal fun mutabaahProgressDescription(completed: Int, total: Int): String = when {
    total <= 0 -> "Daftar ibadah sedang disiapkan"
    completed <= 0 -> "Pilih amalan yang ingin Anda catat hari ini"
    completed >= total -> "Semua catatan hari ini sudah lengkap"
    else -> "$completed dari $total amalan telah tercatat"
}
