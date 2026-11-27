package com.sholatapp.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.consume
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.LatestMutationGate
import com.sholatapp.data.TASBIH_TARGET_COUNT
import com.sholatapp.data.TasbihLocalState
import com.sholatapp.data.TasbihSegment
import com.sholatapp.data.TasbihStateStore
import com.sholatapp.data.TasbihTab
import com.sholatapp.data.isTasbihRoundComplete
import com.sholatapp.data.nextTasbihCount
import com.sholatapp.data.tasbihProgress
import com.sholatapp.data.tasbihSegmentForCount
import com.sholatapp.data.tasbihSegmentIndexForCount
import com.sholatapp.data.tasbihSegmentStartCount
import com.sholatapp.data.tasbihSegments
import com.sholatapp.data.textFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

/** Exact Calm Premium tokens requested for the Tasbih adaptation. */
private object TasbihMubinColors {
    val Canvas = Color(0xFFF9F8F6)
    val Forest = Color(0xFF1A3029)
    val ForestSoft = Color(0xFF244238)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFF3E2B3)
    val GoldDark = Color(0xFF8C6A12)
    val Card = Color.White
    val CardSoft = Color(0xFFF1EFEB)
    val Border = Color(0xFFDDD7CD)
    val Text = Color(0xFF1A3029)
    val Muted = Color(0xFF6B7C75)
    val Dim = Color(0xFF8A9690)
}

private const val TASBIH_STATE_WRITE_KEY = "tasbih_state"

/**
 * Dedicated local-first Tasbih workspace. It is intentionally separate from
 * the daily Dzikir list counter: 999-count Tasbih persists across navigation,
 * while daily Dzikir keeps its existing prayer-time reset rules.
 */
@Composable
internal fun TasbihFocusScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var state by remember { mutableStateOf<TasbihLocalState?>(null) }
    val persistenceScope = rememberCoroutineScope()
    val writeGate = remember { LatestMutationGate() }
    val writeMutex = remember { Mutex() }

    LaunchedEffect(context) {
        state = withContext(Dispatchers.IO) { TasbihStateStore.load(context) }
    }

    fun publish(next: TasbihLocalState) {
        state = next
        val token = writeGate.issue(TASBIH_STATE_WRITE_KEY)
        persistenceScope.launch {
            withContext(Dispatchers.IO) {
                writeMutex.withLock {
                    if (writeGate.isCurrent(TASBIH_STATE_WRITE_KEY, token)) {
                        TasbihStateStore.save(context, next)
                    }
                }
            }
        }
    }

    BackHandler(onBack = onBack)

    val localState = state
    if (localState == null) {
        TasbihLoadingSurface()
        return
    }

    TasbihFocusContent(
        state = localState,
        onBack = onBack,
        onAdvance = {
            // Read the mutable state at event time so very fast taps cannot
            // reuse a stale composition snapshot and lose a repetition.
            state?.let { currentState ->
                val nextCount = nextTasbihCount(currentState.currentCount)
                publish(currentState.copy(currentCount = nextCount))
                triggerTasbihHaptic(context, roundComplete = isTasbihRoundComplete(nextCount))
            }
        },
        onSelectSegment = { index ->
            state?.let { currentState ->
                publish(currentState.copy(currentCount = tasbihSegmentStartCount(index)))
            }
        },
        onSelectTab = { tab ->
            state?.let { currentState -> publish(currentState.copy(activeTab = tab)) }
        },
        onToggleCleanMode = {
            state?.let { currentState -> publish(currentState.copy(cleanMode = !currentState.cleanMode)) }
        }
    )
}

@Composable
private fun TasbihLoadingSurface() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TasbihMubinColors.Canvas),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = TasbihMubinColors.Gold,
            strokeWidth = 3.dp
        )
    }
}

