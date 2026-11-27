package com.sholatapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.notification.NotificationHistoryItem
import com.sholatapp.notification.NotificationHistoryStore
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object NotificationMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroMuted = Color(0xFF1B4D3E)
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFA97C0E)
    val HeroTextMuted = Color(0xFFC7DBD1)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val Tile = Color(0xFFE8F0EA)
    val GoldSoft = Color(0xFFFFF5D8)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF818A85)
}

/** Shows prayer and preparation notifications recorded on this device. */
@Composable
fun NotificationHistoryScreen(
    onBack: () -> Unit,
    onOpenPrayerDetail: (PrayerNotificationDetail) -> Unit = {}
) {
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<NotificationHistoryItem>>(emptyList()) }
    var timestampLabels by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    val storageScope = rememberCoroutineScope()

    // JSON history parsing, timezone lookup, and timestamp formatting can all
    // touch local preferences. Prepare one immutable render snapshot on IO
    // rather than doing that work once per visible LazyColumn row.
    LaunchedEffect(context, refreshKey) {
        val snapshot = withContext(Dispatchers.IO) {
            val records = NotificationHistoryStore.load(context)
            records to records.associate { item ->
                item.id to NotificationHistoryStore.formatTimestamp(context, item.timestampMillis)
            }
        }
        items = snapshot.first
        timestampLabels = snapshot.second
    }

    NotificationHistoryContent(
        items = items,
        timestampLabel = { item -> timestampLabels[item.id].orEmpty() },
        onBack = onBack,
        onClear = {
            storageScope.launch {
                withContext(Dispatchers.IO) { NotificationHistoryStore.clear(context) }
                refreshKey++
            }
        },
        onOpenPrayerDetail = onOpenPrayerDetail
    )
}

/**
 * Stateless presentation boundary for the local notification archive. Store
 * reads, timestamp formatting, and clearing remain in [NotificationHistoryScreen].
 */
@Composable
internal fun NotificationHistoryContent(
    items: List<NotificationHistoryItem>,
    timestampLabel: (NotificationHistoryItem) -> String,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onOpenPrayerDetail: (PrayerNotificationDetail) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NotificationMubinColors.Canvas)
    ) {
        NotificationHistoryHero(
            itemCount = items.size,
            onBack = onBack,
            onClear = onClear
        )

        if (items.isEmpty()) {
            NotificationHistoryEmpty(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Catatan terbaru",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = NotificationMubinColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = notificationHistoryCountLabel(items.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = NotificationMubinColors.TextSecondary
                        )
                    }
                }
                items(items, key = { it.id }) { item ->
                    NotificationHistoryItemCard(
                        item = item,
                        timestampLabel = timestampLabel(item),
                        onClick = { onOpenPrayerDetail(prayerNotificationDetailFromHistory(item)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationHistoryHero(
    itemCount: Int,
    onBack: () -> Unit,
    onClear: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        colors = CardDefaults.cardColors(containerColor = NotificationMubinColors.Hero),
        border = BorderStroke(1.dp, NotificationMubinColors.HeroMuted)
    ) {
        Box {
            Image(
                painter = painterResource(R.drawable.mubin_ornament_pattern),
                contentDescription = null,
                colorFilter = ColorFilter.tint(NotificationMubinColors.Gold),
                contentScale = ContentScale.Crop,
                alpha = 0.04f,
                modifier = Modifier.matchParentSize()
            )
            Column(modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeroIconButton(
                        icon = Icons.Default.ArrowBack,
                        contentDescription = "Kembali",
                        onClick = onBack
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RIWAYAT NOTIFIKASI",
                            style = MaterialTheme.typography.titleMedium,
                            color = NotificationMubinColors.Gold,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        )
                        Text(
                            text = "Pengingat salat yang dibuat oleh aplikasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = NotificationMubinColors.HeroTextMuted
                        )
                    }
                    if (itemCount > 0) {
                        HeroIconButton(
                            icon = Icons.Default.DeleteOutline,
                            contentDescription = "Hapus riwayat notifikasi",
                            onClick = onClear
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = NotificationMubinColors.Gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = notificationHistoryCountLabel(itemCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "tersimpan lokal",
                            style = MaterialTheme.typography.labelSmall,
                            color = NotificationMubinColors.HeroTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.size(38.dp),
        shape = RoundedCornerShape(13.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun NotificationHistoryEmpty(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NotificationMubinColors.Card),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, NotificationMubinColors.CardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(50.dp),
                    shape = CircleShape,
                    color = NotificationMubinColors.Tile
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = NotificationMubinColors.Hero,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Belum ada riwayat notifikasi.",
                    style = MaterialTheme.typography.titleSmall,
                    color = NotificationMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Pengingat salat dan persiapan berikutnya akan muncul di sini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NotificationMubinColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun NotificationHistoryItemCard(
    item: NotificationHistoryItem,
    timestampLabel: String,
    onClick: () -> Unit
) {
    val isPrayer = item.type == "prayer"
    val icon = if (isPrayer) Icons.Default.AccessTime else Icons.Default.NotificationsActive
    val iconTint = if (isPrayer) NotificationMubinColors.Hero else NotificationMubinColors.Gold
    val iconContainer = if (isPrayer) NotificationMubinColors.Tile else NotificationMubinColors.GoldSoft

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = NotificationMubinColors.Card),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NotificationMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(14.dp),
                color = iconContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = item.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        color = NotificationMubinColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = if (isPrayer) NotificationMubinColors.Tile else NotificationMubinColors.GoldSoft,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = notificationHistoryTypeLabel(item.type),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPrayer) NotificationMubinColors.Hero else NotificationMubinColors.GoldDark,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = item.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = NotificationMubinColors.TextSecondary,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 5.dp)
                )
                Text(
                    text = timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = NotificationMubinColors.TextTertiary,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = "Ketuk untuk detail & jurnal",
                    style = MaterialTheme.typography.labelSmall,
                    color = NotificationMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

internal fun notificationHistoryCountLabel(count: Int): String = when (count.coerceAtLeast(0)) {
    0 -> "Belum ada catatan"
    1 -> "1 catatan lokal"
    else -> "$count catatan lokal"
}

internal fun notificationHistoryTypeLabel(type: String): String =
    if (type == "prayer") "Waktu salat" else "Persiapan"
