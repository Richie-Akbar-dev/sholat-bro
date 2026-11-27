package com.sholatapp.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import java.util.Calendar

/**
 * Schedules exact alarms for each prayer time in the prayer location's timezone.
 * Also schedules prep alarms and a daily local-midnight rescheduler.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    // First preference access happens from the IO scheduling paths, not while
    // a ViewModel is being constructed on the main thread.
    private val prefs by lazy { PrayerLocationStore.preferences(context) }
    private val prepMinutes = 20

    fun schedulePrayerAlarms(schedule: PrayerSchedule) {
        // The local-midnight trigger also keeps installed Widgets current, so
        // do not cancel it merely because notification times are rebuilt.
        cancelPrayerAlarms()
        val prepEnabled = prefs.getBoolean("prep_alarm_enabled", true)

        schedule.prayerList.forEach { prayer ->
            schedulePrayerAlarm(prayer, schedule)
            if (prepEnabled) schedulePrepAlarm(prayer, schedule)
        }

        scheduleMidnightWidgetRefresh(schedule)
    }

    /**
     * Keeps the date-boundary refresh independent from notification opt-in.
     * Widgets need a fresh local date even when a user has disabled azan or
     * preparation notifications.
     */
    fun scheduleMidnightWidgetRefresh(schedule: PrayerSchedule) {
        MidnightRescheduleReceiver().scheduleMidnightReschedule(
            context = context,
            latitude = schedule.latitude,
            longitude = schedule.longitude,
            locationName = schedule.locationName,
            timeZoneId = schedule.timeZoneId
        )
    }

    /** Keeps an honest empty Widget state fresh before location setup. */
    fun scheduleMidnightWidgetRefresh(timeZoneId: String) {
        MidnightRescheduleReceiver().scheduleMidnightReschedule(
            context = context,
            timeZoneId = timeZoneId
        )
    }

    private fun schedulePrayerAlarm(prayer: PrayerInfo, schedule: PrayerSchedule) {
        val calendar = Calendar.getInstance(schedule.timeZone).apply {
            set(Calendar.HOUR_OF_DAY, prayer.hour)
            set(Calendar.MINUTE, prayer.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_NAME, prayer.name)
            putExtra(EXTRA_PRAYER_TIME, prayer.timeString)
            putExtra(EXTRA_LOCATION, schedule.locationName)
            putExtra(EXTRA_IS_PREP, false)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            getRequestCode(prayer.nameKey),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleWakeupAlarm(calendar.timeInMillis, pendingIntent)
    }

    private fun schedulePrepAlarm(prayer: PrayerInfo, schedule: PrayerSchedule) {
        val calendar = Calendar.getInstance(schedule.timeZone).apply {
            set(Calendar.HOUR_OF_DAY, prayer.hour)
            set(Calendar.MINUTE, prayer.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -prepMinutes)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_NAME, prayer.name)
            putExtra(EXTRA_PRAYER_TIME, prayer.timeString)
            putExtra(EXTRA_LOCATION, schedule.locationName)
            putExtra(EXTRA_IS_PREP, true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            getRequestCode(prayer.nameKey, isPrep = true),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleWakeupAlarm(calendar.timeInMillis, pendingIntent)
    }

    /**
     * Uses an inexact idle-aware alarm when Android's exact-alarm special access
     * is unavailable, rather than crashing while the user is still deciding on
     * that permission.
     */
    private fun scheduleWakeupAlarm(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    /** Cancels only the azan and preparation notifications. */
    fun cancelPrayerAlarms() {
        val prayerKeys = listOf(
            PrayerInfo.FAJR,
            PrayerInfo.DHUHR,
            PrayerInfo.ASR,
            PrayerInfo.MAGHRIB,
            PrayerInfo.ISHA
        )

        prayerKeys.forEach { key ->
            cancelAlarm(key, isPrep = false)
            cancelAlarm(key, isPrep = true)
        }
    }

    /**
     * Cancels both notification alarms and the local-midnight Widget refresh.
     * Normal Settings toggles should use [cancelPrayerAlarms] so date rollover
     * remains reliable for installed Widgets.
     */
    fun cancelAllAlarms() {
        cancelPrayerAlarms()
        val midnightIntent = Intent(context, MidnightRescheduleReceiver::class.java)
        val midnightPi = PendingIntent.getBroadcast(
            context,
            MidnightRescheduleReceiver.REQUEST_CODE_MIDNIGHT,
            midnightIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        midnightPi?.let { alarmManager.cancel(it) }
    }

    private fun cancelAlarm(prayerKey: String, isPrep: Boolean) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            getRequestCode(prayerKey, isPrep),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let { alarmManager.cancel(it) }
    }

    fun rescheduleAlarms(schedule: PrayerSchedule) {
        schedulePrayerAlarms(schedule)
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun getRequestCode(prayerKey: String, isPrep: Boolean = false): Int {
        val base = when (prayerKey) {
            PrayerInfo.FAJR -> 1001
            PrayerInfo.DHUHR -> 1002
            PrayerInfo.ASR -> 1003
            PrayerInfo.MAGHRIB -> 1004
            PrayerInfo.ISHA -> 1005
            else -> 1000
        }
        return if (isPrep) base + 1000 else base
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_PRAYER_TIME = "prayer_time"
        const val EXTRA_LOCATION = "location"
        const val EXTRA_IS_PREP = "is_prep_alarm"
    }
}
