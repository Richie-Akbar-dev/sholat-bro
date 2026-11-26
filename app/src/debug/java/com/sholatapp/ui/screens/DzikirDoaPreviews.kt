package com.sholatapp.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sholatapp.data.DoaData
import com.sholatapp.data.DzikirData
import com.sholatapp.model.DzikirCategory
import com.sholatapp.ui.theme.SholatAppTheme

private const val DZIKIR_DOA_PREVIEW_DEVICE = "spec:width=411dp,height=891dp,dpi=420"

private val dzikirPreviewItems = DzikirData.getAllDzikir()
    .filter { it.category == DzikirCategory.PAGI }
    .take(3)

private val doaPreviewItems = DoaData.getAllDoa()
    .take(4)
    .mapIndexed { index, item -> item.copy(isFavorite = index == 0) }

/**
 * Android Studio-only fixtures. They call stateless content surfaces and do not
 * start SharedPreferences, ViewModel, GPS, sensor, alarm, audio, or haptic
 * production behavior.
 */
@Preview(
    name = "Zikir & Doa · daftar zikir",
    showBackground = true,
    showSystemUi = true,
    device = DZIKIR_DOA_PREVIEW_DEVICE
)
@Composable
fun DzikirScreenPreviewCalmPremium() {
    val counts = mapOf(
        dzikirPreviewItems[0].id to 33,
        dzikirPreviewItems[1].id to 12,
        dzikirPreviewItems[2].id to 0
    )
    SholatAppTheme {
        DzikirScreenContent(
            selectedCategory = DzikirCategory.PAGI,
            filteredItems = dzikirPreviewItems,
            totalItemCount = 22,
            totalCompleted = 15,
            dailyCompletedRepetitions = 320,
            dailyTargetRepetitions = 670,
            completedInCategory = 1,
            selectedWidgetCount = 3,
            afterPrayerWindow = DzikirPrayerWindow(
                key = "20261006_dhuhr",
                prayerName = "Dzuhur",
                prayerTime = "11:28"
            ),
            focusedItem = null,
            countFor = { item -> counts[item.id] ?: 0 },
            onCategorySelected = {},
            onOpenItem = {},
            onCloseFocus = {},
            onCount = {},
            onResetCount = {},
            onNextItem = {},
            onPulseHaptic = {},
            onChooseWidget = {},
            onQuranClick = {},
            onDoaClick = {}
        )
    }
}

@Preview(
    name = "Zikir & Doa · fokus tasbih",
    showBackground = true,
    showSystemUi = true,
    device = DZIKIR_DOA_PREVIEW_DEVICE
)
@Composable
fun DzikirTasbihPreviewCalmPremium() {
    val focusedItem = dzikirPreviewItems[0]
    SholatAppTheme {
        DzikirScreenContent(
            selectedCategory = DzikirCategory.PAGI,
            filteredItems = dzikirPreviewItems,
            totalItemCount = 22,
            totalCompleted = 15,
            dailyCompletedRepetitions = 320,
            dailyTargetRepetitions = 670,
            completedInCategory = 1,
            selectedWidgetCount = 3,
            afterPrayerWindow = DzikirPrayerWindow(
                key = "20261006_dhuhr",
                prayerName = "Dzuhur",
                prayerTime = "11:28"
            ),
            focusedItem = focusedItem,
            countFor = { item -> if (item.id == focusedItem.id) 33 else 0 },
            onCategorySelected = {},
            onOpenItem = {},
            onCloseFocus = {},
            onCount = {},
            onResetCount = {},
            onNextItem = {},
            onPulseHaptic = {},
            onChooseWidget = {},
            onQuranClick = {},
            onDoaClick = {}
        )
    }
}

/** Debug-only Kumpulan Doa fixture; favorites remain in-memory only. */
@Preview(
    name = "Zikir & Doa · kumpulan doa",
    showBackground = true,
    showSystemUi = true,
    device = DZIKIR_DOA_PREVIEW_DEVICE
)
@Composable
fun DoaScreenPreviewCalmPremium() {
    SholatAppTheme {
        DoaScreenContent(
            allDoaCount = DoaData.getAllDoa().size,
            selectedCategory = null,
            searchQuery = "",
            filteredDoa = doaPreviewItems,
            onBack = {},
            onCategorySelected = {},
            onSearchQueryChange = {},
            onClearSearch = {},
            onToggleFavorite = {}
        )
    }
}
