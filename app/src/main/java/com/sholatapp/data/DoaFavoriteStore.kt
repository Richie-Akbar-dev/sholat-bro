package com.sholatapp.data

import android.content.Context
import com.sholatapp.model.DoaItem

/**
 * Private on-device favorites for the Doa collection. These synchronous calls
 * deliberately form a small persistence boundary; callers run them on
 * Dispatchers.IO and keep their visible state optimistic.
 */
object DoaFavoriteStore {
    private const val PREFS_NAME = "doa_favorites"
    private const val KEY_PREFIX = "fav_"

    fun loadFavoriteIds(context: Context, items: List<DoaItem>): Set<String> {
        val preferences = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return items.mapNotNullTo(linkedSetOf()) { item ->
            item.id.takeIf { preferences.getBoolean("$KEY_PREFIX$it", false) }
        }
    }

    fun saveFavorite(context: Context, doaId: String, isFavorite: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("$KEY_PREFIX$doaId", isFavorite)
            .apply()
    }
}
