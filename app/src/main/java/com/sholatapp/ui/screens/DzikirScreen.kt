package com.sholatapp.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sholatapp.data.DzikirData
import com.sholatapp.data.DzikirProgressStore
import com.sholatapp.data.DzikirWidgetSelectionStore
import com.sholatapp.data.calculateDzikirDailyProgress
import com.sholatapp.data.dzikirDailyProgressLabel
import com.sholatapp.model.DzikirCategory
import com.sholatapp.model.DzikirItem
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.widget.DzikirWidgetReceiver
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private object DzikirMubinColors {
    val Canvas = MubinColors.WarmOffWhite
    val Hero = MubinColors.DeepForest
    val HeroGlow = Color(0xFF1B4D3E)
    val Gold = MubinColors.SoftGold
    val GoldDark = Color(0xFF9E7A0D)
    val GoldSoft = Color(0xFFFDF7E7)
    val Card = MubinColors.SurfaceCard
    val CardBorder = Color(0xFFE9E5DC)
    val TextPrimary = MubinColors.TextPrimary
    val TextSecondary = MubinColors.TextSecondary
    val HeroTextMuted = Color(0xFFD5E1DA)
    val MintSoft = Color(0xFFE8F5E9)
    val MintBorder = Color(0xFF9BE3CB)
    val MintText = Color(0xFF11644D)
    val CompleteSurface = Color(0xFFE6F1E9)
    val CompleteText = Color(0xFF2F6D48)
    val FocusPanel = Color(0xFFF2ECE1)
}

/**
 * Daily dzikir with an entirely local source of truth. "Setelah Sholat" keeps
 * one progress window per fardhu prayer; the other categories retain their
 * normal daily progress. The visual hierarchy follows the supplied list and
 * tasbih-focus references without changing any storage key or religious text.
 */
