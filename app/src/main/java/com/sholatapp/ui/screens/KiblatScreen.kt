package com.sholatapp.ui.screens

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.ui.theme.MubinColors
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private object KiblatColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroMuted = Color(0xFF1B4D3E)
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFFA97C0E)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val TextTertiary = Color(0xFF7B8580)
    val Tile = Color(0xFFE8F0EA)
    val Success = Color(0xFF1B5E49)
    val SuccessSoft = Color(0xFFE7F2EC)
    val SuccessBorder = Color(0xFFD2E5D9)
    val CompassLine = Color(0xFF69716E)
    val CompassSoft = Color(0xFFF6F7F3)
}

internal data class KiblatDisplayData(
    val latitude: Double,
    val longitude: Double,
    val locationName: String,
    val qiblaBearing: Double,
    val distanceKm: Double,
    val azimuth: Float
)

/** A preview-safe snapshot of the existing local compass state. */
internal data class KiblatCompassUiState(
    val isAvailable: Boolean,
    val needsCalibration: Boolean,
    val statusLabel: String,
    val statusDescription: String
)

/**
 * Qibla guidance retains the existing bearing formula and live local sensor
 * pipeline. Only the presentation below is Calm Premium Utility.
 */
@Composable
fun KiblatScreen(
    context: Context,
    latitude: Double,
    longitude: Double,
    locationName: String,
    isLocationAvailable: Boolean,
    onRefreshLocation: () -> Unit,
    onBack: () -> Unit
) {
    // Do not replace or adjust the established Kaabah bearing calculation.
    val qiblaDirection = remember(latitude, longitude, isLocationAvailable) {
        if (isLocationAvailable) PrayerCalculator.calculateQiblaDirection(latitude, longitude) else 0.0
    }
    val distanceKm = remember(latitude, longitude, isLocationAvailable) {
        if (isLocationAvailable) calculateDistanceToMecca(latitude, longitude) else 0.0
    }
    // This helper preserves rotation-vector priority, accelerometer/magnetometer
    // fallback, declination, display remapping, smoothing, and lifecycle work.
    val compass = if (isLocationAvailable) {
        rememberCompassHeading(context, latitude, longitude)
    } else {
        CompassReading()
    }
    val compassUiState = KiblatCompassUiState(
        isAvailable = compass.azimuth != null,
        needsCalibration = compass.needsCalibration,
        statusLabel = compassStatusTitle(compass),
        statusDescription = compassStatusSubtitle(compass)
    )

    KiblatScreenContent(
        data = KiblatDisplayData(
            latitude = latitude,
            longitude = longitude,
            locationName = locationName,
            qiblaBearing = qiblaDirection,
            distanceKm = distanceKm,
            azimuth = compass.azimuth ?: 0f
        ),
        isLocationAvailable = isLocationAvailable,
        compassUiState = compassUiState,
        isLoadingLocation = false,
        onRefreshLocation = onRefreshLocation,
        onBack = onBack
    )
}

/**
 * Stateless visual boundary used by production and debug previews. It does not
 * create a location request, sensor listener, or platform service.
 */
@Composable
internal fun KiblatScreenContent(
    data: KiblatDisplayData,
    isLocationAvailable: Boolean,
    compassUiState: KiblatCompassUiState,
    isLoadingLocation: Boolean,
    onRefreshLocation: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KiblatColors.Canvas)
            .verticalScroll(rememberScrollState())
    ) {
        KiblatHero(
            locationName = data.locationName,
            distanceKm = data.distanceKm,
            isLocationAvailable = isLocationAvailable,
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isLocationAvailable) {
                KiblatLocationUnavailable(
                    isLoading = isLoadingLocation,
                    onRefreshLocation = onRefreshLocation
                )
            } else {
                KiblatCompassCard(
                    qiblaBearing = data.qiblaBearing,
                    deviceAzimuth = data.azimuth
                )
                KiblatCalibrationCard(compassUiState = compassUiState)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KiblatInfoCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.MyLocation,
                        label = "Arah Kiblat",
                        value = formatBearing(data.qiblaBearing),
                        detail = bearingDirection(data.qiblaBearing)
                    )
                    KiblatInfoCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.LocationOn,
                        label = "Jarak ke Ka’bah",
                        value = formatDistance(data.distanceKm),
                        detail = "Makkah Al-Mukarramah"
                    )
                }
                KiblatGuidanceCard()
            }
        }
    }
}

