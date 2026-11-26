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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

/** Reschedules local alarms and Widget rollover after a device reboot. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationHelper(appContext).createNotificationChannel()
                // A restart invalidates the temporary 30-minute Focus timer.
                // Restore only a session this app had created, preserving any
                // user change made in system settings.
                DndHelper.restoreDndIfOwned(appContext)

                // Widgets remain useful when notifications are disabled. The
                // prayer provider also refreshes the Countdown Widget.
                PrayerWidgetReceiver.updateAllWidgets(appContext)
                DzikirWidgetReceiver.updateAllWidgets(appContext)

                val location = PrayerLocationStore.loadLocation(appContext)
                if (location == null) {
                    MidnightRescheduleReceiver().scheduleMidnightReschedule(
                        context = appContext,
                        timeZoneId = TimeZone.getDefault().id
                    )
                    return@launch
                }

                // Restore the daily rollover first. It stays scheduled even
                // with notification opt-in off so all Widget date states heal
                // after reboot and at the next local midnight.
                MidnightRescheduleReceiver().scheduleMidnightReschedule(
                    context = appContext,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    locationName = location.address,
                    timeZoneId = location.timeZoneId
                )

                val prefs = PrayerLocationStore.preferences(appContext)
                if (!prefs.getBoolean("alarm_enabled", true)) return@launch

                runCatching {
                    PrayerCalculator.calculatePrayerTimes(
                        calendar = Calendar.getInstance(location.timeZone),
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationName = location.address,
                        timeZone = location.timeZone,
                        method = PrayerCalculationPreferences.get(appContext)
                    )
                }.onSuccess { schedule ->
                    AlarmScheduler(appContext).schedulePrayerAlarms(schedule)
                    PrayerWidgetReceiver.updateAllWidgets(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