@Composable
fun DzikirScreen(
    prayerSchedule: PrayerSchedule? = null,
    onQuranClick: () -> Unit = {},
    onDoaClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val allDzikir = remember { DzikirData.getAllDzikir() }
    var selectedCategory by remember { mutableStateOf(DzikirCategory.PAGI) }
    var focusedItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var showTasbihFocus by rememberSaveable { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showWidgetPicker by rememberSaveable { mutableStateOf(false) }
    var selectedWidgetIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val storageScope = rememberCoroutineScope()
    val progressWriteMutex = remember { Mutex() }
    val progressMap = remember { mutableStateMapOf<String, Int>() }
    var progressMutationVersion by remember { mutableIntStateOf(0) }
    // Older queued writes for a single counter are invalidated by a newer tap,
    // while the mutex still preserves a simple serialized preference path.
    var progressWriteVersions by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    // Selection data can include all 22 locally bundled entries. Read it away
    // from the UI thread, then keep the visual count statefully in sync.
    LaunchedEffect(context) {
        selectedWidgetIds = withContext(Dispatchers.IO) {
            DzikirWidgetSelectionStore.selectedIds(context)
        }
    }

    // Advance precisely just after each minute boundary. Prayer times are
    // minute-aligned, so the daily key and the Setelah Sholat slot switch at
    // local 00:00 / prayer time rather than up to thirty seconds later.
    LaunchedEffect(prayerSchedule?.timeZoneId) {
        while (true) {
            val currentMillis = System.currentTimeMillis()
            nowMillis = currentMillis
            val nextMinuteMillis = (currentMillis / 60_000L + 1L) * 60_000L
            delay((nextMinuteMillis - currentMillis + 25L).coerceAtLeast(25L))
        }
    }

    val todayKey = remember(nowMillis, prayerSchedule?.timeZoneId) {
        dzikirDateKey(prayerSchedule, nowMillis)
    }
    val afterPrayerWindow = remember(prayerSchedule, nowMillis / 60_000L) {
        resolveDzikirPrayerWindow(prayerSchedule, nowMillis)
    }

    // Reading every stored counter is local I/O. Keep it out of composition,
    // and do not let a late read overwrite a tap made while it was in flight.
    LaunchedEffect(todayKey, afterPrayerWindow.key) {
        progressMap.clear()
        val loadVersion = progressMutationVersion
        val persistedCounts = withContext(Dispatchers.IO) {
            DzikirProgressStore.loadCounts(
                context = context,
                items = allDzikir,
                dailyDateKey = todayKey,
                afterPrayerWindowKey = afterPrayerWindow.key
            )
        }
        if (loadVersion == progressMutationVersion) {
            progressMap.putAll(persistedCounts)
        }
    }

    // This summary is calculated from the same in-memory local cache the cards
    // use. A +1 therefore changes the displayed daily percentage immediately,
    // even before that item's individual target is complete.
    val dailyProgress = calculateDzikirDailyProgress(allDzikir, progressMap)
    val filteredItems = allDzikir.filter { it.category == selectedCategory }
    val completedInCategory = filteredItems.count { item ->
        (progressMap[item.id] ?: 0) >= item.targetCount
    }
    val focusedItem = allDzikir.firstOrNull { it.id == focusedItemId }

    fun updateCount(item: DzikirItem, count: Int) {
        val safeCount = count.coerceAtLeast(0)
        val key = DzikirProgressStore.storageKey(
            item = item,
            dailyDateKey = todayKey,
            afterPrayerWindowKey = afterPrayerWindow.key
        )
        progressMutationVersion++
        val writeVersion = (progressWriteVersions[key] ?: 0) + 1
        progressWriteVersions = progressWriteVersions + (key to writeVersion)
        // Local UI responds on this frame; persistence follows serially on IO.
        // A later +1 for this same counter invalidates any queued stale value.
        progressMap[item.id] = safeCount
        storageScope.launch {
            withContext(Dispatchers.IO) {
                progressWriteMutex.withLock {
                    if (progressWriteVersions[key] == writeVersion) {
                        DzikirProgressStore.saveCount(context, key, safeCount)
                    }
                }
            }
        }
    }

    if (showTasbihFocus) {
        // Tasbih owns a separate persistent 999-count state. Keep it outside
        // the stateless daily-Dzikir content surface so previews and the
        // prayer-window scoped counter cannot accidentally share it.
        TasbihFocusScreen(onBack = { showTasbihFocus = false })
    } else {
        DzikirScreenContent(
            selectedCategory = selectedCategory,
            filteredItems = filteredItems,
            totalItemCount = dailyProgress.totalItems,
            totalCompleted = dailyProgress.completedItems,
            dailyCompletedRepetitions = dailyProgress.completedRepetitions,
            dailyTargetRepetitions = dailyProgress.targetRepetitions,
            completedInCategory = completedInCategory,
            selectedWidgetCount = selectedWidgetIds.size,
            afterPrayerWindow = afterPrayerWindow,
            focusedItem = focusedItem,
            countFor = { item -> progressMap[item.id] ?: 0 },
            onCategorySelected = { category ->
                selectedCategory = category
                focusedItemId = null
            },
            onOpenItem = { item -> focusedItemId = item.id },
            onCloseFocus = { focusedItemId = null },
            onOpenTasbihFocus = {
                focusedItemId = null
                showTasbihFocus = true
            },
            onCount = { item ->
                val currentCount = progressMap[item.id] ?: 0
                if (currentCount < item.targetCount) {
                    updateCount(item, currentCount + 1)
                    triggerDzikirHaptic(context)
                }
            },
            onResetCount = { item -> updateCount(item, 0) },
            onNextItem = { item ->
                val currentIndex = filteredItems.indexOfFirst { it.id == item.id }
                if (filteredItems.isNotEmpty()) {
                    focusedItemId = filteredItems[(currentIndex + 1).floorMod(filteredItems.size)].id
                }
            },
            onPulseHaptic = { triggerDzikirHaptic(context) },
            onChooseWidget = { showWidgetPicker = true },
            onQuranClick = onQuranClick,
            onDoaClick = onDoaClick
        )
    }

    if (showWidgetPicker) {
        DzikirWidgetPickerDialog(
            allDzikir = allDzikir,
            selectedIds = selectedWidgetIds,
            onDismiss = { showWidgetPicker = false },
            onSave = { updatedIds ->
                selectedWidgetIds = updatedIds
                showWidgetPicker = false
                storageScope.launch {
                    withContext(Dispatchers.IO) {
                        DzikirWidgetSelectionStore.saveSelection(context, updatedIds)
                        DzikirWidgetReceiver.updateAllWidgets(context)
                    }
                }
            }
        )
    }
}

/**
 * Stateless visual surface for production and debug-only previews. It has no
 * SharedPreferences, ViewModel, GPS, alarm, network, audio, or haptic side
 * effects: those remain in the [DzikirScreen] wrapper.
 */
@Composable
internal fun DzikirScreenContent(
    selectedCategory: DzikirCategory,
    filteredItems: List<DzikirItem>,
    totalItemCount: Int,
    totalCompleted: Int,
    dailyCompletedRepetitions: Int,
    dailyTargetRepetitions: Int,
    completedInCategory: Int,
    selectedWidgetCount: Int,
    afterPrayerWindow: DzikirPrayerWindow,
    focusedItem: DzikirItem?,
    countFor: (DzikirItem) -> Int,
    onCategorySelected: (DzikirCategory) -> Unit,
    onOpenItem: (DzikirItem) -> Unit,
    onCloseFocus: () -> Unit,
    onOpenTasbihFocus: () -> Unit = {},
    onCount: (DzikirItem) -> Unit,
    onResetCount: (DzikirItem) -> Unit,
    onNextItem: (DzikirItem) -> Unit,
    onPulseHaptic: () -> Unit,
    onChooseWidget: () -> Unit,
    onQuranClick: () -> Unit,
    onDoaClick: () -> Unit
) {
    BackHandler(enabled = focusedItem != null, onBack = onCloseFocus)

    if (focusedItem == null) {
        DzikirListContent(
            selectedCategory = selectedCategory,
            filteredItems = filteredItems,
            totalItemCount = totalItemCount,
            totalCompleted = totalCompleted,
            dailyCompletedRepetitions = dailyCompletedRepetitions,
            dailyTargetRepetitions = dailyTargetRepetitions,
            completedInCategory = completedInCategory,
            selectedWidgetCount = selectedWidgetCount,
            afterPrayerWindow = afterPrayerWindow,
            countFor = countFor,
            onCategorySelected = onCategorySelected,
            onOpenItem = onOpenItem,
            onOpenTasbihFocus = onOpenTasbihFocus,
            onChooseWidget = onChooseWidget,
            onQuranClick = onQuranClick,
            onDoaClick = onDoaClick
        )
    } else {
        DzikirFocusContent(
            selectedCategory = selectedCategory,
            focusedItem = focusedItem,
            itemPosition = filteredItems.indexOfFirst { it.id == focusedItem.id } + 1,
            itemTotal = filteredItems.size,
            currentCount = countFor(focusedItem),
            onCategorySelected = onCategorySelected,
            onCount = { onCount(focusedItem) },
            onResetCount = { onResetCount(focusedItem) },
            onNextItem = { onNextItem(focusedItem) },
            onPulseHaptic = onPulseHaptic
        )
    }
}

@Composable
private fun DzikirListContent(
    selectedCategory: DzikirCategory,
    filteredItems: List<DzikirItem>,
    totalItemCount: Int,
    totalCompleted: Int,
    dailyCompletedRepetitions: Int,
    dailyTargetRepetitions: Int,
    completedInCategory: Int,
    selectedWidgetCount: Int,
    afterPrayerWindow: DzikirPrayerWindow,
    countFor: (DzikirItem) -> Int,
    onCategorySelected: (DzikirCategory) -> Unit,
    onOpenItem: (DzikirItem) -> Unit,
    onOpenTasbihFocus: () -> Unit,
    onChooseWidget: () -> Unit,
    onQuranClick: () -> Unit,
    onDoaClick: () -> Unit
) {
    val dailyProgress = if (dailyTargetRepetitions == 0) 0f else {
        dailyCompletedRepetitions.toFloat() / dailyTargetRepetitions.toFloat()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DzikirMubinColors.Canvas)
    ) {
        DzikirListHero(
            selectedCategory = selectedCategory,
            selectedWidgetCount = selectedWidgetCount,
            onCategorySelected = onCategorySelected,
            onOpenTasbihFocus = onOpenTasbihFocus,
            onChooseWidget = onChooseWidget,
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
                    completedRepetitions = dailyCompletedRepetitions,
                    targetRepetitions = dailyTargetRepetitions,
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
                DzikirListCard(
                    item = item,
                    currentCount = countFor(item),
                    onClick = { onOpenItem(item) }
                )
            }
        }
    }
}

