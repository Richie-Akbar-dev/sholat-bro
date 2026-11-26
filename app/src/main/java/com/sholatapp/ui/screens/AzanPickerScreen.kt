package com.sholatapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.R
import com.sholatapp.azan.AzanPlayer
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object AzanPickerMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFA97C0E)
    val GoldSoft = Color(0xFFFFF8E7)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9EBE6)
    val Tile = Color(0xFFE8F0EA)
    val TileText = Color(0xFF1B4D3E)
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF89918D)
}

/** A service-free option model used by the visual picker surface and previews. */
internal data class AzanPickerOptionUi(
    val id: String,
    val name: String,
    val description: String
)

/**
 * Production wrapper for bundled, local Azan audio. It preserves the existing
 * preference keys, selection behavior, preview stop behavior, and first-run
 * completion semantics while delegating all visuals to [AzanPickerContent].
 */
@Composable
fun AzanPickerScreen(
    azanPlayer: AzanPlayer,
    onComplete: () -> Unit
) {
    val options = remember {
        AzanPlayer.ALL_AZAN_OPTIONS.map {
            AzanPickerOptionUi(
                id = it.id,
                name = it.name,
                description = it.description
            )
        }
    }
    val persistenceScope = rememberCoroutineScope()
    var selectedId by remember { mutableStateOf(AzanPlayer.DEFAULT_AZAN.id) }
    var hasUserSelectedId by remember { mutableStateOf(false) }
    var previewId by remember { mutableStateOf<String?>(null) }

    // The current option lives in local preferences, so defer its read until
    // after this composable has rendered its lightweight default shell.
    LaunchedEffect(azanPlayer) {
        val savedId = withContext(Dispatchers.IO) { azanPlayer.getSelectedAzanId() }
        if (!hasUserSelectedId) selectedId = savedId
    }

    // A preview must never outlive the picker, including when the system back
    // handler closes the Settings overlay.
    DisposableEffect(azanPlayer) {
        onDispose { azanPlayer.stopAzan() }
    }

    // Retains the original 20-second preview limit for bundled audio.
    LaunchedEffect(previewId) {
        if (previewId != null) {
            delay(20_000)
            azanPlayer.stopAzan()
            previewId = null
        }
    }

    AzanPickerContent(
        options = options,
        selectedId = selectedId,
        previewId = previewId,
        onSelect = { id ->
            azanPlayer.stopAzan()
            hasUserSelectedId = true
            selectedId = id
            previewId = null
        },
        onPreview = { id ->
            if (previewId == id) {
                azanPlayer.stopAzan()
                previewId = null
            } else {
                azanPlayer.stopAzan()
                azanPlayer.playPreview(id)
                previewId = id
            }
        },
        onConfirm = {
            azanPlayer.stopAzan()
            val selectedAtConfirmation = selectedId
            persistenceScope.launch {
                withContext(Dispatchers.IO) {
                    azanPlayer.setSelectedAzan(selectedAtConfirmation)
                }
                onComplete()
            }
        },
        onSkip = {
            azanPlayer.stopAzan()
            persistenceScope.launch {
                withContext(Dispatchers.IO) {
                    azanPlayer.markAzanPickerCompleted()
                }
                onComplete()
            }
        }
    )
}

/**
 * Calm Premium Utility visual surface. It takes plain option data and callbacks
 * only, allowing src/debug previews with no audio, preferences, ViewModel, GPS,
 * alarm, sensor, or production service.
 */
