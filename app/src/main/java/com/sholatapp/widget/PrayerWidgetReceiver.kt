package com.sholatapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.view.View
import android.widget.RemoteViews
import androidx.work.*
import com.sholatapp.R
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.data.MahfudzotData
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.PrayerSchedule
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Widget update worker — runs every 15 minutes to keep widget data fresh.
 * On some devices, minimum period is 15 min.
 */
class PrayerWidgetUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        PrayerWidgetReceiver.updateAllWidgets(applicationContext)
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK = "prayer_widget_update"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<PrayerWidgetUpdateWorker>(
                15, TimeUnit.MINUTES
            ).setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

/**
 * Main widget receiver — handles lifecycle, checkbox clicks, and rendering.
 */
class PrayerWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        PrayerWidgetUpdateWorker.enqueue(context)
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        PrayerWidgetUpdateWorker.enqueue(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WorkManager.getInstance(context)
            .cancelUniqueWork(PrayerWidgetUpdateWorker.UNIQUE_WORK)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_CHECK_PRAYER) {
            handleCheckPrayer(context)
            // Re-render all widgets
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerWidgetReceiver::class.java)
                )
            ids.forEach { updateWidget(context, manager, it) }
        }
    }

    companion object {
        const val ACTION_CHECK_PRAYER = "com.sholatapp.widget.CHECK_PRAYER"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerWidgetReceiver::class.java)
            )
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun handleCheckPrayer(context: Context) {
            val prefs = context.getSharedPreferences(
                PrayerWidgetState.PREFS_NAME, Context.MODE_PRIVATE
            )
            val schedule = loadPrayerSchedule(context) ?: return
            val currentSec = schedule.currentSeconds()
            val today = schedule.currentDateKey()

            val nextPrayer = schedule.prayerList
                .firstOrNull { it.totalSeconds > currentSec }
                ?: schedule.prayerList.firstOrNull() ?: return

            val checkedKey = "${today}_${nextPrayer.nameKey}"
            prefs.edit().putBoolean(checkedKey, true).apply()
        }

        /**
         * Uses the same location store as the main app and alarm receivers.
         * No default Jakarta coordinate is used when a user location is absent.
         */
        private fun loadPrayerSchedule(context: Context): PrayerSchedule? {
            val location = PrayerLocationStore.loadLocation(context) ?: return null
            return try {
                PrayerCalculator.calculatePrayerTimes(
                    calendar = Calendar.getInstance(),
                    latitude = location.latitude,
                    longitude = location.longitude,
                    locationName = location.address,
                    timeZone = location.timeZone
                )
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        private fun computeState(context: Context): PrayerWidgetState {
            val prefs = context.getSharedPreferences(
                PrayerWidgetState.PREFS_NAME, Context.MODE_PRIVATE
            )
            val schedule = loadPrayerSchedule(context)
                ?: return PrayerWidgetState(isLocationAvailable = false)
            val cal = schedule.currentCalendar()
            val h = cal.get(Calendar.HOUR_OF_DAY)
            val m = cal.get(Calendar.MINUTE)
            val s = cal.get(Calendar.SECOND)
            val currentSec = schedule.currentSeconds()
            val today = schedule.currentDateKey()

            // Find next prayer, skipping checked ones
            val prayers = schedule.prayerList
            var nextIdx = prayers.indexOfFirst { it.totalSeconds > currentSec }
            if (nextIdx == -1) nextIdx = 0

            var finalIdx = nextIdx
            for (i in prayers.indices) {
                val idx = (nextIdx + i) % prayers.size
                val key = "${today}_${prayers[idx].nameKey}"
                if (!prefs.getBoolean(key, false)) {
                    finalIdx = idx
                    break
                }
            }

            val nextPrayer = prayers[finalIdx]
            val secondIdx = (finalIdx + 1) % prayers.size
            val isChecked = prefs.getBoolean(
                "${today}_${nextPrayer.nameKey}", false
            )

            // Minutes until prayer
            var minutesUntil = (nextPrayer.totalSeconds - currentSec) / 60
            if (minutesUntil < 0) minutesUntil += 1440

            // Mahfudzot quote — change per prayer transition
            val lastKey = prefs.getString(
                PrayerWidgetState.KEY_LAST_PRAYER_KEY, ""
            )
            val currentKey = nextPrayer.nameKey
            var quoteIdx = prefs.getInt(
                PrayerWidgetState.KEY_MAHFUDZOT_INDEX, 0
            )

            if (lastKey != currentKey) {
                quoteIdx = (quoteIdx + 1 + (0 until MahfudzotData.all.size).random())
                    .mod(MahfudzotData.all.size)
                prefs.edit()
                    .putInt(PrayerWidgetState.KEY_MAHFUDZOT_INDEX, quoteIdx)
                    .putString(PrayerWidgetState.KEY_LAST_PRAYER_KEY, currentKey)
                    .apply()
            }

            val quote = MahfudzotData.all.getOrElse(quoteIdx) {
                MahfudzotData.all[0]
            }

            return PrayerWidgetState(
                isLocationAvailable = true,
                nextPrayerName = nextPrayer.name,
                nextPrayerTime = nextPrayer.timeString,
                nextPrayerTotalSeconds = nextPrayer.totalSeconds,
                secondPrayerTotalSeconds = prayers[secondIdx].totalSeconds,
                currentHour = h,
                currentMinute = m,
                currentSecond = s,
                isChecked = isChecked,
                mahfudzotArabic = quote.arabic,
                mahfudzotMeaning = quote.meaning,
                minutesUntilPrayer = minutesUntil,
                isPrayerPassed = minutesUntil < 0
            )
        }

        fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val state = computeState(context)
            val views = RemoteViews(context.packageName, R.layout.prayer_widget_layout)

            // ── Prayer pill background ──
            val pillAlpha = if (state.isChecked || state.isPrayerPassed) 0.3f else 1.0f
            val pillColor = if (pillAlpha >= 1.0f) 0xFF143D30.toInt()
            else 0x4D143D30.toInt()
            views.setInt(R.id.prayer_pill, "setBackgroundColor", pillColor)

            // ── Prayer name (gold) ──
            views.setTextViewText(
                R.id.prayer_name,
                if (state.isLocationAvailable) "Sholat ${state.nextPrayerName}"
                else "Lokasi belum tersedia"
            )
            val nameColor = if (state.isChecked || state.isPrayerPassed)
                0x80D4AF37.toInt() else 0xFFD4AF37.toInt()
            views.setTextColor(R.id.prayer_name, nameColor)

            // ── Prayer time (bright gold) ──
            views.setTextViewText(
                R.id.prayer_time,
                if (state.isLocationAvailable) state.nextPrayerTime else "Buka aplikasi"
            )
            val timeColor = if (state.isChecked || state.isPrayerPassed)
                0x80E8C84A.toInt() else 0xFFE8C84A.toInt()
            views.setTextColor(R.id.prayer_time, timeColor)

            // ── Checkbox ──
            views.setTextViewText(
                R.id.prayer_check,
                if (!state.isLocationAvailable) "!"
                else if (state.isChecked) "\u2611" else "\u2610"
            )
            views.setTextColor(
                R.id.prayer_check,
                if (state.isChecked) 0xFFD4AF37.toInt() else 0xFFFFFFFF.toInt()
            )

            // ── Arabic quote (white) ──
            views.setTextViewText(
                R.id.quote_arabic,
                if (state.isLocationAvailable) state.mahfudzotArabic else ""
            )
            views.setTextColor(R.id.quote_arabic, 0xFFFFFFFF.toInt())

            // ── Translation (cream) ──
            views.setTextViewText(
                R.id.quote_meaning,
                if (state.isLocationAvailable) "\"${state.mahfudzotMeaning}\""
                else "Izinkan lokasi untuk jadwal salat yang tepat"
            )
            views.setTextColor(R.id.quote_meaning, 0xFFD4D4C8.toInt())

            // ── Analog clock bitmap ──
            val clockBitmap = drawAnalogClock(
                hour = state.currentHour,
                minute = state.currentMinute,
                second = state.currentSecond,
                alarm1Minutes = (state.nextPrayerTotalSeconds / 60) % 60,
                alarm2Minutes = (state.secondPrayerTotalSeconds / 60) % 60
            )
            views.setImageViewBitmap(R.id.analog_clock, clockBitmap)

            // ── Checkbox click → mark prayer done ──
            val checkIntent = Intent(context, PrayerWidgetReceiver::class.java).apply {
                action = ACTION_CHECK_PRAYER
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            val checkPending = PendingIntent.getBroadcast(
                context,
                widgetId,
                checkIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.prayer_check, checkPending)

            // ── Widget body click → open app Salat tab ──
            val appIntent = Intent(context, com.sholatapp.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", "salat")
            }
            val appPending = PendingIntent.getActivity(
                context,
                widgetId + 1000,
                appIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, appPending)

            manager.updateAppWidget(widgetId, views)
        }

        // ══════════════════════════════════════════════════
        //  ANALOG CLOCK DRAWING (5 hands)
        // ══════════════════════════════════════════════════

        private fun drawAnalogClock(
            hour: Int,
            minute: Int,
            second: Int,
            alarm1Minutes: Int,
            alarm2Minutes: Int,
            size: Int = 400
        ): Bitmap {
            val bitmap = Bitmap.createBitmap(
                size, size, Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bitmap)
            val cx = size / 2f
            val cy = size / 2f
            val radius = size / 2f - 16f

            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = 0xFF8B7226.toInt()
            }
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = 0xFFC8C8C8.toInt()
                strokeWidth = 3f
                strokeCap = Paint.Cap.ROUND
            }
            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = 0xFFD4AF37.toInt()
            }

            // ── Double circle frame ──
            framePaint.strokeWidth = 4f
            canvas.drawCircle(cx, cy, radius, framePaint)
            framePaint.strokeWidth = 2f
            canvas.drawCircle(cx, cy, radius - 8f, framePaint)

            // ── 12 tick marks ──
            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30.0) - 90.0)
                val outerR = radius - 12f
                val innerR = radius - 28f
                canvas.drawLine(
                    cx + Math.cos(angle).toFloat() * innerR,
                    cy + Math.sin(angle).toFloat() * innerR,
                    cx + Math.cos(angle).toFloat() * outerR,
                    cy + Math.sin(angle).toFloat() * outerR,
                    tickPaint
                )
            }

            // ── Hand: Hour (white, short, thick) ──
            val hourAngle = Math.toRadians(
                ((hour % 12) * 30.0 + minute * 0.5) - 90.0
            )
            val hourLen = radius * 0.45f
            drawHand(canvas, cx, cy, hourAngle, hourLen, 5f, 0xFFFFFFFF.toInt())

            // ── Hand: Minute (white, long, medium) ──
            val minAngle = Math.toRadians(
                (minute * 6.0 + second * 0.1) - 90.0
            )
            val minLen = radius * 0.65f
            drawHand(canvas, cx, cy, minAngle, minLen, 3.5f, 0xFFFFFFFF.toInt())

            // ── Hand: Second (gold, longest, thin) ──
            val secAngle = Math.toRadians((second * 6.0) - 90.0)
            val secLen = radius * 0.72f
            drawHand(canvas, cx, cy, secAngle, secLen, 1.5f, 0xFFD4AF37.toInt())

            // ── Hand: Alarm 1 — next prayer (bright gold, medium, thick) ──
            val a1Angle = Math.toRadians((alarm1Minutes * 6.0) - 90.0)
            val a1Len = radius * 0.55f
            drawHand(
                canvas, cx, cy, a1Angle, a1Len, 4f, 0xFFFFD700.toInt()
            )

            // ── Hand: Alarm 2 — prayer after next (dim gold, medium, thin) ──
            val a2Angle = Math.toRadians((alarm2Minutes * 6.0) - 90.0)
            val a2Len = radius * 0.50f
            drawHand(
                canvas, cx, cy, a2Angle, a2Len, 2.5f, 0xFF8B7226.toInt()
            )

            // ── Center dot (gold) ──
            canvas.drawCircle(cx, cy, 6f, centerPaint)

            return bitmap
        }

        private fun drawHand(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            angleRad: Double,
            length: Float,
            width: Float,
            color: Int
        ) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                strokeWidth = width
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(
                cx,
                cy,
                cx + Math.cos(angleRad).toFloat() * length,
                cy + Math.sin(angleRad).toFloat() * length,
                paint
            )
        }
    }
}
