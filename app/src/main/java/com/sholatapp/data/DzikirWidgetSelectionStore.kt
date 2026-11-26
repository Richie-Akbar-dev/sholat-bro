package com.sholatapp.data

import android.content.Context
import com.sholatapp.model.DzikirItem

/**
 * Stores the set of Dzikir deliberately exposed to the optional home-screen
 * widget. It never stores counters: the main Dzikir progress contract remains
 * owned by dzikir_prefs and is therefore unaffected by changing Widget picks.
 */
object DzikirWidgetSelectionStore {
    private const val PREFS_NAME = "dzikir_widget_prefs"
    private const val KEY_SELECTED_IDS = "selected_ids"

    /**
     * Read IDs in the stable curated-data order rather than SharedPreferences'
     * arbitrary StringSet order. This gives the Widget a predictable list.
     */
    fun selectedIds(context: Context): Set<String> {
        val savedIds = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_SELECTED_IDS, emptySet())
            .orEmpty()
        return DzikirData.getAllDzikir()
            .mapTo(linkedSetOf()) { it.id }
            .filterTo(linkedSetOf()) { it in savedIds }
    }

    fun selectedItems(context: Context): List<DzikirItem> {
        val selected = selectedIds(context)
        return DzikirData.getAllDzikir().filter { it.id in selected }
    }

    fun saveSelection(context: Context, ids: Set<String>) {
        val validIds = DzikirData.getAllDzikir().mapTo(mutableSetOf()) { it.id }
        val normalized = ids.filterTo(linkedSetOf()) { it in validIds }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_SELECTED_IDS, normalized)
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SELECTED_IDS)
            .apply()
    }

    /** Pure normalization boundary, useful for unit tests and future imports. */
    internal fun normalizeIds(ids: Set<String>, allItems: List<DzikirItem>): Set<String> {
        val validIds = allItems.mapTo(mutableSetOf()) { it.id }
        return ids.filterTo(linkedSetOf()) { it in validIds }
    }
}
