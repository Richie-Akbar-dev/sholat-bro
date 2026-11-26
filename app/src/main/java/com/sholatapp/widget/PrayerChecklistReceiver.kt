package com.sholatapp.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sholatapp.data.PrayerChecklistStore
import com.sholatapp.data.PrayerCompletionPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Internal-only endpoint for Widget checklist taps. A PendingIntent created by
 * the app can still reach this receiver, while other apps cannot forge a
 * completion broadcast through the exported AppWidgetProvider.
 */
class PrayerChecklistReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE_PRAYER) return

        val dateKey = intent.getStringExtra(EXTRA_PRAYER_DATE_KEY)
        val prayerKey = intent.getStringExtra(EXTRA_PRAYER_NAME_KEY)
        if (!PrayerChecklistStore.isValidDateKey(dateKey) ||
            !PrayerChecklistStore.isSupportedPrayerKey(prayerKey)
        ) {
            return
        }
        val safeDateKey = dateKey ?: return
        val safePrayerKey = prayerKey ?: return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val schedule = PrayerWidgetReceiver.loadCurrentPrayerSchedule(appContext) ?: return@launch
                val checked = PrayerChecklistStore.checkedPrayerKeys(appContext, safeDateKey)
                val canToggle = if (safePrayerKey in checked) {
                    PrayerCompletionPolicy.canUnmark(schedule, safeDateKey, safePrayerKey)
                } else {
                    PrayerCompletionPolicy.canMark(schedule, safeDateKey, safePrayerKey)
                }
                if (!canToggle) return@launch

                if (safePrayerKey in checked) {
                    PrayerChecklistStore.unmarkChecked(appContext, safeDateKey, safePrayerKey)
                } else {
                    PrayerChecklistStore.markChecked(appContext, safeDateKey, safePrayerKey)
                }
                PrayerWidgetReceiver.updateAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_PRAYER = "com.sholatapp.widget.TOGGLE_PRAYER"
        const val EXTRA_PRAYER_DATE_KEY = "extra_prayer_date_key"
        const val EXTRA_PRAYER_NAME_KEY = "extra_prayer_name_key"
    }
}