@Composable
internal fun AzanPickerContent(
    options: List<AzanPickerOptionUi>,
    selectedId: String,
    previewId: String?,
    onSelect: (String) -> Unit,
    onPreview: (String) -> Unit,
    onConfirm: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AzanPickerMubinColors.Canvas)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        AzanPickerHero(optionCount = options.size)

        Column(
            modifier = Modifier.padding(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = AzanPickerMubinColors.Card,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AzanPickerMubinColors.CardBorder),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        color = AzanPickerMubinColors.Tile,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = AzanPickerMubinColors.TileText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bacaan bawaan perangkat",
                            style = MaterialTheme.typography.titleSmall,
                            color = AzanPickerMubinColors.Hero,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Preview berhenti otomatis setelah 20 detik.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AzanPickerMubinColors.TextSecondary
                        )
                    }
                }
            }

            Text(
                text = "PILIHAN AZAN",
                style = MaterialTheme.typography.labelSmall,
                color = AzanPickerMubinColors.GoldDark,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                modifier = Modifier.padding(start = 2.dp, top = 4.dp)
            )

            options.forEach { option ->
                AzanOptionCard(
                    option = option,
                    isSelected = option.id == selectedId,
                    isPreviewing = option.id == previewId,
                    onSelect = { onSelect(option.id) },
                    onPreview = { onPreview(option.id) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = options.isNotEmpty(), onClick = onConfirm),
                color = if (options.isEmpty()) AzanPickerMubinColors.TextTertiary else AzanPickerMubinColors.Hero,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Simpan pilihan azan",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSkip),
                color = Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Lewati untuk saat ini",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = AzanPickerMubinColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AzanPickerHero(optionCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(AzanPickerMubinColors.Hero)
        ) {
            // Decorative pattern is intentionally restricted to the green hero.
            Image(
                painter = painterResource(R.drawable.mubin_ornament_pattern),
                contentDescription = null,
                colorFilter = ColorFilter.tint(AzanPickerMubinColors.Gold),
                contentScale = ContentScale.Crop,
                alpha = 0.04f,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Text(
                        text = "$optionCount BACAAN BAWAAN",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = AzanPickerMubinColors.Gold,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.55.sp
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "PILIH SUARA AZAN",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.75.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Pilih suara yang akan diputar saat waktu salat tiba.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.76f)
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .fillMaxWidth(),
            color = AzanPickerMubinColors.Card,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, AzanPickerMubinColors.CardBorder),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    color = AzanPickerMubinColors.GoldSoft,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = AzanPickerMubinColors.GoldDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengingat salat lokal",
                        style = MaterialTheme.typography.titleSmall,
                        color = AzanPickerMubinColors.Hero,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Pilihan dapat diubah kapan saja dari Pengaturan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AzanPickerMubinColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AzanOptionCard(
    option: AzanPickerOptionUi,
    isSelected: Boolean,
    isPreviewing: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val background = if (isSelected) AzanPickerMubinColors.Tile else AzanPickerMubinColors.Card
    val border = when {
        isSelected -> AzanPickerMubinColors.Hero
        isPreviewing -> AzanPickerMubinColors.Gold
        else -> AzanPickerMubinColors.CardBorder
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onSelect),
        colors = CardDefaults.cardColors(containerColor = background),
        shape = cardShape,
        border = BorderStroke(if (isSelected || isPreviewing) 2.dp else 1.dp, border),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 2.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) AzanPickerMubinColors.Hero else Color.Transparent)
                    .border(
                        width = 2.dp,
                        color = if (isSelected) AzanPickerMubinColors.Hero else AzanPickerMubinColors.TextTertiary,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AzanPickerMubinColors.Hero,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AzanPickerMubinColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .clickable(onClick = onPreview),
                color = if (isPreviewing) AzanPickerMubinColors.Hero else AzanPickerMubinColors.GoldSoft,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(
                    1.dp,
                    if (isPreviewing) AzanPickerMubinColors.Hero else AzanPickerMubinColors.Gold.copy(alpha = 0.42f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (isPreviewing) "Hentikan preview ${option.name}" else "Preview ${option.name}",
                        tint = if (isPreviewing) Color.White else AzanPickerMubinColors.GoldDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPreviewing) "Stop" else "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPreviewing) Color.White else AzanPickerMubinColors.GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
