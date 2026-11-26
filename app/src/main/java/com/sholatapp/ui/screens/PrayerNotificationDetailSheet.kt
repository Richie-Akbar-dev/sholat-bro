package com.sholatapp.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.notification.NotificationHelper
import com.sholatapp.notification.NotificationHistoryItem
import com.sholatapp.ui.theme.MubinColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private object PrayerNotificationMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFA97C0E)
    val GoldSoft = Color(0xFFFFF5D8)
    val Card = MubinColors.SurfaceCard
    val CardSoft = Color(0xFFF4F1E9)
    val CardBorder = Color(0xFFE3DED2)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF7E8781)
    val Tile = Color(0xFFE8F0EA)
    val Success = Color(0xFF27734E)
    val SuccessSoft = Color(0xFFE8F4EC)
}

/** Structured detail survives notification copy changes and legacy history rows. */
data class PrayerNotificationDetail(
    val prayerName: String,
    val prayerTime: String,
    val title: String,
    val type: String,
    val timestampMillis: Long
) {
    val isPreparation: Boolean
        get() = type == "prep"
}

internal data class PrayerFadhilah(
    val title: String,
    val arabic: String,
    val translation: String,
    val reference: String
)

/** Converts a persisted local history row into an actionable salat detail. */
internal fun prayerNotificationDetailFromHistory(item: NotificationHistoryItem): PrayerNotificationDetail {
    return PrayerNotificationDetail(
        prayerName = item.prayerName?.takeIf { it.isNotBlank() }
            ?: inferPrayerName(item.title, item.message),
        prayerTime = item.prayerTime?.takeIf { it.isNotBlank() }
            ?: inferPrayerTime(item.title, item.message),
        title = item.title,
        type = item.type,
        timestampMillis = item.timestampMillis
    )
}

/** Reads the explicit extras placed on real Android prayer notifications. */
internal fun prayerNotificationDetailFromIntent(intent: Intent?): PrayerNotificationDetail? {
    if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_PRAYER_DETAIL, false) != true) return null
    return PrayerNotificationDetail(
        prayerName = intent.getStringExtra(NotificationHelper.EXTRA_PRAYER_NAME).orEmpty().ifBlank { "Salat" },
        prayerTime = intent.getStringExtra(NotificationHelper.EXTRA_PRAYER_TIME).orEmpty().ifBlank { "—" },
        title = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_TITLE).orEmpty().ifBlank {
            "Waktu Salat"
        },
        type = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_TYPE).orEmpty().ifBlank { "prayer" },
        timestampMillis = intent.getLongExtra(
            NotificationHelper.EXTRA_NOTIFICATION_TIMESTAMP,
            System.currentTimeMillis()
        )
    )
}

internal fun prayerFadhilahFor(prayerName: String): PrayerFadhilah {
    return if (prayerName.equals("Subuh", ignoreCase = true) ||
        prayerName.equals("Ashar", ignoreCase = true)
    ) {
        PrayerFadhilah(
            title = "Hadis Fadhilah ${prayerName.ifBlank { "Salat" }}",
            arabic = "مَنْ صَلَّى الْبَرْدَيْنِ دَخَلَ الْجَنَّةَ",
            translation = "Barangsiapa yang mengerjakan salat di dua waktu dingin, Subuh dan Ashar, maka ia akan masuk surga.",
            reference = "HR. Bukhari no. 574 & Muslim no. 635"
        )
    } else {
        PrayerFadhilah(
            title = "Hadis Fadhilah Salat Berjamaah",
            arabic = "صَلَاةُ الْجَمَاعَةِ أَفْضَلُ مِنْ صَلَاةِ الْفَذِّ بِسَبْعٍ وَعِشْرِينَ دَرَجَةً",
            translation = "Salat berjamaah lebih utama daripada salat sendirian dengan dua puluh tujuh derajat.",
            reference = "HR. Bukhari no. 645"
        )
    }
}

