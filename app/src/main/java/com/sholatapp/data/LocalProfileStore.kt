package com.sholatapp.data

import android.content.Context

/** A privacy-preserving profile snapshot composed only from on-device stores. */
data class LocalProfileSummary(
    val totalKhatam: Int,
    val totalFastingDays: Int,
    val mutabaahStreak: Int,
    val tilawahStreak: Int
)

object LocalProfileStore {
    /** Call from Dispatchers.IO when rendering a profile or refreshing a cache. */
    fun load(context: Context): LocalProfileSummary {
        val tilawahProgress = TilawahData.getProgress(context)
        return LocalProfileSummary(
            totalKhatam = TilawahData.totalCompletedKhatam(context),
            totalFastingDays = FastingProgressStore.totalCompleted(context),
            mutabaahStreak = WorshipActivityStore.completeDayStreak(context),
            tilawahStreak = tilawahProgress.currentStreak
        )
    }
}
