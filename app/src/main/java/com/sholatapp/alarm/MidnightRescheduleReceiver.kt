package com.sholatapp.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sholatapp.calculation.PrayerCalculationPreferences
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.widget.PrayerWidgetReceiver
import java.util.Calendar
import java.util.TimeZone

/** Fires at 00:01 in the prayer-location timezone to recalculate daily alarms. */
class MidnightRescheduleReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LONGITUDE = "longitude"
        const val EXTRA_LOCATION_NAME = "location_name"
        const val EXTRA_TIME_ZONE_ID = "time_zone_id"
        const val REQUEST_CODE_MIDNIGHT = 9999
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Keep prayer Widgets current even when notifications are off.
        // PrayerWidgetReceiver delegates to the separate countdown provider.
        PrayerWidgetReceiver.updateAllWidgets(context)

        val prefs = PrayerLocationStore.preferences(context)
        if (!prefs.getBoolean("alarm_enabled", true)) {
            AlarmScheduler(context).cancelAllAlarms()
            return
        }

        // Prefer the latest saved location; extras only keep compatibility with
        // an alarm created before the shared location store was introduced.
        val savedLocation = PrayerLocationStore.loadLocation(context)
        val latitude = savedLocation?.latitude
            ?: intent.getDoubleExtra(EXTRA_LATITUDE, Double.NaN)
        val longitude = savedLocation?.longitude
            ?: intent.getDoubleExtra(EXTRA_LONGITUDE, Double.NaN)
        if (!latitude.isFinite() || !longitude.isFinite() ||
            latitude !in -90.0..90.0 || longitude !in -180.0..180.0
        ) {
            return
        }

        val locationName = savedLocation?.address
            ?: intent.getStringExtra(EXTRA_LOCATION_NAME).orEmpty()
        val timeZone = savedLocation?.timeZone ?: TimeZone.getTimeZone(
            intent.getStringExtra(EXTRA_TIME_ZONE_ID) ?: TimeZone.getDefault().id
        )

        runCatching {
            PrayerCalculator.calculatePrayerTimes(
                calendar = Calendar.getInstance(),
                latitude = latitude,
                longitude = longitude,
                locationName = locationName,
                timeZone = timeZone,
                method = PrayerCalculationPreferences.get(context)
            )
        }.onSuccess { schedule ->
            // This also schedules the following local midnight.
            AlarmScheduler(context).schedulePrayerAlarms(schedule)
            PrayerWidgetReceiver.updateAllWidgets(context)
        }
    }

    /** Schedule the next 00:01 at the prayer location. */
    fun scheduleMidnightReschedule(
        context: Context,
        latitude: Double,
        longitude: Double,
        locationName: String,
        timeZoneId: String
    ) {
        val timeZone = TimeZone.getTimeZone(timeZoneId)
        val calendar = Calendar.getInstance(timeZone).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val intent = Intent(context, MidnightRescheduleReceiver::class.java).apply {
            putExtra(EXTRA_LATITUDE, latitude)
            putExtra(EXTRA_LONGITUDE, longitude)
            putExtra(EXTRA_LOCATION_NAME, locationName)
            putExtra(EXTRA_TIME_ZONE_ID, timeZone.id)
        }
        val pendingIntent = android.app.PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MIDNIGHT,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }
}