@Composable
private fun DzikirListHero(
    selectedCategory: DzikirCategory,
    selectedWidgetCount: Int,
    onCategorySelected: (DzikirCategory) -> Unit,
    onOpenTasbihFocus: () -> Unit,
    onChooseWidget: () -> Unit,
    onQuranClick: () -> Unit,
    onDoaClick: () -> Unit
) {
    var quickAccessExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(DzikirMubinColors.Hero)
    ) {
        // The list reference uses a quiet forest header rather than an ornate
        // canvas. The restrained glow remains inside the hero only.
        Box(
            modifier = Modifier
                .size(152.dp)
                .align(Alignment.TopEnd)
                .background(DzikirMubinColors.HeroGlow.copy(alpha = 0.34f), CircleShape)
        )

        Column(
            modifier = Modifier.padding(start = 20.dp, top = 17.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DzikirMubinColors.Gold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, DzikirMubinColors.Gold.copy(alpha = 0.36f))
                ) {
                    Text(
                        text = "MUBIN",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = DzikirMubinColors.Gold,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ZIKIR HARIAN",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = "Ketenangan hati dengan mengingat Allah",
                        style = MaterialTheme.typography.bodySmall,
                        color = DzikirMubinColors.HeroTextMuted
                    )
                }
                Box {
                    IconButton(onClick = { quickAccessExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Akses Al-Qur'an dan kumpulan doa",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = quickAccessExpanded,
                        onDismissRequest = { quickAccessExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Al-Qur'an") },
                            leadingIcon = {
                                Icon(Icons.Default.MenuBook, contentDescription = null)
                            },
                            onClick = {
                                quickAccessExpanded = false
                                onQuranClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Kumpulan Doa") },
                            leadingIcon = {
                                Icon(Icons.Default.MenuBook, contentDescription = null)
                            },
                            onClick = {
                                quickAccessExpanded = false
                                onDoaClick()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(15.dp))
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
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_tasbih_focus")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenTasbihFocus),
                color = DzikirMubinColors.Gold.copy(alpha = 0.18f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, DzikirMubinColors.Gold.copy(alpha = 0.48f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = DzikirMubinColors.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tasbih Fokus",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "999 hitungan · manik interaktif · tersimpan lokal",
                            style = MaterialTheme.typography.labelSmall,
                            color = DzikirMubinColors.HeroTextMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Buka Tasbih Fokus",
                        tint = DzikirMubinColors.Gold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("choose_dzikir_widget")
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onChooseWidget),
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = DzikirMubinColors.Gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pilih Widget",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectedWidgetCount == 0) {
                                "Tentukan zikir yang tampil di layar utama"
                            } else {
                                "$selectedWidgetCount zikir dipilih untuk Widget"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DzikirMubinColors.HeroTextMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Pilih zikir untuk Widget",
                        tint = DzikirMubinColors.Gold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DzikirWidgetPickerDialog(
    allDzikir: List<DzikirItem>,
    selectedIds: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    var workingSelection by remember(selectedIds) { mutableStateOf(selectedIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pilih Zikir untuk Widget",
                style = MaterialTheme.typography.titleMedium,
                color = DzikirMubinColors.Hero,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Pilih lebih dari satu zikir. Pilihan ini hanya tampil pada Widget layar utama dan tetap tersimpan di perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DzikirMubinColors.TextSecondary,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DzikirCategory.entries.forEach { category ->
                        val categoryItems = allDzikir.filter { it.category == category }
                        if (categoryItems.isNotEmpty()) {
                            item(key = "widget_category_${category.name}") {
                                Text(
                                    text = category.displayName.uppercase(Locale("id", "ID")),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DzikirMubinColors.Gold,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(categoryItems, key = { it.id }) { item ->
                                val checked = item.id in workingSelection
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics {
                                            contentDescription = "Pilih ${item.latin} untuk Widget (${category.displayName})"
                                        }
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            workingSelection = if (checked) {
                                                workingSelection - item.id
                                            } else {
                                                workingSelection + item.id
                                            }
                                        },
                                    color = if (checked) DzikirMubinColors.GoldSoft else DzikirMubinColors.Card,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (checked) DzikirMubinColors.Gold.copy(alpha = 0.6f) else DzikirMubinColors.CardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            modifier = Modifier.testTag("widget_selection_${item.id}"),
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                workingSelection = if (isChecked) {
                                                    workingSelection + item.id
                                                } else {
                                                    workingSelection - item.id
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = DzikirMubinColors.Gold,
                                                checkmarkColor = DzikirMubinColors.Hero,
                                                uncheckedColor = DzikirMubinColors.TextSecondary
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.latin,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = DzikirMubinColors.TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.translation,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DzikirMubinColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(workingSelection) }) {
                Text(
                    text = "Simpan (${workingSelection.size})",
                    color = DzikirMubinColors.Hero,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Batal",
                    color = DzikirMubinColors.TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun DzikirCategoryChip(
    category: DzikirCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    val label = when (category) {
        DzikirCategory.PAGI -> "Pagi"
        DzikirCategory.PETANG -> "Petang"
        DzikirCategory.SETELAH_SHOLAT -> "Setelah Sholat"
        DzikirCategory.UMUM -> "Umum"
    }

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = if (selected) DzikirMubinColors.Gold else Color.White.copy(alpha = 0.11f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (selected) DzikirMubinColors.Gold else Color.White.copy(alpha = 0.16f)
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
    completedRepetitions: Int,
    targetRepetitions: Int,
    progress: Float
) {
    val encouragement = when {
        total == 0 -> "Belum ada target untuk hari ini"
        progress >= 0.75f -> "Target hari ini hampir tercapai"
        progress > 0f -> "Lanjutkan secara bertahap"
        else -> "Mulai sesuai kemampuan hari ini"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = DzikirMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, DzikirMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DzikirMubinColors.MintSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = DzikirMubinColors.MintText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PROGRES HARIAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = DzikirMubinColors.MintText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.55.sp
                )
                Text(
                    text = "$completedRepetitions dari $targetRepetitions bacaan",
                    style = MaterialTheme.typography.titleSmall,
                    color = DzikirMubinColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$completed dari $total zikir tuntas · $encouragement",
                    style = MaterialTheme.typography.bodySmall,
                    color = DzikirMubinColors.TextSecondary
                )
            }
            Text(
                text = dzikirDailyProgressLabel(progress),
                style = MaterialTheme.typography.titleSmall,
                color = DzikirMubinColors.Hero,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AfterPrayerWindowCard(afterPrayerWindow: DzikirPrayerWindow) {
    Surface(
        color = DzikirMubinColors.GoldSoft,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DzikirMubinColors.Gold.copy(alpha = 0.34f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = DzikirMubinColors.Hero,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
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
            text = "Daftar ${category.displayName}",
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
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = DzikirMubinColors.Hero,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DzikirListCard(
    item: DzikirItem,
    currentCount: Int,
    onClick: () -> Unit
) {
    val completed = currentCount >= item.targetCount
    val progress = if (item.targetCount == 0) 0f else {
        currentCount.toFloat() / item.targetCount.toFloat()
    }.coerceIn(0f, 1f)
    val statusText = if (completed) {
        "$currentCount/${item.targetCount} Selesai"
    } else {
        "$currentCount/${item.targetCount} Dibaca"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dzikir_card_${item.id}")
            .clip(RoundedCornerShape(17.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = DzikirMubinColors.Card),
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(
            1.dp,
            if (completed) DzikirMubinColors.MintBorder else DzikirMubinColors.CardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(17.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.latin,
                        style = MaterialTheme.typography.titleSmall,
                        color = DzikirMubinColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Target ${item.targetCount}× bacaan",
                        style = MaterialTheme.typography.bodySmall,
                        color = DzikirMubinColors.TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                DzikirStatusChip(completed = completed, text = statusText)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.arabic,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = QuranArabicFont,
                    fontSize = 24.sp,
                    lineHeight = 38.sp
                ),
                color = DzikirMubinColors.TextPrimary,
                textAlign = TextAlign.End,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.latin,
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.Hero,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.TextSecondary,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(13.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (completed) DzikirMubinColors.CompleteText else DzikirMubinColors.Gold,
                trackColor = if (completed) {
                    DzikirMubinColors.CompleteSurface
                } else {
                    DzikirMubinColors.GoldSoft
                },
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun DzikirStatusChip(completed: Boolean, text: String) {
    Surface(
        color = if (completed) DzikirMubinColors.MintSoft else DzikirMubinColors.GoldSoft,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (completed) DzikirMubinColors.MintBorder else DzikirMubinColors.Gold.copy(alpha = 0.38f)
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (completed) DzikirMubinColors.MintText else Color(0xFF8C6A0B),
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun DzikirFocusContent(
    selectedCategory: DzikirCategory,
    focusedItem: DzikirItem,
    itemPosition: Int,
    itemTotal: Int,
    currentCount: Int,
    onCategorySelected: (DzikirCategory) -> Unit,
    onCount: () -> Unit,
    onResetCount: () -> Unit,
    onNextItem: () -> Unit,
    onPulseHaptic: () -> Unit
) {
    val completed = currentCount >= focusedItem.targetCount
    val progress = if (focusedItem.targetCount == 0) 0f else {
        currentCount.toFloat() / focusedItem.targetCount.toFloat()
    }.coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DzikirMubinColors.Canvas)
    ) {
        DzikirFocusHero(
            selectedCategory = selectedCategory,
            onCategorySelected = onCategorySelected,
            onPulseHaptic = onPulseHaptic,
            onResetCount = onResetCount
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DzikirFocusInfoCard(
                    item = focusedItem,
                    itemPosition = itemPosition.coerceAtLeast(1),
                    itemTotal = itemTotal,
                    currentCount = currentCount
                )
            }
            item {
                DzikirFocusCounter(
                    currentCount = currentCount,
                    targetCount = focusedItem.targetCount,
                    progress = progress,
                    completed = completed,
                    onCount = onCount
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocusActionButton(
                        text = "Dzikir Selanjutnya",
                        icon = Icons.Default.SkipNext,
                        onClick = onNextItem,
                        modifier = Modifier.weight(1f)
                    )
                    FocusActionButton(
                        text = "Ulangi Hitungan",
                        icon = Icons.Default.Refresh,
                        onClick = onResetCount,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Surface(
                    color = DzikirMubinColors.FocusPanel,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, DzikirMubinColors.Gold.copy(alpha = 0.26f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(DzikirMubinColors.Gold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = Color(0xFF9E7A0D),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ruang Zikir",
                                style = MaterialTheme.typography.labelMedium,
                                color = DzikirMubinColors.Hero,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Hitungan tersimpan otomatis di perangkat ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = DzikirMubinColors.TextSecondary,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DzikirFocusHero(
    selectedCategory: DzikirCategory,
    onCategorySelected: (DzikirCategory) -> Unit,
    onPulseHaptic: () -> Unit,
    onResetCount: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(DzikirMubinColors.Hero)
    ) {
        Box(
            modifier = Modifier
                .size(152.dp)
                .align(Alignment.TopEnd)
                .background(DzikirMubinColors.HeroGlow.copy(alpha = 0.34f), CircleShape)
        )
        Column(
            modifier = Modifier.padding(start = 20.dp, top = 17.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DzikirMubinColors.Gold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, DzikirMubinColors.Gold.copy(alpha = 0.36f))
                ) {
                    Text(
                        text = "MUBIN",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = DzikirMubinColors.Gold,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = "Zikir Harian",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.86f),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                HeaderRoundIcon(
                    image = Icons.Default.Vibration,
                    contentDescription = "Uji getar counter",
                    onClick = onPulseHaptic
                )
                Spacer(modifier = Modifier.width(4.dp))
                HeaderRoundIcon(
                    image = Icons.Default.Refresh,
                    contentDescription = "Ulangi hitungan dzikir ini",
                    onClick = onResetCount
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "DZIKIR & TASBIH",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.65.sp
            )
            Text(
                text = "Menenangkan hati dan menyempurnakan hari dengan mengingat-Nya",
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.HeroTextMuted,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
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
        }
    }
}

@Composable
private fun HeaderRoundIcon(
    image: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        color = Color.White.copy(alpha = 0.10f),
        shape = CircleShape
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = image,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DzikirFocusInfoCard(
    item: DzikirItem,
    itemPosition: Int,
    itemTotal: Int,
    currentCount: Int
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DzikirMubinColors.Card),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, DzikirMubinColors.CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = DzikirMubinColors.MintSoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DzikirMubinColors.MintBorder.copy(alpha = 0.60f))
                ) {
                    Text(
                        text = "Dzikir ke-$itemPosition dari $itemTotal",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = DzikirMubinColors.MintText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "✦ Target: ${item.targetCount}×",
                    style = MaterialTheme.typography.labelSmall,
                    color = DzikirMubinColors.TextSecondary,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
            Spacer(modifier = Modifier.height(15.dp))
            Text(
                text = item.arabic,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = QuranArabicFont,
                    fontSize = 29.sp,
                    lineHeight = 47.sp
                ),
                color = DzikirMubinColors.TextPrimary,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = "“${item.latin}”",
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.Hero,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.TextSecondary,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (currentCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "$currentCount dari ${item.targetCount} hitungan tersimpan",
                    style = MaterialTheme.typography.labelSmall,
                    color = DzikirMubinColors.MintText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DzikirFocusCounter(
    currentCount: Int,
    targetCount: Int,
    progress: Float,
    completed: Boolean,
    onCount: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(220.dp),
                color = DzikirMubinColors.Gold,
                trackColor = Color(0xFFE6E2D8),
                strokeWidth = 9.dp,
                strokeCap = StrokeCap.Round
            )
            Surface(
                modifier = Modifier
                    .size(172.dp)
                    .testTag("dzikir_counter_tap")
                    .clip(CircleShape)
                    .clickable(enabled = !completed, onClick = onCount),
                color = DzikirMubinColors.Card,
                shape = CircleShape,
                border = BorderStroke(2.dp, DzikirMubinColors.Gold.copy(alpha = 0.30f)),
                shadowElevation = 5.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "HITUNGAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = DzikirMubinColors.TextSecondary,
                        letterSpacing = 0.9.sp
                    )
                    Text(
                        text = currentCount.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        color = DzikirMubinColors.Hero,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (completed) "TARGET TERCAPAI" else "+1 TAP",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (completed) DzikirMubinColors.MintText else DzikirMubinColors.GoldDark,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.65.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = DzikirMubinColors.Gold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (completed) {
                                "Selesai ($currentCount / $targetCount)"
                            } else {
                                "$currentCount / $targetCount"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = DzikirMubinColors.Gold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(13.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = DzikirMubinColors.Hero,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (completed) "Target dzikir telah selesai" else "Ketuk lingkaran untuk menghitung",
                style = MaterialTheme.typography.bodySmall,
                color = DzikirMubinColors.TextSecondary
            )
        }
    }
}

@Composable
private fun FocusActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        color = DzikirMubinColors.Card,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, DzikirMubinColors.CardBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DzikirMubinColors.Hero,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = DzikirMubinColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun Int.floorMod(modulus: Int): Int {
    if (modulus == 0) return 0
    val remainder = this % modulus
    return if (remainder < 0) remainder + modulus else remainder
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
