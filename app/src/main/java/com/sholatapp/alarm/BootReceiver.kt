package com.sholatapp.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sholatapp.calculation.PrayerCalculationPreferences
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.dnd.DndHelper
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.notification.NotificationHelper
import com.sholatapp.widget.DzikirWidgetReceiver
import com.sholatapp.widget.PrayerWidgetReceiver
import java.util.Calendar

/** Reschedules enabled prayer alarms after a device reboot using saved location. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        NotificationHelper(context).createNotificationChannel()
        // A restart invalidates the temporary 30-minute Focus timer. Restore
        // only a session this app had created, preserving any user change.
        DndHelper.restoreDndIfOwned(context)
        // Widgets remain useful even when prayer notifications are disabled.
        // This also restores the separate countdown Widget's next refresh.
        PrayerWidgetReceiver.updateAllWidgets(context)
        DzikirWidgetReceiver.updateAllWidgets(context)

        val prefs = PrayerLocationStore.preferences(context)
        if (!prefs.getBoolean("alarm_enabled", true)) return

        val location = PrayerLocationStore.loadLocation(context) ?: return
        runCatching {
            PrayerCalculator.calculatePrayerTimes(
                calendar = Calendar.getInstance(),
                latitude = location.latitude,
                longitude = location.longitude,
                locationName = location.address,
                timeZone = location.timeZone,
                method = PrayerCalculationPreferences.get(context)
            )
        }.onSuccess { schedule ->
            AlarmScheduler(context).schedulePrayerAlarms(schedule)
            PrayerWidgetReceiver.updateAllWidgets(context)
        }
    }
}