@Composable
private fun TasbihFocusContent(
    state: TasbihLocalState,
    onBack: () -> Unit,
    onAdvance: () -> Unit,
    onSelectSegment: (Int) -> Unit,
    onSelectTab: (TasbihTab) -> Unit,
    onToggleCleanMode: () -> Unit
) {
    var beadOffset by remember { mutableStateOf(0f) }
    val activeSegmentIndex = tasbihSegmentIndexForCount(state.currentCount)
    val activeSegment = tasbihSegmentForCount(state.currentCount)

    fun advanceWithBeadMotion() {
        beadOffset = (beadOffset + 0.15f).wrapTasbihOffset()
        onAdvance()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TasbihMubinColors.Canvas)
    ) {
        TasbihTopBar(
            cleanMode = state.cleanMode,
            onBack = onBack,
            onToggleCleanMode = onToggleCleanMode
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TasbihTabRow(
                    activeTab = state.activeTab,
                    onSelectTab = onSelectTab
                )
            }
            item {
                TasbihPhrasePanel(
                    activeTab = state.activeTab,
                    activeSegmentIndex = activeSegmentIndex,
                    onSelectSegment = onSelectSegment
                )
            }
            if (!state.cleanMode) {
                item {
                    TasbihBeadArc(
                        beadOffset = beadOffset,
                        onBeadOffsetChange = { beadOffset = it.wrapTasbihOffset() },
                        onAdvance = ::advanceWithBeadMotion
                    )
                }
            }
            item {
                TasbihCounterCard(
                    currentCount = state.currentCount,
                    activeSegment = activeSegment,
                    cleanMode = state.cleanMode,
                    onAdvance = ::advanceWithBeadMotion
                )
            }
            item {
                TasbihLocalFirstNotice(cleanMode = state.cleanMode)
            }
        }
    }
}

