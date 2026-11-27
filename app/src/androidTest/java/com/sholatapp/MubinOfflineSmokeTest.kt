package com.sholatapp

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.sholatapp.calculation.PrayerCalculationMethod
import com.sholatapp.calculation.PrayerCalculationPreferences
import com.sholatapp.data.DzikirWidgetSelectionStore
import com.sholatapp.data.LocalPrayerPlaceStore
import com.sholatapp.data.TasbihStateStore
import com.sholatapp.data.TasbihTab
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.notification.NotificationHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Release-gate smoke coverage for the local-first paths. The CI runner disables
 * emulator Wi-Fi and mobile data before this class executes, so these checks
 * also prove that the exercised flows do not require a remote service.
 */
@RunWith(AndroidJUnit4::class)
class MubinOfflineSmokeTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @get:Rule
    val permissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun seedLocalOnlyState() {
        context.getSharedPreferences("sholatapp_prefs", Context.MODE_PRIVATE).edit()
            .clear()
            .putBoolean("is_first_run", false)
            .putString("user_name", "Penguji Offline")
            .commit()
        context.getSharedPreferences("azan_prefs", Context.MODE_PRIVATE).edit()
            .clear()
            .putBoolean("azan_ready", true)
            .commit()
        context.getSharedPreferences("dzikir_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("tasbih_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("dzikir_widget_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("local_prayer_place_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PrayerLocationStore.preferences(context).edit().clear().commit()
        PrayerLocationStore.saveLocation(
            context = context,
            latitude = -7.2575,
            longitude = 112.7521,
            address = "Surabaya",
            detectedTimeZoneId = "Asia/Jakarta"
        )
    }

    @After
    fun closeActivity() {
        scenario?.close()
        scenario = null
    }

    @Test
    fun dzikirPickerPersistsLocally_andPlusOneUpdatesTheDailySummary() {
        launchMain()
        composeRule.onNodeWithTag("bottom_navigation_ZIKIR_DOA").performClick()
        waitForText("Pilih Widget")

        // The old per-card Widget toggle must not return; selection belongs in
        // the one central multi-select dialog.
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Tampil di Widget").fetchSemanticsNodes().size
        )
        composeRule.onNodeWithTag("choose_dzikir_widget").performClick()
        composeRule.onNodeWithText("Pilih Zikir untuk Widget").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_selection_pagi_subhanallah_33").performClick()
        composeRule.onNodeWithText("Simpan (1)").performClick()

        composeRule.waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
            "pagi_subhanallah_33" in DzikirWidgetSelectionStore.selectedIds(context)
        }
        composeRule.onNodeWithText("1 zikir dipilih untuk Widget").assertIsDisplayed()

        composeRule.onNodeWithTag("dzikir_card_pagi_subhanallah_33").performClick()
        composeRule.onNodeWithTag("dzikir_counter_tap").performClick()
        waitForText("1 / 33")

        // Return to the list to validate the hero-card summary uses repetitions
        // rather than waiting until the full 33-count target is reached.
        scenario?.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForText("1 dari 679 bacaan")
        composeRule.onNodeWithText("0,1%").assertIsDisplayed()
    }

    @Test
    fun tasbihFocusPersistsItsOwnLocal999Counter() {
        launchMain()
        composeRule.onNodeWithTag("bottom_navigation_ZIKIR_DOA").performClick()
        waitForTag("open_tasbih_focus")
        composeRule.onNodeWithTag("open_tasbih_focus").performClick()
        waitForTag("tasbih_current_count")
        composeRule.onNodeWithTag("tasbih_counter_tap").performScrollTo().performClick()
        waitForContentDescription("Hitungan tasbih 2")
        waitForLocalCondition("tasbih counter persistence") {
            TasbihStateStore.load(context).currentCount == 2
        }
        composeRule.onNodeWithTag("tasbih_clean_toggle").performClick()
        composeRule.onNodeWithTag("tasbih_tab_ARAB").performClick()
        waitForLocalCondition("tasbih display preferences") {
            TasbihStateStore.load(context).let { it.cleanMode && it.activeTab == TasbihTab.ARAB }
        }

        // Daily Dzikir data keeps its own storage and remains untouched by this
        // independent, long-running 999-count Tasbih.
        assertEquals(0, context.getSharedPreferences("dzikir_prefs", Context.MODE_PRIVATE).all.size)
    }

    @Test
    fun notificationIntentOpensCalmDetail_andJournalShortcutOpensMutabaah() {
        launchMain(
            intent = Intent(context, MainActivity::class.java).apply {
                putExtra(NotificationHelper.EXTRA_OPEN_PRAYER_DETAIL, true)
                putExtra(NotificationHelper.EXTRA_PRAYER_NAME, "Subuh")
                putExtra(NotificationHelper.EXTRA_PRAYER_TIME, "04:23")
                putExtra(NotificationHelper.EXTRA_NOTIFICATION_TYPE, "prayer")
                putExtra(NotificationHelper.EXTRA_NOTIFICATION_TITLE, "Waktunya Subuh!")
                putExtra(NotificationHelper.EXTRA_NOTIFICATION_TIMESTAMP, 1L)
            },
            readyTag = "prayer_notification_detail_sheet"
        )

        waitForTag("prayer_notification_detail_sheet")
        waitForText("Waktu Salat Subuh Telah Tiba")
        composeRule.onNodeWithText("Masjid/area lokal · Area sekitar koordinat Surabaya")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Shahih").assertIsDisplayed()
        composeRule.onNodeWithTag("open_mutabaah_journal").performClick()
        waitForText("MUTABA’AH")
    }

    @Test
    fun settingsRemainLocal_andProfileLoadsWithoutAccount() {
        launchMain()
        composeRule.onNodeWithTag("bottom_navigation_PENGATURAN").performClick()
        waitForText("Metode Perhitungan")

        composeRule.onNodeWithTag("calculation_method").performScrollTo().performClick()
        composeRule.onNodeWithText("Muslim World League").performClick()
        waitForLocalCondition("Muslim World League preference") {
            PrayerCalculationPreferences.get(context) == PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE
        }
        assertEquals(
            true,
            composeRule.onAllNodesWithText("Muslim World League")
                .fetchSemanticsNodes()
                .isNotEmpty()
        )

        composeRule.onNodeWithTag("nearest_mosque_name").performScrollTo()
            .performTextClearance()
        composeRule.onNodeWithTag("nearest_mosque_name").performTextInput("Masjid Uji Lokal")
        // The IME can cover the trailing action on a compact device; scroll
        // the actual save control into the visible viewport before tapping it.
        composeRule.onNodeWithTag("save_nearest_mosque").performScrollTo().performClick()
        waitForLocalCondition("local mosque name") {
            LocalPrayerPlaceStore.mosqueName(context) == "Masjid Uji Lokal"
        }

        composeRule.onNodeWithTag("local_profile").performScrollTo().performClick()
        waitForText("PROFIL LOKAL")
        assertProfileMetricVisible("Total khatam")
        assertProfileMetricVisible("Puasa tercatat")
        assertProfileMetricVisible("Streak Mutaba’ah")
        assertProfileMetricVisible("Streak Tilawah")
    }

    private fun launchMain(
        intent: Intent = Intent(context, MainActivity::class.java),
        readyTag: String = "bottom_navigation_ZIKIR_DOA"
    ) {
        scenario = ActivityScenario.launch(intent)
        waitForTag(readyTag)
    }

    private fun waitForText(text: String) {
        try {
            composeRule.waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            throw AssertionError("Timed out waiting for text: $text", failure)
        }
    }

    private fun waitForContentDescription(description: String) {
        try {
            composeRule.waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                composeRule.onAllNodesWithContentDescription(
                    label = description,
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            throw AssertionError("Timed out waiting for content description: $description", failure)
        }
    }

    private fun waitForLocalCondition(label: String, condition: () -> Boolean) {
        try {
            composeRule.waitUntil(timeoutMillis = UI_TIMEOUT_MS) { condition() }
        } catch (failure: Throwable) {
            throw AssertionError("Timed out waiting for local state: $label", failure)
        }
    }

    private fun assertProfileMetricVisible(label: String) {
        composeRule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
    }

    private fun waitForTag(tag: String) {
        try {
            composeRule.waitUntil(timeoutMillis = UI_TIMEOUT_MS) {
                composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            throw AssertionError("Timed out waiting for test tag: $tag", failure)
        }
    }

    private companion object {
        const val UI_TIMEOUT_MS = 10_000L
    }
}
