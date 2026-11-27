package com.sholatapp.data

import android.content.Context

/**
 * Local-only persistence for the standalone 999-count Tasbih. All callers run
 * these synchronous preference operations from Dispatchers.IO so a rapid tap
 * never blocks Compose rendering.
 */
object TasbihStateStore {
    private const val PREFS_NAME = "tasbih_prefs"
    private const val KEY_COUNT = "current_count"
    private const val KEY_TAB = "active_tab"
    private const val KEY_CLEAN_MODE = "clean_mode"

    fun load(context: Context): TasbihLocalState {
        val preferences = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return TasbihLocalState(
            currentCount = normalizeTasbihCount(preferences.getInt(KEY_COUNT, 1)),
            activeTab = TasbihTab.fromStorageValue(preferences.getString(KEY_TAB, null)),
            cleanMode = preferences.getBoolean(KEY_CLEAN_MODE, false)
        )
    }

    fun save(context: Context, state: TasbihLocalState) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_COUNT, normalizeTasbihCount(state.currentCount))
            .putString(KEY_TAB, state.activeTab.storageValue)
            .putBoolean(KEY_CLEAN_MODE, state.cleanMode)
            .apply()
    }
}
