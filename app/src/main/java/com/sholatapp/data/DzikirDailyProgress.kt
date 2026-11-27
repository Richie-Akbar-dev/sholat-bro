package com.sholatapp.data

import com.sholatapp.model.DzikirItem
import java.util.Locale

/**
 * A local, UI-independent snapshot of daily Dzikir completion. Repetitions are
 * tracked separately from completed cards so the daily percentage changes on
 * every valid +1 tap, not only when an item reaches its full target.
 */
internal data class DzikirDailyProgress(
    val completedItems: Int,
    val totalItems: Int,
    val completedRepetitions: Int,
    val targetRepetitions: Int
) {
    val fraction: Float
        get() = if (targetRepetitions == 0) 0f else {
            completedRepetitions.toFloat() / targetRepetitions.toFloat()
        }
}

/**
 * Builds a progress snapshot from the current local counter cache. Malformed,
 * negative, or stale values are bounded to each item target so they can never
 * overstate the daily percentage.
 */
internal fun calculateDzikirDailyProgress(
    items: Iterable<DzikirItem>,
    counts: Map<String, Int>
): DzikirDailyProgress {
    var completedItems = 0
    var totalItems = 0
    var completedRepetitions = 0
    var targetRepetitions = 0

    items.forEach { item ->
        val target = item.targetCount.coerceAtLeast(0)
        if (target == 0) return@forEach

        val count = (counts[item.id] ?: 0).coerceIn(0, target)
        totalItems++
        targetRepetitions += target
        completedRepetitions += count
        if (count >= target) completedItems++
    }

    return DzikirDailyProgress(
        completedItems = completedItems,
        totalItems = totalItems,
        completedRepetitions = completedRepetitions,
        targetRepetitions = targetRepetitions
    )
}

/** Compact Indonesian percentage that remains visibly responsive below one percent. */
internal fun dzikirDailyProgressLabel(fraction: Float): String {
    val normalizedPercent = (fraction.coerceIn(0f, 1f) * 100f)
    val formatted = String.format(Locale("id", "ID"), "%.1f", normalizedPercent)
        .trimEnd('0')
        .trimEnd(',', '.')
    return "$formatted%"
}
