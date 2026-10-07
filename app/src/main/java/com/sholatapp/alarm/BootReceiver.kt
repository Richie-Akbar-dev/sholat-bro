package com.sholatapp.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.location.PrayerLocationStore
import java.util.Calendar

/** Reschedules prayer alarms after a device reboot using the shared location. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val notificationHelper = com.sholatapp.notification.NotificationHelper(context)
        notificationHelper.createNotificationChannel()

        val location = PrayerLocationStore.loadLocation(context) ?: return
        val schedule = PrayerCalculator.calculatePrayerTimes(
            calendar = Calendar.getInstance(),
            latitude = location.latitude,
            longitude = location.longitude,
            locationName = location.address,
            timeZone = location.timeZone
        )
        AlarmScheduler(context).schedulePrayerAlarms(schedule)
    }
}
