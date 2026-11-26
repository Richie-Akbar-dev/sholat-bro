package com.sholatapp.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sholatapp.calculation.PrayerCalculationPreferences
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.widget.DzikirWidgetReceiver
import com.sholatapp.widget.PrayerWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

/**
 * Rebuilds the local-day schedule shortly after midnight in the prayer
 * location's timezone. The same trigger is intentionally retained when prayer
 * notifications are off: the Salat, Countdown, and Dzikir Widgets still need
 * a reliable date-boundary refresh.
 */
class MidnightRescheduleReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LONGITUDE = "longitude"
        const val EXTRA_LOCATION_NAME = "location_name"
        const val EXTRA_TIME_ZONE_ID = "time_zone_id"
        const val REQUEST_CODE_MIDNIGHT = 9999
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Prayer calculation, preference reads, and RemoteViews rendering can
        // all involve disk/Binder work. Hold the broadcast only while that
        // local work completes instead of doing it on the receiver main thread.
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val fallbackLocation = MidnightLocation(
            latitude = intent.getDoubleExtra(EXTRA_LATITUDE, Double.NaN),
            longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, Double.NaN),
            locationName = intent.getStringExtra(EXTRA_LOCATION_NAME).orEmpty(),
            timeZoneId = intent.getStringExtra(EXTRA_TIME_ZONE_ID)
                ?: TimeZone.getDefault().id
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Update all providers first, so an alarm delivery that is a
                // little late under idle still redraws the newly active date.
                PrayerWidgetReceiver.updateAllWidgets(appContext)
                DzikirWidgetReceiver.updateAllWidgets(appContext)

                val savedLocation = PrayerLocationStore.loadLocation(appContext)
                val location = savedLocation?.let {
                    MidnightLocation(
                        latitude = it.latitude,
                        longitude = it.longitude,
                        locationName = it.address,
                        timeZoneId = it.timeZoneId
                    )
                } ?: fallbackLocation

                if (!location.hasValidCoordinates()) {
                    // Keep a daily trigger even before location setup. This
                    // refreshes the honest empty states and starts using the
                    // chosen local location as soon as it is saved.
                    scheduleMidnightReschedule(
                        context = appContext,
                        timeZoneId = location.timeZoneId
                    )
                    return@launch
                }

                val prefs = PrayerLocationStore.preferences(appContext)
                if (!prefs.getBoolean("alarm_enabled", true)) {
                    // Do not cancel the next midnight trigger merely because
                    // notifications are disabled; Widgets are independent.
                    AlarmScheduler(appContext).cancelPrayerAlarms()
                    scheduleMidnightReschedule(
                        context = appContext,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationName = location.locationName,
                        timeZoneId = location.timeZoneId
                    )
                    return@launch
                }

                runCatching {
                    val locationTimeZone = TimeZone.getTimeZone(location.timeZoneId)
                    PrayerCalculator.calculatePrayerTimes(
                        calendar = Calendar.getInstance(locationTimeZone),
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationName = location.locationName,
                        timeZone = locationTimeZone,
                        method = PrayerCalculationPreferences.get(appContext)
                    )
                }.onSuccess { schedule ->
                    // Scheduling the notification times also replaces this
                    // one-shot trigger with the following local midnight.
                    AlarmScheduler(appContext).schedulePrayerAlarms(schedule)
                    PrayerWidgetReceiver.updateAllWidgets(appContext)
                }.onFailure {
                    // A malformed or transient calculator input must not stop
                    // tomorrow's local rollover from repairing itself.
                    scheduleMidnightReschedule(
                        context = appContext,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationName = location.locationName,
                        timeZoneId = location.timeZoneId
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * Schedules the next exact local 00:00 in [timeZoneId]. Coordinates are
     * optional so the Widget empty state can still be refreshed before initial
     * setup. Date-keyed counters reset by key at this same boundary; no
     * historical records are deleted during the rollover.
     */
    fun scheduleMidnightReschedule(
        context: Context,
        latitude: Double = Double.NaN,
        longitude: Double = Double.NaN,
        locationName: String = "",
        timeZoneId: String = TimeZone.getDefault().id
    ) {
        val timeZone = TimeZone.getTimeZone(timeZoneId)
        val calendar = Calendar.getInstance(timeZone).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val intent = Intent(context, MidnightRescheduleReceiver::class.java).apply {
            putExtra(EXTRA_LATITUDE, latitude)
            putExtra(EXTRA_LONGITUDE, longitude)
            putExtra(EXTRA_LOCATION_NAME, locationName)
            putExtra(EXTRA_TIME_ZONE_ID, timeZone.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MIDNIGHT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    private data class MidnightLocation(
        val latitude: Double,
        val longitude: Double,
        val locationName: String,
        val timeZoneId: String
    ) {
        fun hasValidCoordinates(): Boolean =
            latitude.isFinite() && longitude.isFinite() &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
    }
}