@Composable
private fun KiblatHero(
    locationName: String,
    distanceKm: Double,
    isLocationAvailable: Boolean,
    onBack: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        colors = CardDefaults.cardColors(containerColor = KiblatColors.Hero),
        border = BorderStroke(1.dp, KiblatColors.HeroMuted.copy(alpha = 0.72f))
    ) {
        Box {
            HeroOrnament(
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 186.dp, top = 2.dp)
            )
            Column(
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                            text = "KIBLAT",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "Penunjuk arah Ka’bah",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC7DBD1)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = KiblatColors.Gold,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = kiblatLocationSummary(locationName, distanceKm, isLocationAvailable),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KiblatLocationUnavailable(
    isLoading: Boolean,
    onRefreshLocation: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = KiblatColors.Card),
        border = BorderStroke(1.dp, KiblatColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SoftIconTile(icon = Icons.Default.LocationOn, tint = KiblatColors.Hero)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Lokasi diperlukan untuk arah Kiblat",
                style = MaterialTheme.typography.titleMedium,
                color = KiblatColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Izinkan atau perbarui lokasi perangkat agar arah dan jarak dihitung dari posisi Anda.",
                style = MaterialTheme.typography.bodySmall,
                color = KiblatColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRefreshLocation,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KiblatColors.Hero,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isLoading) "Memperbarui lokasi" else "Perbarui lokasi")
            }
        }
    }
}

