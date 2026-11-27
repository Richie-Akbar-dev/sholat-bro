package com.sholatapp.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.sholatapp.MainActivity
import com.sholatapp.R
import com.sholatapp.model.PrayerInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.min

/**
 * A separate, transparent 2x2 widget for the current prayer window.
 *
 * It deliberately delegates the sub-hour seconds to Android's native
 * [android.widget.Chronometer].  The receiver therefore only wakes for a
 * minute boundary while the compact HH:MM view is shown, and for the next
 * prayer-window boundary once the live MM:SS view takes over.
 */
class PrayerCountdownWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        refreshAsync(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refreshAsync(context)
    }

    override fun onDisabled(context: Context) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                cancelRefresh(appContext)
            } finally {
                pendingResult.finish()
            }
        }
        super.onDisabled(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                // Schedule calculation and bitmap drawing are local but not
                // main-thread work for a BroadcastReceiver.
                refreshAsync(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    private fun refreshAsync(context: Context) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_REFRESH =
            "com.sholatapp.widget.action.REFRESH_PRAYER_COUNTDOWN"
        private const val REFRESH_REQUEST_CODE = 2_204
        private const val ONE_MINUTE_MILLIS = 60_000L
        private const val ONE_HOUR_MILLIS = 60 * ONE_MINUTE_MILLIS
        private const val MIN_WINDOW_MILLIS = 1_000L

        /** A single interval shown by the widget's ring and countdown. */
        private data class CountdownWindow(
            val label: String,
            val targetName: String,
            val startedAtMillis: Long,
            val targetAtMillis: Long
        ) {
            val suffix: String
                get() = "sampai $targetName"
        }

        /**
         * Updates every installed Countdown Widget and schedules only its next
         * meaningful refresh.  The alarm is non-waking: the launcher sees the
         * exact live seconds through Chronometer without a per-second receiver.
         */
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PrayerCountdownWidgetReceiver::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            if (widgetIds.isEmpty()) {
                cancelRefresh(context)
                return
            }

            val nowMillis = System.currentTimeMillis()
            val window = calculateWindow(context, nowMillis)
            widgetIds.forEach { widgetId ->
                updateWidget(context, manager, widgetId, window, nowMillis)
            }

            if (window == null) {
                cancelRefresh(context)
            } else {
                scheduleNextRefresh(context, window, nowMillis)
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            window: CountdownWindow?,
            nowMillis: Long
        ) {
            val views = RemoteViews(
                context.packageName,
                R.layout.prayer_countdown_widget_layout
            )

            if (window == null) {
                views.setTextViewText(R.id.countdown_label, "Atur lokasi salat")
                views.setTextViewText(R.id.countdown_static, "--:--")
                views.setTextViewText(R.id.countdown_suffix, "Buka aplikasi")
                views.setViewVisibility(R.id.countdown_static, View.VISIBLE)
                views.setViewVisibility(R.id.countdown_timer, View.GONE)
                views.setChronometer(
                    R.id.countdown_timer,
                    SystemClock.elapsedRealtime(),
                    null,
                    false
                )
                views.setImageViewBitmap(R.id.countdown_ring, drawRing(0f))
            } else {
                val remainingMillis = (window.targetAtMillis - nowMillis)
                    .coerceAtLeast(0L)
                val totalMillis = (window.targetAtMillis - window.startedAtMillis)
                    .coerceAtLeast(MIN_WINDOW_MILLIS)
                val remainingFraction = remainingMillis.toFloat() / totalMillis.toFloat()

                views.setTextViewText(R.id.countdown_label, window.label)
                views.setTextViewText(R.id.countdown_suffix, window.suffix)
                views.setImageViewBitmap(
                    R.id.countdown_ring,
                    drawRing(remainingFraction.coerceIn(0f, 1f))
                )

                if (remainingMillis >= ONE_HOUR_MILLIS) {
                    views.setTextViewText(
                        R.id.countdown_static,
                        formatHoursAndMinutes(remainingMillis)
                    )
                    views.setViewVisibility(R.id.countdown_static, View.VISIBLE)
                    views.setViewVisibility(R.id.countdown_timer, View.GONE)
                    views.setChronometer(
                        R.id.countdown_timer,
                        SystemClock.elapsedRealtime(),
                        null,
                        false
                    )
                } else {
                    // Chronometer's base must use elapsedRealtime rather than
                    // wall-clock time. It keeps drawing MM:SS while the widget
                    // is on-screen with no service, loop, or wake lock.
                    val countdownBase = SystemClock.elapsedRealtime() + remainingMillis
                    views.setChronometer(
                        R.id.countdown_timer,
                        countdownBase,
                        null,
                        true
                    )
                    views.setChronometerCountDown(R.id.countdown_timer, true)
                    views.setViewVisibility(R.id.countdown_static, View.GONE)
                    views.setViewVisibility(R.id.countdown_timer, View.VISIBLE)
                }
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", "salat")
                data = Uri.parse("sholatapp://widget/countdown/$widgetId")
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                widgetId + 2_000,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.countdown_root, openAppPendingIntent)
            manager.updateAppWidget(widgetId, views)
        }

        /**
         * Maps every local moment to the agreed prayer-window behaviour:
         * Subuh → Syuruq, each active prayer → the following boundary, and
         * inactive daylight / night gaps → the next prayer.
         */
        private fun calculateWindow(
            context: Context,
            nowMillis: Long
        ): CountdownWindow? {
            val today = PrayerWidgetReceiver.loadCurrentPrayerSchedule(context, nowMillis) ?: return null
            val todayCalendar = today.currentCalendar(nowMillis)
            val yesterdayCalendar = (todayCalendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            val tomorrowCalendar = (todayCalendar.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val yesterday = PrayerWidgetReceiver.loadPrayerSchedule(context, yesterdayCalendar)
            val tomorrow = PrayerWidgetReceiver.loadPrayerSchedule(context, tomorrowCalendar)

            val fajr = timeAt(todayCalendar, today.fajr)
            val sunrise = timeAt(todayCalendar, today.sunrise)
            val dhuhr = timeAt(todayCalendar, today.dhuhr)
            val asr = timeAt(todayCalendar, today.asr)
            val maghrib = timeAt(todayCalendar, today.maghrib)
            val isha = timeAt(todayCalendar, today.isha)
            val yesterdayIsha = yesterday?.let {
                timeAt(yesterdayCalendar, it.isha)
            } ?: (fajr - 6 * ONE_HOUR_MILLIS)
            val tomorrowFajr = tomorrow?.let {
                timeAt(tomorrowCalendar, it.fajr)
            } ?: (fajr + 24 * ONE_HOUR_MILLIS)

            return when {
                nowMillis < fajr -> CountdownWindow(
                    label = "Menuju ${today.fajr.name}",
                    targetName = today.fajr.name,
                    startedAtMillis = yesterdayIsha,
                    targetAtMillis = fajr
                )

                nowMillis < sunrise -> CountdownWindow(
                    label = "${today.fajr.name} tersisa",
                    targetName = today.sunrise.name,
                    startedAtMillis = fajr,
                    targetAtMillis = sunrise
                )

                nowMillis < dhuhr -> CountdownWindow(
                    label = "Menuju ${today.dhuhr.name}",
                    targetName = today.dhuhr.name,
                    startedAtMillis = sunrise,
                    targetAtMillis = dhuhr
                )

                nowMillis < asr -> CountdownWindow(
                    label = "${today.dhuhr.name} tersisa",
                    targetName = today.asr.name,
                    startedAtMillis = dhuhr,
                    targetAtMillis = asr
                )

                nowMillis < maghrib -> CountdownWindow(
                    label = "${today.asr.name} tersisa",
                    targetName = today.maghrib.name,
                    startedAtMillis = asr,
                    targetAtMillis = maghrib
                )

                nowMillis < isha -> CountdownWindow(
                    label = "${today.maghrib.name} tersisa",
                    targetName = today.isha.name,
                    startedAtMillis = maghrib,
                    targetAtMillis = isha
                )

                else -> CountdownWindow(
                    label = "${today.isha.name} tersisa",
                    targetName = today.fajr.name,
                    startedAtMillis = isha,
                    targetAtMillis = tomorrowFajr
                )
            }.normalized()
        }

        /** Keeps a malformed calculator result from producing a zero-length ring. */
        private fun CountdownWindow.normalized(): CountdownWindow {
            if (targetAtMillis > startedAtMillis) return this
            return copy(targetAtMillis = startedAtMillis + MIN_WINDOW_MILLIS)
        }

        private fun timeAt(day: Calendar, prayer: PrayerInfo): Long {
            return (day.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, prayer.hour)
                set(Calendar.MINUTE, prayer.minute)
                set(Calendar.SECOND, prayer.second.toInt())
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        private fun formatHoursAndMinutes(remainingMillis: Long): String {
            val totalMinutes = (remainingMillis / ONE_MINUTE_MILLIS).toInt()
            return String.format(
                Locale.US,
                "%02d:%02d",
                totalMinutes / 60,
                totalMinutes % 60
            )
        }

        /**
         * Uses a transparent bitmap rather than a panel drawable, preserving
         * the user's wallpaper around and inside the countdown ring.
         */
        private fun drawRing(remainingFraction: Float, size: Int = 420): Bitmap {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val inset = 22f
            val bounds = RectF(inset, inset, size - inset, size - inset)

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 13f
                strokeCap = Paint.Cap.ROUND
                color = WidgetMubinPalette.CountdownTrack
            }
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 13f
                strokeCap = Paint.Cap.ROUND
                color = WidgetMubinPalette.GoldLight
                setShadowLayer(5f, 0f, 1f, WidgetMubinPalette.CountdownShadow)
            }

            canvas.drawArc(bounds, 0f, 360f, false, trackPaint)
            val sweep = 360f * remainingFraction.coerceIn(0f, 1f)
            if (sweep > 0f) {
                canvas.drawArc(bounds, -90f, sweep, false, progressPaint)
            }
            return bitmap
        }

        private fun scheduleNextRefresh(
            context: Context,
            window: CountdownWindow,
            nowMillis: Long
        ) {
            val remainingMillis = (window.targetAtMillis - nowMillis).coerceAtLeast(0L)
            val nextMinute = ((nowMillis / ONE_MINUTE_MILLIS) + 1L) * ONE_MINUTE_MILLIS
            // While HH:MM is visible, the static text and bitmap ring need one
            // inexpensive non-waking refresh per minute. Below an hour, native
            // Chronometer renders every second; only the window boundary needs
            // another receiver update.
            val requestedTrigger = if (remainingMillis >= ONE_HOUR_MILLIS) {
                min(
                    nextMinute,
                    window.targetAtMillis - ONE_HOUR_MILLIS + MIN_WINDOW_MILLIS
                )
            } else {
                window.targetAtMillis + MIN_WINDOW_MILLIS
            }
            val triggerAtMillis = requestedTrigger.coerceAtLeast(nowMillis + MIN_WINDOW_MILLIS)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(refreshPendingIntent(context))
            // RTC (not RTC_WAKEUP) preserves battery: Android delivers it when
            // the device is awake instead of holding the device awake solely
            // for a widget redraw.
            alarmManager.set(AlarmManager.RTC, triggerAtMillis, refreshPendingIntent(context))
        }

        private fun cancelRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(refreshPendingIntent(context))
        }

        private fun refreshPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, PrayerCountdownWidgetReceiver::class.java).apply {
                action = ACTION_REFRESH
                data = Uri.parse("sholatapp://widget/prayer-countdown/refresh")
            }
            return PendingIntent.getBroadcast(
                context,
                REFRESH_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
