package com.sholatapp.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.location.PrayerLocationStore
import java.util.Calendar
import java.util.TimeZone

/** Fires at 00:01 in the prayer location's timezone to recalculate daily alarms. */
class MidnightRescheduleReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LONGITUDE = "longitude"
        const val EXTRA_LOCATION_NAME = "location_name"
        const val EXTRA_TIME_ZONE_ID = "time_zone_id"
        const val REQUEST_CODE_MIDNIGHT = 9999
    }

    override fun onReceive(context: Context, intent: Intent) {
        val savedLocation = PrayerLocationStore.loadLocation(context)
        val lat = intent.getDoubleExtra(EXTRA_LATITUDE, savedLocation?.latitude ?: 0.0)
        val lng = intent.getDoubleExtra(EXTRA_LONGITUDE, savedLocation?.longitude ?: 0.0)
        val name = intent.getStringExtra(EXTRA_LOCATION_NAME)
            ?: savedLocation?.address.orEmpty()
        val timeZoneId = intent.getStringExtra(EXTRA_TIME_ZONE_ID)
            ?: savedLocation?.timeZoneId
            ?: TimeZone.getDefault().id
        val timeZone = TimeZone.getTimeZone(timeZoneId)

        if (lat == 0.0 && lng == 0.0) return

        val schedule = PrayerCalculator.calculatePrayerTimes(
            calendar = Calendar.getInstance(),
            latitude = lat,
            longitude = lng,
            locationName = name,
            timeZone = timeZone
        )
        // schedulePrayerAlarms also schedules the following local midnight.
        AlarmScheduler(context).schedulePrayerAlarms(schedule)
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
