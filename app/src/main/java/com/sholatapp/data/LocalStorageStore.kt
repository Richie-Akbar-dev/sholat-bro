package com.sholatapp.data

import android.content.Context
import com.sholatapp.notification.NotificationHistoryStore
import java.io.File

/**
 * Conservative local-storage management. It exposes only data that can be
 * safely cleared without resetting worship history, and never reads or writes
 * outside the app's private sandbox.
 */
data class LocalStorageSummary(
    val preferenceBytes: Long,
    val notificationCount: Int,
    val dzikirWidgetCount: Int
)

object LocalStorageStore {
    fun loadSummary(context: Context): LocalStorageSummary {
        val sharedPreferencesDir = File(context.applicationInfo.dataDir, "shared_prefs")
        val preferenceBytes = sharedPreferencesDir.listFiles()
            ?.asSequence()
            ?.filter { it.isFile }
            ?.sumOf { it.length() }
            ?: 0L
        return LocalStorageSummary(
            preferenceBytes = preferenceBytes,
            notificationCount = NotificationHistoryStore.load(context).size,
            dzikirWidgetCount = DzikirWidgetSelectionStore.selectedIds(context).size
        )
    }

    fun clearNotificationHistory(context: Context) {
        NotificationHistoryStore.clear(context)
    }

    fun clearDzikirWidgetSelection(context: Context) {
        DzikirWidgetSelectionStore.clear(context)
    }
}

internal fun formatLocalStorageBytes(bytes: Long): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    return when {
        safeBytes < 1024L -> "$safeBytes B"
        safeBytes < 1024L * 1024L -> "${(safeBytes / 1024.0).formatOneDecimal()} KB"
        else -> "${(safeBytes / (1024.0 * 1024.0)).formatOneDecimal()} MB"
    }
}

private fun Double.formatOneDecimal(): String =
    String.format(java.util.Locale.US, "%.1f", this)
