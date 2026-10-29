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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.calculation.PrayerCalculator
import kotlin.math.*

private object KiblatColors {
    val Background = Color(0xFF0A1A0A)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFFFD54F)
    val Green = Color(0xFF1B4D3E)
    val GreenLight = Color(0xFF4CAF50)
    val White = Color(0xFFFFFFFF)
    val TextMuted = Color(0xFFA5D6A7)
    val TextDim = Color(0xFF6B9B6B)
    val Surface = Color(0xFF112211)
    val CardBg = Color(0xB3112211)
    val CardBorder = Color(0x33D4AF37)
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

/**
 * Kiblat uses the existing Kaabah-bearing formula unchanged. This screen only
 * improves device heading: rotation-vector first, a sensor-pair fallback,
 * screen-rotation remapping, magnetic-declination correction, and circular
 * smoothing.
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
    if (!isLocationAvailable) {
        KiblatLocationUnavailable(
            locationName = locationName,
            onRefreshLocation = onRefreshLocation,
            onBack = onBack
        )
        return
    }

    // Do not replace or adjust the established Kaabah bearing calculation.
    val qiblaDirection = remember(latitude, longitude) {
        PrayerCalculator.calculateQiblaDirection(latitude, longitude)
    }
    val distanceToMecca = remember(latitude, longitude) {
        calculateDistanceToMecca(latitude, longitude)
    }
    val compass = rememberCompassHeading(context, latitude, longitude)
    val azimuth = compass.azimuth ?: 0f
    val qiblaRelative = ((qiblaDirection.toFloat() - azimuth + 360f) % 360f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KiblatColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KiblatColors.Gold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Arah Kiblat",
                    style = MaterialTheme.typography.titleLarge,
                    color = KiblatColors.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    locationName,
                    style = MaterialTheme.typography.bodySmall,
                    color = KiblatColors.TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            KiblatCompassCanvas(
                azimuth = azimuth,
                qiblaDirection = qiblaRelative
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KiblatInfoCard(
                modifier = Modifier.weight(1f),
                icon = { Icon(Icons.Default.Explore, null, tint = KiblatColors.Gold, modifier = Modifier.size(20.dp)) },
                label = "Arah Kiblat",
                value = "${String.format("%.1f", qiblaDirection)}°",
                subtitle = getDirectionName(qiblaDirection)
            )
            KiblatInfoCard(
                modifier = Modifier.weight(1f),
                icon = { Icon(Icons.Default.Place, null, tint = KiblatColors.Gold, modifier = Modifier.size(20.dp)) },
                label = "Jarak ke Kaabah",
                value = String.format("%,.0f km", distanceToMecca),
                subtitle = "Mekkah Al-Mukarramah"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        KiblatInfoCard(
            modifier = Modifier.fillMaxWidth(),
            icon = { Icon(Icons.Default.Navigation, null, tint = KiblatColors.GoldLight, modifier = Modifier.size(20.dp)) },
            label = "Posisi Perangkat",
            value = compass.azimuth?.let { "${String.format("%.1f", it)}° ${getDirectionName(it.toDouble())}" }
                ?: "Menunggu sensor",
            subtitle = compass.source?.displayName ?: "Kompas tidak tersedia"
        )

        Spacer(modifier = Modifier.height(10.dp))
        KiblatInfoCard(
            modifier = Modifier.fillMaxWidth(),
            icon = { Icon(Icons.Default.Explore, null, tint = KiblatColors.GoldLight, modifier = Modifier.size(20.dp)) },
            label = "Status Sensor",
            value = compassStatusTitle(compass),
            subtitle = compassStatusSubtitle(compass)
        )

        if (compass.needsCalibration) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = KiblatColors.Gold.copy(alpha = 0.12f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, null, tint = KiblatColors.Gold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Akurasi kompas rendah. Jauhkan perangkat dari logam atau magnet, lalu gerakkan membentuk angka delapan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KiblatColors.TextMuted,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = KiblatColors.CardBg),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, KiblatColors.CardBorder)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Info,
                    null,
                    tint = KiblatColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    "Arahkan perangkat ke depan Anda. Jarum emas menunjuk arah Kaabah di Mekkah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KiblatColors.TextMuted,
                    lineHeight = 18.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun KiblatLocationUnavailable(
    locationName: String,
    onRefreshLocation: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KiblatColors.Background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali", tint = KiblatColors.Gold)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Arah Kiblat",
                    style = MaterialTheme.typography.titleLarge,
                    color = KiblatColors.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    locationName,
                    style = MaterialTheme.typography.bodySmall,
                    color = KiblatColors.TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Default.LocationOff,
            contentDescription = null,
            tint = KiblatColors.Gold,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Lokasi diperlukan untuk arah Kiblat",
            style = MaterialTheme.typography.titleMedium,
            color = KiblatColors.White,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Perbarui atau izinkan lokasi terlebih dahulu agar arah Kaabah dihitung dari posisi Anda.",
            style = MaterialTheme.typography.bodyMedium,
            color = KiblatColors.TextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onRefreshLocation) {
            Icon(Icons.Default.MyLocation, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Perbarui Lokasi")
        }
        Spacer(modifier = Modifier.weight(1.4f))
    }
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

// ==================== COMPASS CANVAS ====================
@Composable
private fun KiblatCompassCanvas(
    azimuth: Float,
    qiblaDirection: Float
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = Modifier.fillMaxSize().clip(CircleShape)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension / 2f

        // Background circle
        drawCircle(KiblatColors.Surface, radius, center = Offset(cx, cy))

        // Outer ring
        drawCircle(
            KiblatColors.Green, radius, center = Offset(cx, cy),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            KiblatColors.Gold.copy(alpha = 0.3f), radius - 3.dp.toPx(), center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )

        // Rotate all elements based on azimuth (top of screen = device facing direction)
        val azimuthRad = Math.toRadians(-azimuth.toDouble())

        // Degree tick marks
        for (i in 0..359 step 2) {
            val angle = Math.toRadians(i.toDouble()) + azimuthRad
            val isCardinal = i % 90 == 0
            val isMajor = i % 30 == 0
            val isMinor = i % 10 == 0

            val innerR = when {
                isCardinal -> radius - 28.dp.toPx()
                isMajor -> radius - 22.dp.toPx()
                isMinor -> radius - 16.dp.toPx()
                else -> radius - 10.dp.toPx()
            }
            val outerR = radius - 6.dp.toPx()

            val color = when {
                isCardinal -> KiblatColors.Gold
                isMajor -> KiblatColors.TextMuted
                else -> KiblatColors.TextDim
            }
            val width = when {
                isCardinal -> 2.5.dp.toPx()
                isMajor -> 1.5.dp.toPx()
                else -> 0.8.dp.toPx()
            }

            drawLine(
                color,
                Offset(cx + innerR * cos(angle).toFloat(), cy + innerR * sin(angle).toFloat()),
                Offset(cx + outerR * cos(angle).toFloat(), cy + outerR * sin(angle).toFloat()),
                strokeWidth = width
            )
        }

        // Cardinal direction labels
        val directions = listOf(
            "U" to 0f, "TL" to 45f, "T" to 90f, "TG" to 135f,
            "S" to 180f, "BD" to 225f, "B" to 270f, "BL" to 315f
        )
        for ((label, deg) in directions) {
            val angle = Math.toRadians(deg.toDouble()) + azimuthRad
            val textR = radius - 40.dp.toPx()
            val x = cx + textR * cos(angle).toFloat()
            val y = cy + textR * sin(angle).toFloat()
            val isCardinal = deg % 90f == 0f
            val textLayout = textMeasurer.measure(
                text = label,
                style = TextStyle(
                    color = if (isCardinal) KiblatColors.Gold else KiblatColors.TextMuted,
                    fontSize = if (isCardinal) 14.sp else 10.sp,
                    fontWeight = if (isCardinal) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
            )
            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(x - textLayout.size.width / 2f, y - textLayout.size.height / 2f)
            )
        }

        // Inner decorative circles
        drawCircle(
            KiblatColors.TextDim.copy(alpha = 0.2f), radius * 0.38f, center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            KiblatColors.TextDim.copy(alpha = 0.15f), radius * 0.15f, center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )

        // ===== QIBLA NEEDLE (doesn't rotate with compass) =====
        val qiblaAngle = Math.toRadians(qiblaDirection.toDouble() - 90.0)

        // Qibla line from center to edge
        drawLine(
            KiblatColors.Gold,
            Offset(cx, cy),
            Offset(
                cx + radius * 0.75f * cos(qiblaAngle).toFloat(),
                cy + radius * 0.75f * sin(qiblaAngle).toFloat()
            ),
            strokeWidth = 3.dp.toPx()
        )

        // Qibla arrowhead (triangle at tip)
        val arrowTipX = cx + radius * 0.78f * cos(qiblaAngle).toFloat()
        val arrowTipY = cy + radius * 0.78f * sin(qiblaAngle).toFloat()
        val arrowAngle = qiblaAngle
        val arrowSize = 12.dp.toPx()
        val leftAngle = arrowAngle + Math.toRadians(150.0)
        val rightAngle = arrowAngle - Math.toRadians(150.0)

        drawPath(
            path = Path().apply {
                moveTo(arrowTipX, arrowTipY)
                lineTo(
                    arrowTipX + arrowSize * cos(leftAngle).toFloat(),
                    arrowTipY + arrowSize * sin(leftAngle).toFloat()
                )
                lineTo(
                    arrowTipX + arrowSize * cos(rightAngle).toFloat(),
                    arrowTipY + arrowSize * sin(rightAngle).toFloat()
                )
                close()
            },
            color = KiblatColors.Gold
        )

        // Kaabah icon text at needle tip
        val iconX = cx + radius * 0.62f * cos(qiblaAngle).toFloat()
        val iconY = cy + radius * 0.62f * sin(qiblaAngle).toFloat()
        val kaabahLayout = textMeasurer.measure(
            text = "\u0643\u0639\u0628\u0629", // Kaabah in Arabic
            style = TextStyle(
                color = KiblatColors.GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        )
        drawText(
            textLayoutResult = kaabahLayout,
            topLeft = Offset(iconX - kaabahLayout.size.width / 2f, iconY - kaabahLayout.size.height / 2f)
        )

        // Center dot
        drawCircle(KiblatColors.Gold, 6.dp.toPx(), center = Offset(cx, cy))
        drawCircle(KiblatColors.Background, 3.dp.toPx(), center = Offset(cx, cy))
    }
}

// ==================== INFO CARD ====================
@Composable
private fun KiblatInfoCard(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    label: String,
    value: String,
    subtitle: String
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = KiblatColors.CardBg),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, KiblatColors.CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            icon()
            Spacer(modifier = Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = KiblatColors.TextDim)
            Text(
                value, style = MaterialTheme.typography.titleLarge,
                color = KiblatColors.White, fontWeight = FontWeight.Bold
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = KiblatColors.TextMuted)
        }
    }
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

        onDispose { sensorManager.unregisterListener(listener) }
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

// ==================== UTILITY FUNCTIONS ====================
private fun getDirectionName(degrees: Double): String {
    val d = ((degrees % 360) + 360) % 360
    return when (d) {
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

/**
 * Hitung jarak dari lokasi ke Kaabah menggunakan formula Haversine.
 */
private fun calculateDistanceToMecca(lat: Double, lng: Double): Double {
    val R = 6371.0 // Earth radius in km
    val lat1Rad = Math.toRadians(lat)
    val lat2Rad = Math.toRadians(PrayerCalculator.KAABA_LAT)
    val deltaLat = Math.toRadians(PrayerCalculator.KAABA_LAT - lat)
    val deltaLng = Math.toRadians(PrayerCalculator.KAABA_LNG - lng)

    val a = sin(deltaLat / 2).pow(2) + cos(lat1Rad) * cos(lat2Rad) * sin(deltaLng / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))

    return R * c
}