/**
 * Calm local detail sheet for an actual prayer or preparation notification.
 * Its journal shortcut is intentionally a callback so MainActivity can open
 * the real Mutaba'ah editor rather than a decorative, disconnected status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PrayerNotificationDetailSheet(
    detail: PrayerNotificationDetail,
    mosqueName: String,
    timeZoneId: String,
    onDismiss: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val fadhilah = remember(detail.prayerName) { prayerFadhilahFor(detail.prayerName) }

    LaunchedEffect(timeZoneId) {
        while (true) {
            val currentMillis = System.currentTimeMillis()
            nowMillis = currentMillis
            val nextSecondMillis = (currentMillis / 1_000L + 1L) * 1_000L
            delay((nextSecondMillis - currentMillis).coerceAtLeast(1L))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = PrayerNotificationMubinColors.Canvas,
        contentColor = PrayerNotificationMubinColors.TextPrimary,
        dragHandle = {
            Surface(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 40.dp, height = 4.dp),
                color = PrayerNotificationMubinColors.CardBorder,
                shape = CircleShape
            ) {}
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("prayer_notification_detail_sheet")
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 5.dp, end = 16.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrayerNotificationSheetHero(
                detail = detail,
                mosqueName = mosqueName,
                realtimeLabel = formatPrayerNotificationClock(nowMillis, timeZoneId)
            )
            PrayerMotivationCard(
                detail = detail,
                fadhilah = fadhilah,
                onOpenJournal = onOpenJournal
            )
        }
    }
}

@Composable
private fun PrayerNotificationSheetHero(
    detail: PrayerNotificationDetail,
    mosqueName: String,
    realtimeLabel: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = if (detail.isPreparation) PrayerNotificationMubinColors.GoldSoft else PrayerNotificationMubinColors.Tile,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                1.dp,
                if (detail.isPreparation) PrayerNotificationMubinColors.Gold.copy(alpha = 0.48f)
                else PrayerNotificationMubinColors.Hero.copy(alpha = 0.14f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = if (detail.isPreparation) PrayerNotificationMubinColors.GoldDark else PrayerNotificationMubinColors.Hero,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (detail.isPreparation) "PENGINGAT PERSIAPAN" else "WAKTU SALAT · AZAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (detail.isPreparation) PrayerNotificationMubinColors.GoldDark else PrayerNotificationMubinColors.Hero,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            modifier = Modifier.size(76.dp),
            color = PrayerNotificationMubinColors.Card,
            shape = CircleShape,
            border = BorderStroke(1.dp, PrayerNotificationMubinColors.Gold.copy(alpha = 0.38f)),
            shadowElevation = 2.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.size(58.dp),
                    color = PrayerNotificationMubinColors.GoldSoft,
                    shape = CircleShape
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = PrayerNotificationMubinColors.GoldDark,
                            modifier = Modifier.size(29.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = prayerDetailTitle(detail),
            style = MaterialTheme.typography.titleLarge,
            color = PrayerNotificationMubinColors.Hero,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                tint = PrayerNotificationMubinColors.GoldDark,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "${detail.prayerTime} · sekarang $realtimeLabel",
                style = MaterialTheme.typography.labelMedium,
                color = PrayerNotificationMubinColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = PrayerNotificationMubinColors.Hero,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Masjid/area lokal · $mosqueName",
                style = MaterialTheme.typography.bodySmall,
                color = PrayerNotificationMubinColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PrayerMotivationCard(
    detail: PrayerNotificationDetail,
    fadhilah: PrayerFadhilah,
    onOpenJournal: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PrayerNotificationMubinColors.Card,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, PrayerNotificationMubinColors.CardBorder),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = prayerMotivation(detail),
                style = MaterialTheme.typography.bodyMedium,
                color = PrayerNotificationMubinColors.TextPrimary,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            PrayerFadhilahCard(fadhilah = fadhilah)
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_mutabaah_journal")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenJournal),
                color = PrayerNotificationMubinColors.CardSoft,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, PrayerNotificationMubinColors.CardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        color = PrayerNotificationMubinColors.Tile,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.EventAvailable,
                                contentDescription = null,
                                tint = PrayerNotificationMubinColors.Hero,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jurnal Harian",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrayerNotificationMubinColors.TextSecondary
                        )
                        Text(
                            text = "Status Mutaba’ah",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrayerNotificationMubinColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Buka Jurnal Harian dan Mutaba’ah",
                        tint = PrayerNotificationMubinColors.Hero,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerFadhilahCard(fadhilah: PrayerFadhilah) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PrayerNotificationMubinColors.CardSoft,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, PrayerNotificationMubinColors.CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = PrayerNotificationMubinColors.GoldDark,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = fadhilah.title.uppercase(Locale("id", "ID")),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrayerNotificationMubinColors.GoldDark,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.45.sp
                )
                Text(
                    text = "❝",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrayerNotificationMubinColors.Gold.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = fadhilah.arabic,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                color = PrayerNotificationMubinColors.Hero,
                textAlign = TextAlign.End,
                lineHeight = 31.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "“${fadhilah.translation}”",
                style = MaterialTheme.typography.bodySmall,
                color = PrayerNotificationMubinColors.TextPrimary,
                fontStyle = FontStyle.Italic,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = fadhilah.reference,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = PrayerNotificationMubinColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    color = PrayerNotificationMubinColors.SuccessSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PrayerNotificationMubinColors.Success.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = PrayerNotificationMubinColors.Success,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Shahih",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrayerNotificationMubinColors.Success,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

internal fun prayerDetailTitle(detail: PrayerNotificationDetail): String = when {
    detail.isPreparation -> "Persiapan Salat ${detail.prayerName}"
    detail.prayerName == "Salat" && detail.title.isNotBlank() -> detail.title
    else -> "Waktu Salat ${detail.prayerName} Telah Tiba"
}

internal fun prayerMotivation(detail: PrayerNotificationDetail): String = if (detail.isPreparation) {
    "Waktu ${detail.prayerName} akan tiba pukul ${detail.prayerTime}. Sempurnakan persiapan dengan tenang: berwudhu, menata niat, lalu berangkat bila memungkinkan."
} else {
    "Mari sejenak hentikan rutinitas dan tunaikan salat ${detail.prayerName} dengan khusyuk. Jadikan panggilan ini ruang untuk menenangkan hati dan memperbarui niat."
}

internal fun formatPrayerNotificationClock(nowMillis: Long, timeZoneId: String): String =
    SimpleDateFormat("HH:mm z", Locale("id", "ID")).apply {
        timeZone = TimeZone.getTimeZone(timeZoneId)
    }.format(Date(nowMillis))

private fun inferPrayerName(title: String, message: String): String {
    val source = "$title $message"
    return listOf("Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya")
        .firstOrNull { source.contains(it, ignoreCase = true) }
        ?: "Salat"
}

private fun inferPrayerTime(title: String, message: String): String {
    val source = "$title $message"
    return Regex("\\b([01]?\\d|2[0-3]):[0-5]\\d\\b")
        .find(source)
        ?.value
        ?: "—"
}