@Composable
private fun TasbihTopBar(
    cleanMode: Boolean,
    onBack: () -> Unit,
    onToggleCleanMode: () -> Unit
) {
    Surface(
        color = TasbihMubinColors.Forest,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Kembali ke Zikir Harian",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TASBIH FOKUS",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = "Tasbih, Tahmid, dan Takbir · lokal",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            Surface(
                modifier = Modifier
                    .testTag("tasbih_clean_toggle")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggleCleanMode),
                color = if (cleanMode) TasbihMubinColors.Gold else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (cleanMode) TasbihMubinColors.Gold else Color.White.copy(alpha = 0.22f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (cleanMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = if (cleanMode) TasbihMubinColors.Forest else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (cleanMode) "Bersih" else "Minimal",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cleanMode) TasbihMubinColors.Forest else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TasbihTabRow(
    activeTab: TasbihTab,
    onSelectTab: (TasbihTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TasbihTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Surface(
                modifier = Modifier
                    .testTag("tasbih_tab_${tab.name}")
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectTab(tab) },
                color = if (selected) TasbihMubinColors.Forest else TasbihMubinColors.Card,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    1.dp,
                    if (selected) TasbihMubinColors.Forest else TasbihMubinColors.Border
                )
            ) {
                Text(
                    text = tab.label,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) TasbihMubinColors.Canvas else TasbihMubinColors.Muted,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TasbihPhrasePanel(
    activeTab: TasbihTab,
    activeSegmentIndex: Int,
    onSelectSegment: (Int) -> Unit
) {
    Surface(
        color = TasbihMubinColors.Card,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, TasbihMubinColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (activeTab == TasbihTab.KETERANGAN) {
                    "MAKNA BACAAN"
                } else {
                    "SEGMENT TASBIH"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TasbihMubinColors.GoldDark,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            tasbihSegments.forEachIndexed { index, segment ->
                TasbihPhraseLine(
                    segment = segment,
                    tab = activeTab,
                    active = index == activeSegmentIndex,
                    done = index < activeSegmentIndex,
                    onClick = { onSelectSegment(index) }
                )
            }
        }
    }
}

@Composable
private fun TasbihPhraseLine(
    segment: TasbihSegment,
    tab: TasbihTab,
    active: Boolean,
    done: Boolean,
    onClick: () -> Unit
) {
    val text = segment.textFor(tab)
    val isArabic = tab == TasbihTab.ARAB
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = when {
            active -> TasbihMubinColors.Gold.copy(alpha = 0.16f)
            done -> TasbihMubinColors.CardSoft
            else -> Color.Transparent
        },
        shape = RoundedCornerShape(16.dp),
        border = if (active) BorderStroke(1.dp, TasbihMubinColors.Gold.copy(alpha = 0.56f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = if (tab == TasbihTab.KETERANGAN) 9.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = when (tab) {
                    TasbihTab.KETERANGAN -> MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp)
                    TasbihTab.ARAB -> MaterialTheme.typography.titleLarge.copy(
                        fontFamily = QuranArabicFont,
                        fontSize = 25.sp,
                        lineHeight = 39.sp
                    )
                    else -> MaterialTheme.typography.titleSmall
                },
                color = when {
                    active -> TasbihMubinColors.Forest
                    done -> TasbihMubinColors.Dim
                    else -> TasbihMubinColors.Muted
                },
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = if (isArabic) TextAlign.End else TextAlign.Start,
                maxLines = if (tab == TasbihTab.KETERANGAN) 3 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (tab != TasbihTab.KETERANGAN) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${segment.countLabel}×",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) TasbihMubinColors.GoldDark else TasbihMubinColors.Dim,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Drawn locally with Canvas rather than a bitmap so dragging remains responsive at 60 fps. */
@Composable
private fun TasbihBeadArc(
    beadOffset: Float,
    onBeadOffsetChange: (Float) -> Unit,
    onAdvance: () -> Unit
) {
    val density = LocalDensity.current
    val pixelsPerBead = with(density) { 48.dp.toPx() }
    val latestOffset by rememberUpdatedState(beadOffset)
    val latestOffsetChange by rememberUpdatedState(onBeadOffsetChange)
    val latestAdvance by rememberUpdatedState(onAdvance)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(182.dp)
            .testTag("tasbih_bead_arc")
            .semantics { contentDescription = "Manik tasbih interaktif. Ketuk atau tarik ke kanan untuk menghitung." }
            .pointerInput(pixelsPerBead) {
                var visualOffset = 0f
                var accumulatedForwardDrag = 0f
                var dragAdvanced = false
                detectDragGestures(
                    onDragStart = {
                        visualOffset = latestOffset
                        accumulatedForwardDrag = 0f
                        dragAdvanced = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val weightedMovement = dragAmount.x * 0.85f + dragAmount.y * 0.15f
                        if (weightedMovement <= 0f) return@detectDragGestures

                        visualOffset = (visualOffset + weightedMovement / pixelsPerBead).wrapTasbihOffset()
                        accumulatedForwardDrag += weightedMovement
                        latestOffsetChange(visualOffset)
                        if (!dragAdvanced && accumulatedForwardDrag >= pixelsPerBead * 0.35f) {
                            // A short intentional pull moves one bead. Remove
                            // that threshold so a one-bead pull never counts
                            // twice when it reaches the full 48 dp distance.
                            accumulatedForwardDrag -= pixelsPerBead * 0.35f
                            dragAdvanced = true
                            latestAdvance()
                        }
                        while (dragAdvanced && accumulatedForwardDrag >= pixelsPerBead) {
                            accumulatedForwardDrag -= pixelsPerBead
                            latestAdvance()
                        }
                    }
                )
            }
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                latestOffsetChange((latestOffset + 0.15f).wrapTasbihOffset())
                latestAdvance()
            }
    ) {
        val track = Path().apply {
            moveTo(-size.width * 0.03f, size.height * 0.94f)
            cubicTo(
                size.width * 0.16f,
                size.height * 0.16f,
                size.width * 0.76f,
                size.height * 0.16f,
                size.width * 1.03f,
                size.height * 0.94f
            )
        }
        drawPath(
            path = track,
            color = TasbihMubinColors.Forest.copy(alpha = 0.10f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        val offset = beadOffset.wrapTasbihOffset()
        for (index in -10..10) {
            val t = 0.5f + (index - offset) * 0.075f
            if (t !in -0.03f..1.03f) continue

            val sine = sin(t * PI).toFloat().coerceAtLeast(0f)
            val x = size.width * t
            val y = size.height * 0.88f - sine * size.height * 0.62f
            val scale = 0.90f + sine * 0.10f
            val radius = 16.dp.toPx() * scale
            val centerDistance = kotlin.math.abs(t - 0.5f)
            val alpha = when {
                centerDistance < 0.07f -> ((centerDistance / 0.07f) * 0.95f).coerceIn(0f, 1f)
                else -> 1f
            }
            if (alpha <= 0.02f) continue

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(TasbihMubinColors.GoldLight, TasbihMubinColors.Gold, TasbihMubinColors.GoldDark),
                    center = Offset(x - radius * 0.30f, y - radius * 0.34f),
                    radius = radius * 1.45f
                ),
                radius = radius,
                center = Offset(x, y),
                alpha = alpha
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.30f * alpha),
                radius = radius * 0.27f,
                center = Offset(x - radius * 0.30f, y - radius * 0.34f)
            )
        }
    }
}

@Composable
private fun TasbihCounterCard(
    currentCount: Int,
    activeSegment: TasbihSegment,
    cleanMode: Boolean,
    onAdvance: () -> Unit
) {
    val progress = tasbihProgress(currentCount)
    Surface(
        color = TasbihMubinColors.Card,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, TasbihMubinColors.Border),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (cleanMode) 26.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (cleanMode) {
                Text(
                    text = "MODE BERSIH",
                    style = MaterialTheme.typography.labelSmall,
                    color = TasbihMubinColors.Muted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Text(
                    text = "TARGET",
                    style = MaterialTheme.typography.labelSmall,
                    color = TasbihMubinColors.Muted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = TASBIH_TARGET_COUNT.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TasbihMubinColors.ForestSoft,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = TasbihMubinColors.Gold,
                    trackColor = TasbihMubinColors.Forest.copy(alpha = 0.10f)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = currentCount.toString(),
                modifier = Modifier
                    .testTag("tasbih_current_count")
                    .semantics { contentDescription = "Hitungan tasbih $currentCount" },
                style = if (cleanMode) {
                    MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp, lineHeight = 98.sp)
                } else {
                    MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 76.sp)
                },
                color = TasbihMubinColors.Forest,
                fontWeight = FontWeight.Bold
            )
            if (!cleanMode) {
                Text(
                    text = "${activeSegment.label} · ${activeSegment.countLabel}×",
                    style = MaterialTheme.typography.labelMedium,
                    color = TasbihMubinColors.GoldDark,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(15.dp))
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }

            Surface(
                modifier = Modifier
                    .size(if (cleanMode) 152.dp else 132.dp)
                    .testTag("tasbih_counter_tap")
                    .semantics { contentDescription = "Tambah hitungan tasbih" }
                    .clip(CircleShape)
                    .clickable(onClick = onAdvance),
                color = TasbihMubinColors.Forest,
                shape = CircleShape,
                border = BorderStroke(4.dp, TasbihMubinColors.Gold.copy(alpha = 0.72f)),
                shadowElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = TasbihMubinColors.Gold,
                        modifier = Modifier.size(29.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "+1 TAP",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (cleanMode) {
                    "Ketuk tombol besar untuk melanjutkan hitungan"
                } else {
                    "Ketuk tombol besar atau tarik manik ke kanan"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TasbihMubinColors.Muted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TasbihLocalFirstNotice(cleanMode: Boolean) {
    Surface(
        color = if (cleanMode) TasbihMubinColors.CardSoft else TasbihMubinColors.Forest.copy(alpha = 0.06f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, TasbihMubinColors.Border)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = TasbihMubinColors.GoldDark,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tersimpan secara lokal",
                    style = MaterialTheme.typography.labelLarge,
                    color = TasbihMubinColors.Text,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Hitungan, mode tampilan, dan pilihan bahasa tetap berada di perangkat ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TasbihMubinColors.Muted,
                    lineHeight = 19.sp
                )
            }
        }
    }
}

private fun Float.wrapTasbihOffset(): Float {
    val remainder = this % 1f
    return if (remainder < 0f) remainder + 1f else remainder
}

private fun triggerTasbihHaptic(context: Context, roundComplete: Boolean) {
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    if (vibrator?.hasVibrator() != true) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val effect = if (roundComplete) {
            VibrationEffect.createWaveform(longArrayOf(0L, 45L, 55L, 80L), -1)
        } else {
            VibrationEffect.createOneShot(22L, 80)
        }
        vibrator.vibrate(effect)
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(if (roundComplete) 120L else 22L)
    }
}