@Composable
private fun KiblatCompassCard(
    qiblaBearing: Double,
    deviceAzimuth: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = KiblatColors.Card),
        border = BorderStroke(1.dp, KiblatColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            KiblatCompassCanvas(
                qiblaBearing = qiblaBearing.toFloat(),
                deviceAzimuth = deviceAzimuth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(278.dp)
            )
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter),
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, Color(0xFFE8E3D7)),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = "KIBLAT ${formatBearing(qiblaBearing)}",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = KiblatColors.GoldDark,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
private fun KiblatCalibrationCard(compassUiState: KiblatCompassUiState) {
    val isReady = compassUiState.isAvailable && !compassUiState.needsCalibration
    val message = when {
        !compassUiState.isAvailable -> "Kompas belum menerima arah dari sensor perangkat"
        compassUiState.needsCalibration -> "Akurasi kompas rendah. Jauhkan dari logam atau magnet, lalu gerakkan membentuk angka 8."
        else -> "Putar perangkat hingga jarum sejajar tanda hijau"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isReady) KiblatColors.SuccessSoft else Color(0xFFFFF4DF),
        border = BorderStroke(
            1.dp,
            if (isReady) KiblatColors.SuccessBorder else Color(0xFFEFD6A5)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(28.dp),
                shape = CircleShape,
                color = if (isReady) KiblatColors.Success else Color(0xFF8C6306)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isReady) Icons.Default.Check else Icons.Default.Info,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = KiblatColors.TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                if (compassUiState.isAvailable) {
                    Text(
                        text = "${compassUiState.statusLabel} · ${compassUiState.statusDescription}",
                        style = MaterialTheme.typography.labelSmall,
                        color = KiblatColors.TextSecondary,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KiblatInfoCard(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    detail: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = KiblatColors.Card),
        border = BorderStroke(1.dp, KiblatColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoftIconTile(icon = icon, tint = KiblatColors.Hero, size = 30.dp, iconSize = 16.dp)
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = KiblatColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = KiblatColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = KiblatColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KiblatGuidanceCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = KiblatColors.Card),
        border = BorderStroke(1.dp, KiblatColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.Top
        ) {
            SoftIconTile(icon = Icons.Default.Info, tint = KiblatColors.Hero, size = 31.dp, iconSize = 17.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Letakkan perangkat datar, jauhkan dari benda logam, lalu gerakkan membentuk angka 8 untuk kalibrasi.",
                style = MaterialTheme.typography.bodySmall,
                color = KiblatColors.TextSecondary,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
private fun SoftIconTile(
    icon: ImageVector,
    tint: Color,
    size: Dp = 38.dp,
    iconSize: Dp = 20.dp
) {
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = KiblatColors.Tile
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun HeroOrnament(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val color = Color.White.copy(alpha = 0.045f)
        val side = size.minDimension / 4f
        for (row in 0..3) {
            for (column in 0..3) {
                val center = Offset(
                    x = column * side + side * 0.45f,
                    y = row * side + side * 0.43f
                )
                rotate(45f, center) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(center.x - side * 0.28f, center.y - side * 0.28f),
                        size = Size(side * 0.56f, side * 0.56f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun KiblatCompassCanvas(
    qiblaBearing: Float,
    deviceAzimuth: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = minOf(size.width, size.height) / 2f - 12.dp.toPx()
        val outerRadius = radius
        val ringRadius = radius - 12.dp.toPx()
        val labelRadius = radius - 29.dp.toPx()
        val needleLength = radius * 0.67f

        drawCircle(KiblatColors.CompassSoft, outerRadius, center)
        drawCircle(
            color = Color(0xFFE3ECE6),
            radius = outerRadius,
            center = center,
            style = Stroke(width = 6.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFE8D8A9),
            radius = ringRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFE4E1D8),
            radius = radius * 0.58f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        for (index in 0 until 72) {
            val degrees = index * 5f - deviceAzimuth - 90f
            val radians = Math.toRadians(degrees.toDouble())
            val isCardinal = index % 18 == 0
            val isMinorCardinal = index % 9 == 0
            val startRadius = ringRadius - when {
                isCardinal -> 16.dp.toPx()
                isMinorCardinal -> 10.dp.toPx()
                else -> 6.dp.toPx()
            }
            val start = Offset(
                center.x + cos(radians).toFloat() * startRadius,
                center.y + sin(radians).toFloat() * startRadius
            )
            val end = Offset(
                center.x + cos(radians).toFloat() * ringRadius,
                center.y + sin(radians).toFloat() * ringRadius
            )
            drawLine(
                color = if (isCardinal) KiblatColors.GoldDark else KiblatColors.CompassLine.copy(alpha = 0.72f),
                start = start,
                end = end,
                strokeWidth = if (isCardinal) 2.dp.toPx() else 0.85.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        drawCardinalLabel("U", -90f - deviceAzimuth, center, labelRadius, KiblatColors.GoldDark, true)
        drawCardinalLabel("T", 0f - deviceAzimuth, center, labelRadius, KiblatColors.GoldDark, true)
        drawCardinalLabel("S", 90f - deviceAzimuth, center, labelRadius, KiblatColors.GoldDark, true)
        drawCardinalLabel("B", 180f - deviceAzimuth, center, labelRadius, KiblatColors.GoldDark, true)
        drawCardinalLabel("TL", -45f - deviceAzimuth, center, labelRadius, KiblatColors.CompassLine, false)
        drawCardinalLabel("TG", 45f - deviceAzimuth, center, labelRadius, KiblatColors.CompassLine, false)
        drawCardinalLabel("BD", 135f - deviceAzimuth, center, labelRadius, KiblatColors.CompassLine, false)
        drawCardinalLabel("BL", 225f - deviceAzimuth, center, labelRadius, KiblatColors.CompassLine, false)

        val relativeQibla = qiblaBearing - deviceAzimuth - 90f
        rotate(relativeQibla, center) {
            val shaftEnd = Offset(center.x + needleLength, center.y)
            drawLine(
                color = KiblatColors.GoldDark.copy(alpha = 0.20f),
                start = center,
                end = shaftEnd,
                strokeWidth = 10.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = KiblatColors.GoldDark,
                start = center,
                end = shaftEnd,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            val arrow = Path().apply {
                moveTo(center.x + needleLength + 9.dp.toPx(), center.y)
                lineTo(center.x + needleLength - 11.dp.toPx(), center.y - 8.dp.toPx())
                lineTo(center.x + needleLength - 11.dp.toPx(), center.y + 8.dp.toPx())
                close()
            }
            drawPath(arrow, color = KiblatColors.Gold)
        }

        // A quiet opposing arm makes the needle stable and readable.
        val oppositeRadians = Math.toRadians((relativeQibla + 180f).toDouble())
        val opposite = Offset(
            center.x + cos(oppositeRadians).toFloat() * needleLength * 0.53f,
            center.y + sin(oppositeRadians).toFloat() * needleLength * 0.53f
        )
        drawLine(
            color = KiblatColors.CompassLine.copy(alpha = 0.48f),
            start = center,
            end = opposite,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(KiblatColors.GoldDark, 7.dp.toPx(), center)
        drawCircle(Color.White, 3.dp.toPx(), center)

        val northMarker = Offset(center.x, center.y - outerRadius - 4.dp.toPx())
        drawCircle(KiblatColors.Hero, 3.dp.toPx(), northMarker)
        drawLine(
            color = KiblatColors.Hero,
            start = Offset(northMarker.x, northMarker.y + 3.dp.toPx()),
            end = Offset(northMarker.x, northMarker.y + 10.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCardinalLabel(
    label: String,
    degrees: Float,
    center: Offset,
    radius: Float,
    color: Color,
    prominent: Boolean
) {
    val radians = Math.toRadians(degrees.toDouble())
    val point = Offset(
        center.x + cos(radians).toFloat() * radius,
        center.y + sin(radians).toFloat() * radius
    )
    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint().apply {
            this.color = color.toArgb()
            textSize = if (prominent) 15.sp.toPx() else 9.sp.toPx()
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, if (prominent) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
        drawText(label, point.x, point.y - (paint.ascent() + paint.descent()) / 2f, paint)
    }
}

private enum class CompassSource(val displayName: String) {
    ROTATION_VECTOR("Sensor orientasi"),
    ACCELEROMETER_MAGNETOMETER("Sensor magnetik")
}

private data class CompassReading(
    val azimuth: Float? = null,
    val accuracy: Int = SensorManager.SENSOR_STATUS_UNRELIABLE,
    val source: CompassSource? = null
) {
    val needsCalibration: Boolean
        get() = azimuth != null && accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
}


// ==================== SENSOR HELPER ====================
@Composable
private fun rememberCompassHeading(
    context: Context,
    latitude: Double,
    longitude: Double
): CompassReading {
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var reading by remember(latitude, longitude) { mutableStateOf(CompassReading()) }

    DisposableEffect(context, lifecycleOwner, latitude, longitude) {
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val source = if (rotationVector != null) {
            CompassSource.ROTATION_VECTOR
        } else if (accelerometer != null && magnetometer != null) {
            CompassSource.ACCELEROMETER_MAGNETOMETER
        } else {
            null
        }

        if (source == null) {
            reading = CompassReading()
            return@DisposableEffect onDispose { }
        }

        val declination = runCatching {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)
        val smoother = CircularHeadingSmoother()
        var currentAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false
        var lastUpdateMillis = 0L

        fun publishHeading(rotationMatrix: FloatArray) {
            val remapped = FloatArray(9)
            val (axisX, axisY) = remapAxesForDisplay(getDisplayRotation(context))
            if (!SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remapped)) return
            val orientation = FloatArray(3)
            SensorManager.getOrientation(remapped, orientation)
            val magneticHeading = normalizeDegrees(Math.toDegrees(orientation[0].toDouble()).toFloat())
            val trueHeading = normalizeDegrees(magneticHeading + declination)
            reading = CompassReading(
                azimuth = smoother.smooth(trueHeading),
                accuracy = currentAccuracy,
                source = source
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastUpdateMillis < 35L) return
                lastUpdateMillis = now

                if (source == CompassSource.ROTATION_VECTOR && event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    publishHeading(rotationMatrix)
                    return
                }

                if (source == CompassSource.ACCELEROMETER_MAGNETOMETER) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            lowPass(event.values, gravity, hasGravity)
                            hasGravity = true
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            lowPass(event.values, geomagnetic, hasGeomagnetic)
                            hasGeomagnetic = true
                        }
                    }
                    if (hasGravity && hasGeomagnetic) {
                        val rotationMatrix = FloatArray(9)
                        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            publishHeading(rotationMatrix)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor == null) return
                val relevant = when (source) {
                    CompassSource.ROTATION_VECTOR -> sensor.type == Sensor.TYPE_ROTATION_VECTOR
                    CompassSource.ACCELEROMETER_MAGNETOMETER -> sensor.type == Sensor.TYPE_MAGNETIC_FIELD
                }
                if (relevant) {
                    currentAccuracy = accuracy
                    reading = reading.copy(accuracy = accuracy)
                }
            }
        }

        var isListening = false
        fun startListening() {
            if (isListening) return
            when (source) {
                CompassSource.ROTATION_VECTOR -> {
                    sensorManager.registerListener(listener, rotationVector!!, SensorManager.SENSOR_DELAY_UI)
                }
                CompassSource.ACCELEROMETER_MAGNETOMETER -> {
                    sensorManager.registerListener(listener, accelerometer!!, SensorManager.SENSOR_DELAY_UI)
                    sensorManager.registerListener(listener, magnetometer!!, SensorManager.SENSOR_DELAY_UI)
                }
            }
            isListening = true
        }
        fun stopListening() {
            if (!isListening) return
            sensorManager.unregisterListener(listener)
            isListening = false
        }

        // The composable can remain in composition while the app is backgrounded.
        // Follow the Activity lifecycle so sensors consume power only while the
        // Kiblat screen is actually visible to the user.
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> startListening()
                Lifecycle.Event.ON_PAUSE -> stopListening()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            startListening()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            stopListening()
        }
    }

    return reading
}

private fun lowPass(input: FloatArray, output: FloatArray, initialized: Boolean) {
    if (!initialized) {
        System.arraycopy(input, 0, output, 0, output.size)
        return
    }
    val retain = 0.82f
    output.indices.forEach { index ->
        output[index] = retain * output[index] + (1f - retain) * input[index]
    }
}

private class CircularHeadingSmoother(private val retain: Float = 0.80f) {
    private var x = 0f
    private var y = 0f
    private var initialized = false

    fun smooth(degrees: Float): Float {
        val radians = Math.toRadians(degrees.toDouble())
        val nextX = cos(radians).toFloat()
        val nextY = sin(radians).toFloat()
        if (!initialized) {
            x = nextX
            y = nextY
            initialized = true
        } else {
            x = retain * x + (1f - retain) * nextX
            y = retain * y + (1f - retain) * nextY
            val magnitude = sqrt(x * x + y * y)
            if (magnitude > 0f) {
                x /= magnitude
                y /= magnitude
            }
        }
        return normalizeDegrees(Math.toDegrees(atan2(y.toDouble(), x.toDouble())).toFloat())
    }
}

private fun normalizeDegrees(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f

@Suppress("DEPRECATION")
private fun getDisplayRotation(context: Context): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        return context.display?.rotation ?: Surface.ROTATION_0
    }
    val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    return windowManager.defaultDisplay.rotation
}

private fun remapAxesForDisplay(rotation: Int): Pair<Int, Int> = when (rotation) {
    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
}

private fun compassStatusTitle(reading: CompassReading): String = when {
    reading.azimuth == null -> "Tidak tersedia"
    reading.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Siap"
    else -> "Perlu kalibrasi"
}

private fun compassStatusSubtitle(reading: CompassReading): String = when {
    reading.azimuth == null -> "Perangkat tidak menyediakan sensor kompas yang didukung"
    reading.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "Akurasi tinggi • ${reading.source?.displayName.orEmpty()}"
    reading.accuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Akurasi sedang • ${reading.source?.displayName.orEmpty()}"
    else -> "Akurasi rendah • ${reading.source?.displayName.orEmpty()}"
}

/** Hitung jarak dari lokasi ke Kaabah menggunakan formula Haversine. */
internal fun calculateDistanceToMecca(lat: Double, lng: Double): Double {
    val earthRadiusKm = 6371.0
    val latitudeRadians = Math.toRadians(lat)
    val kaabaLatitudeRadians = Math.toRadians(PrayerCalculator.KAABA_LAT)
    val latitudeDelta = Math.toRadians(PrayerCalculator.KAABA_LAT - lat)
    val longitudeDelta = Math.toRadians(PrayerCalculator.KAABA_LNG - lng)
    val a = sin(latitudeDelta / 2).pow(2) +
        cos(latitudeRadians) * cos(kaabaLatitudeRadians) * sin(longitudeDelta / 2).pow(2)
    return earthRadiusKm * 2 * atan2(sqrt(a), sqrt(1 - a))
}

internal fun formatBearing(bearing: Double): String = String.format(Locale("id", "ID"), "%.1f°", bearing)

internal fun formatDistance(distanceKm: Double): String = when {
    distanceKm >= 1_000 -> String.format(Locale("id", "ID"), "%,.0f km", distanceKm).replace(',', '.')
    else -> String.format(Locale("id", "ID"), "%.1f km", distanceKm)
}

private fun getDirectionName(degrees: Double): String {
    val normalized = ((degrees % 360) + 360) % 360
    return when (normalized) {
        in 0.0..22.5, in 337.5..360.0 -> "Utara"
        in 22.5..67.5 -> "Timur Laut"
        in 67.5..112.5 -> "Timur"
        in 112.5..157.5 -> "Tenggara"
        in 157.5..202.5 -> "Selatan"
        in 202.5..247.5 -> "Barat Daya"
        in 247.5..292.5 -> "Barat"
        in 292.5..337.5 -> "Barat Laut"
        else -> "Utara"
    }
}

internal fun bearingDirection(bearing: Double): String = getDirectionName(bearing)

internal fun kiblatLocationSummary(
    locationName: String,
    distanceKm: Double,
    isLocationAvailable: Boolean
): String = when {
    !isLocationAvailable -> "Lokasi belum tersedia"
    locationName.isBlank() -> "${formatDistance(distanceKm)} dari Ka’bah"
    else -> "$locationName · ${formatDistance(distanceKm)} dari Ka’bah"
}
