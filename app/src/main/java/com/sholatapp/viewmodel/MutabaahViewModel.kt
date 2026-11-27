package com.sholatapp.viewmodel

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sholatapp.data.MutabaahData
import com.sholatapp.data.WorshipActivityStore
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.MutabaahItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

data class MutabaahUiState(
    val allItems: List<MutabaahItem> = emptyList(),
    val completedIds: Set<String> = emptySet(),
    /** IDs whose state is sourced from Salat, Dzikir, or Mushaf. */
    val synchronizedItemIds: Set<String> = emptySet(),
    val completionPercent: Int = 0,
    val streak: Int = 0,
    /** Increments when completed activity changes for live UI consumers. */
    val revision: Long = 0L
)

/**
 * Mutaba'ah is a combined dashboard: verified activity from Salat, Dzikir, and
 * scheduled Mushaf is synchronized automatically; practices without an active
 * source of truth remain a deliberate manual user entry.
 */
class MutabaahViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private var observedPreferences: List<SharedPreferences> = emptyList()
    private val progressListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        loadToday()
    }
    private val _uiState = MutableStateFlow(MutabaahUiState())
    val uiState: StateFlow<MutabaahUiState> = _uiState.asStateFlow()
    private val latestLoadToken = AtomicLong(0L)

    init {
        // Register local-store observers only after their backing preference
        // files have been opened on IO. The live state itself still loads
        // through [loadToday]'s dedicated background snapshot.
        viewModelScope.launch {
            observedPreferences = withContext(Dispatchers.IO) {
                listOf(
                    context.getSharedPreferences("mutabaah_prefs", android.content.Context.MODE_PRIVATE),
                    context.getSharedPreferences("sholat_checklist", android.content.Context.MODE_PRIVATE),
                    context.getSharedPreferences("dzikir_prefs", android.content.Context.MODE_PRIVATE),
                    context.getSharedPreferences("tilawah_prefs", android.content.Context.MODE_PRIVATE),
                    // A location/timezone change can move the active local worship date.
                    PrayerLocationStore.preferences(context)
                )
            }
            observedPreferences.forEach { it.registerOnSharedPreferenceChangeListener(progressListener) }
            loadToday()
        }
        observeLocalDateRollover()
    }

    /**
     * Reads all local preference-backed sources off the main thread. Completion
     * is published as soon as its small source snapshot is ready; the longer
     * streak scan follows independently, so Beranda and Statistik never wait
     * for up to thirty historical dates after a user checks an item.
     */
    fun loadToday() {
        val loadToken = latestLoadToken.incrementAndGet()
        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.IO) {
                WorshipActivityStore.normalizeCurrentManualEntries(context)
                val items = MutabaahData.getAllItems()
                val itemIds = items.mapTo(mutableSetOf()) { it.id }
                val completed = WorshipActivityStore.completedIds(context)
                    .filterTo(mutableSetOf()) { it in itemIds }
                MutabaahSnapshot(items = items, completed = completed)
            }
            // Preference callbacks can arrive in quick succession. Never let
            // an older IO read overwrite a newer local change.
            if (loadToken != latestLoadToken.get()) return@launch
            _uiState.update { current ->
                val completionChanged =
                    current.allItems != snapshot.items || current.completedIds != snapshot.completed
                current.copy(
                    allItems = snapshot.items,
                    completedIds = snapshot.completed,
                    synchronizedItemIds = WorshipActivityStore.synchronizedItemIds,
                    completionPercent = completionPercent(snapshot.completed, snapshot.items),
                    revision = if (completionChanged) current.revision + 1L else current.revision
                )
            }

            val streak = withContext(Dispatchers.IO) {
                WorshipActivityStore.completeDayStreak(context, maxDays = 30)
            }
            if (loadToken != latestLoadToken.get()) return@launch
            _uiState.update { it.copy(streak = streak) }
        }
    }

    /**
     * Resets the active-day view even if the app stays open across local
     * midnight and no preference happens to be written at that boundary.
     */
    private fun observeLocalDateRollover() {
        viewModelScope.launch {
            var observedDate = withContext(Dispatchers.IO) {
                WorshipActivityStore.currentDateKey(context)
            }
            while (true) {
                // Sleep to the actual prayer-location midnight instead of
                // polling every minute, then give Calendar one tiny scheduling
                // margin to enter the new local date key.
                val untilMidnight = withContext(Dispatchers.IO) {
                    WorshipActivityStore.millisUntilNextLocalMidnight(context)
                }
                delay(untilMidnight + 25L)
                val nextDate = withContext(Dispatchers.IO) {
                    WorshipActivityStore.currentDateKey(context)
                }
                if (nextDate != observedDate) {
                    observedDate = nextDate
                    loadToday()
                }
            }
        }
    }

    /** Called when the overlay becomes visible again after another feature updated progress. */
    fun refresh() = loadToday()

    fun toggleItem(id: String) {
        if (id in WorshipActivityStore.synchronizedItemIds) return
        viewModelScope.launch(Dispatchers.IO) {
            WorshipActivityStore.toggleManualItem(context, id)
        }
    }

    private data class MutabaahSnapshot(
        val items: List<MutabaahItem>,
        val completed: Set<String>
    )

    override fun onCleared() {
        observedPreferences.forEach { it.unregisterOnSharedPreferenceChangeListener(progressListener) }
        super.onCleared()
    }

    private fun completionPercent(completed: Set<String>, items: List<MutabaahItem>): Int =
        if (items.isNotEmpty()) completed.size * 100 / items.size else 0
}
