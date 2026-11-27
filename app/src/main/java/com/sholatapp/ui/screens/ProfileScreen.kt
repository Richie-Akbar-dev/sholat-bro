package com.sholatapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.LocalProfileStore
import com.sholatapp.data.LocalProfileSummary
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object ProfileMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroMuted = Color(0xFF1B4D3E)
    val Gold = MubinColors.SoftGold
    val GoldSoft = Color(0xFFFFF5D8)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val Tile = Color(0xFFE8F0EA)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF818A85)
}

/**
 * A local-only profile: no account, server, or cloud sync is involved. The
 * summary scan runs on Dispatchers.IO because it can inspect long histories.
 */
@Composable
fun ProfileScreen(
    userName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var summary by remember { mutableStateOf<LocalProfileSummary?>(null) }

    LaunchedEffect(context) {
        summary = withContext(Dispatchers.IO) { LocalProfileStore.load(context) }
    }

    ProfileScreenContent(
        userName = userName,
        summary = summary,
        onBack = onBack
    )
}

/** Stateless profile visual boundary for previews and future local caches. */
@Composable
internal fun ProfileScreenContent(
    userName: String,
    summary: LocalProfileSummary?,
    onBack: () -> Unit
) {
    val displayName = profileDisplayName(userName)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfileMubinColors.Canvas)
            .verticalScroll(rememberScrollState())
    ) {
        ProfileHero(
            displayName = displayName,
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(start = 16.dp, top = 18.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Ringkasan ibadah lokal",
                style = MaterialTheme.typography.titleMedium,
                color = ProfileMubinColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Dihitung dari catatan yang tersimpan di perangkat ini.",
                style = MaterialTheme.typography.bodySmall,
                color = ProfileMubinColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileMetricCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.MenuBook,
                    value = summary?.totalKhatam?.toString() ?: "—",
                    label = "Total khatam",
                    accent = ProfileMubinColors.Hero
                )
                ProfileMetricCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Brightness3,
                    value = summary?.totalFastingDays?.toString() ?: "—",
                    label = "Puasa tercatat",
                    accent = ProfileMubinColors.Gold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileMetricCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.CheckCircle,
                    value = summary?.mutabaahStreak?.toString() ?: "—",
                    label = "Streak Mutaba’ah",
                    accent = ProfileMubinColors.HeroMuted
                )
                ProfileMetricCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.MenuBook,
                    value = summary?.tilawahStreak?.toString() ?: "—",
                    label = "Streak Tilawah",
                    accent = ProfileMubinColors.Gold
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ProfileMubinColors.Card),
                border = BorderStroke(1.dp, ProfileMubinColors.CardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(17.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            color = ProfileMubinColors.GoldSoft,
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = Color(0xFFA97C0E),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Konsistensi Tilawah",
                                style = MaterialTheme.typography.titleSmall,
                                color = ProfileMubinColors.Hero,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = profileTilawahStatus(summary?.tilawahStreak),
                                style = MaterialTheme.typography.bodySmall,
                                color = ProfileMubinColors.TextSecondary
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = ProfileMubinColors.Hero,
                border = BorderStroke(1.dp, ProfileMubinColors.HeroMuted)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = ProfileMubinColors.Gold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Privasi tetap milikmu",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Nama, statistik, pilihan, dan riwayat ibadah ini hanya disimpan secara lokal. Tidak ada akun atau sinkronisasi cloud.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC7DBD1),
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHero(
    displayName: String,
    onBack: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        color = ProfileMubinColors.Hero,
        border = BorderStroke(1.dp, ProfileMubinColors.HeroMuted)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 15.dp, end = 16.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "PROFIL LOKAL",
                    style = MaterialTheme.typography.titleMedium,
                    color = ProfileMubinColors.Gold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
            Spacer(modifier = Modifier.height(19.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(ProfileMubinColors.Gold),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.first().uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = ProfileMubinColors.Hero,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(13.dp))
                Column {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Catatan ibadah pribadi di perangkat ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC7DBD1)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMetricCard(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ProfileMubinColors.Card),
        border = BorderStroke(1.dp, ProfileMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(29.dp),
                color = accent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = ProfileMubinColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ProfileMubinColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun profileDisplayName(userName: String): String = userName.trim().ifBlank { "Pengguna Mubin" }

internal fun profileTilawahStatus(streak: Int?): String = when (streak) {
    null -> "Memuat progres Tilawah lokal…"
    0 -> "Belum ada streak Tilawah yang tercatat"
    1 -> "1 hari Tilawah berturut-turut"
    else -> "$streak hari Tilawah berturut-turut"
}
