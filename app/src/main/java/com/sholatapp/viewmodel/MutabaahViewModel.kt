package com.sholatapp.viewmodel

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import com.sholatapp.data.MutabaahData
import com.sholatapp.data.WorshipActivityStore
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.MutabaahItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MutabaahUiState(
    val allItems: List<MutabaahItem> = emptyList(),
    val completedIds: Set<String> = emptySet(),
    /** IDs whose state is sourced from Salat, Dzikir, or Mushaf. */
    val synchronizedItemIds: Set<String> = emptySet(),
    val completionPercent: Int = 0,
    val streak: Int = 0
)

/**
 * Mutaba'ah is a combined dashboard: verified activity from Salat, Dzikir, and
 * scheduled Mushaf is synchronized automatically; practices without an active
 * source of truth remain a deliberate manual user entry.
 */
class MutabaahViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val observedPreferences = listOf(
        context.getSharedPreferences("mutabaah_prefs", android.content.Context.MODE_PRIVATE),
        context.getSharedPreferences("sholat_checklist", android.content.Context.MODE_PRIVATE),
        context.getSharedPreferences("dzikir_prefs", android.content.Context.MODE_PRIVATE),
        context.getSharedPreferences("tilawah_prefs", android.content.Context.MODE_PRIVATE)
    )
    private val progressListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        loadToday()
    }
    private val _uiState = MutableStateFlow(MutabaahUiState())
    val uiState: StateFlow<MutabaahUiState> = _uiState.asStateFlow()

    init {
        observedPreferences.forEach { it.registerOnSharedPreferenceChangeListener(progressListener) }
        loadToday()
    }

    fun loadToday() {
        WorshipActivityStore.normalizeCurrentManualEntries(context)
        val items = MutabaahData.getAllItems()
        val itemIds = items.mapTo(mutableSetOf()) { it.id }
        val completed = WorshipActivityStore.completedIds(context).filterTo(mutableSetOf()) { it in itemIds }
        _uiState.update {
            it.copy(
                allItems = items,
                completedIds = completed,
                synchronizedItemIds = WorshipActivityStore.synchronizedItemIds,
                completionPercent = completionPercent(completed, items)
            )
        }
        loadStreak()
    }

    /** Called when the overlay becomes visible again after another feature updated progress. */
    fun refresh() = loadToday()

    fun toggleItem(id: String) {
        if (id in WorshipActivityStore.synchronizedItemIds) return
        WorshipActivityStore.toggleManualItem(context, id)
        loadToday()
    }

    private fun loadStreak() {
        val allItems = MutabaahData.getAllItems()
        val knownIds = allItems.mapTo(mutableSetOf()) { it.id }
        val totalRequired = allItems.size
        val timeZone = PrayerLocationStore.loadLocation(context)?.timeZone
        val calendar = Calendar.getInstance(timeZone ?: java.util.TimeZone.getDefault())
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            if (timeZone != null) this.timeZone = timeZone
        }
        var streak = 0
        for (index in 0 until 30) {
            val dateKey = formatter.format(calendar.time)
            val completed = WorshipActivityStore.completedIds(context, dateKey).count { it in knownIds }
            if (completed >= totalRequired) streak++ else break
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }
        _uiState.update { it.copy(streak = streak) }
    }

    override fun onCleared() {
        observedPreferences.forEach { it.unregisterOnSharedPreferenceChangeListener(progressListener) }
        super.onCleared()
    }

    private fun completionPercent(completed: Set<String>, items: List<MutabaahItem>): Int =
        if (items.isNotEmpty()) completed.size * 100 / items.size else 0
}
