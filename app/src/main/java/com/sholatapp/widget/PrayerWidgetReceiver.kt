package com.sholatapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sholatapp.R
import com.sholatapp.calculation.PrayerCalculationPreferences
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.data.MahfudzotData
import com.sholatapp.data.PrayerChecklistStore
import com.sholatapp.location.PrayerLocation
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin

/** Widget update worker — runs every 15 minutes to keep widget data fresh. */
class PrayerWidgetUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        PrayerWidgetReceiver.updateAllWidgets(applicationContext)
        Result.success()
    }

    companion object {
        const val UNIQUE_WORK = "prayer_widget_update"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<PrayerWidgetUpdateWorker>(
                15, TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

/** Main Widget provider. Checklist taps are handled by a separate internal receiver. */
class PrayerWidgetReceiver : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                // Rebuilding a schedule and drawing the clock bitmap can be
                // more expensive than a broadcast's main-thread allowance.
                refreshAsync(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // A launcher invokes this on a receiver main thread. Preferences,
        // schedule calculation, Bitmap drawing, and WorkManager setup all
        // belong to the local IO lane instead.
        refreshAsync(context, enqueuePeriodicWorker = true)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refreshAsync(context, enqueuePeriodicWorker = true)
    }

    private fun refreshAsync(context: Context, enqueuePeriodicWorker: Boolean = false) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (enqueuePeriodicWorker) PrayerWidgetUpdateWorker.enqueue(appContext)
                updateAllWidgets(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WorkManager.getInstance(appContext)
                    .cancelUniqueWork(PrayerWidgetUpdateWorker.UNIQUE_WORK)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {

        private data class WidgetPrayer(
            val prayer: PrayerInfo,
            val dateKey: String,
            val isChecked: Boolean
        )

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PrayerWidgetReceiver::class.java)
            )
            ids.forEach { updateWidget(context, manager, it) }
            // Countdown is a separate provider but uses the exact same
            // local schedule source. Keep it synchronized even when Widget 1
            // is not installed, including from midnight/alarm refreshes.
            PrayerCountdownWidgetReceiver.updateAllWidgets(context)
        }

        /** Uses the same saved prayer location and timezone as the main app. */
        internal fun loadCurrentPrayerSchedule(
            context: Context,
            nowMillis: Long = System.currentTimeMillis()
        ): PrayerSchedule? {
            val location = PrayerLocationStore.loadLocation(context) ?: return null
            val calendar = Calendar.getInstance(location.timeZone).apply {
                timeInMillis = nowMillis
            }
            return calculateSchedule(context, location, calendar)
        }

        /** Calculates a schedule for a supplied calendar in the saved prayer timezone. */
        internal fun loadPrayerSchedule(
            context: Context,
            calendar: Calendar
        ): PrayerSchedule? {
            val location = PrayerLocationStore.loadLocation(context) ?: return null
            return calculateSchedule(context, location, calendar)
        }

        private fun calculateSchedule(
            context: Context,
            location: PrayerLocation,
            calendar: Calendar
        ): PrayerSchedule? = runCatching {
            PrayerCalculator.calculatePrayerTimes(
                calendar = calendar,
                latitude = location.latitude,
                longitude = location.longitude,
                locationName = location.address,
                timeZone = location.timeZone,
                method = PrayerCalculationPreferences.get(context)
            )
        }.getOrNull()

        /** Builds the next scheduled prayers across today and tomorrow. */
        private fun upcomingPrayers(
            context: Context,
            schedule: PrayerSchedule,
            nowMillis: Long
        ): List<WidgetPrayer> {
            val location = PrayerLocationStore.loadLocation(context) ?: return emptyList()
            val currentSeconds = schedule.currentSeconds(nowMillis)
            val dayCalendar = schedule.currentCalendar(nowMillis)
            var daySchedule: PrayerSchedule? = schedule
            val result = mutableListOf<WidgetPrayer>()

            for (dayOffset in 0..2) {
                val activeSchedule = daySchedule ?: break
                val prayers = activeSchedule.prayerList
                val startIndex = if (dayOffset == 0) {
                    prayers.indexOfFirst { it.totalSeconds > currentSeconds }
                        .let { if (it == -1) prayers.size else it }
                } else {
                    0
                }
                val dateKey = dateKey(dayCalendar)
                val checked = PrayerChecklistStore.checkedPrayerKeys(context, dateKey)

                for (index in startIndex until prayers.size) {
                    val prayer = prayers[index]
                    result += WidgetPrayer(
                        prayer = prayer,
                        dateKey = dateKey,
                        isChecked = prayer.nameKey in checked
                    )
                }

                dayCalendar.add(Calendar.DAY_OF_YEAR, 1)
                daySchedule = calculateSchedule(context, location, dayCalendar.clone() as Calendar)
            }
            return result
        }

        private fun dateKey(calendar: Calendar): String = String.format(
            Locale.US,
            "%04d%02d%02d",
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        private fun computeState(context: Context): PrayerWidgetState {
            val widgetPrefs = context.getSharedPreferences(
                PrayerWidgetState.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val nowMillis = System.currentTimeMillis()
            val schedule = loadCurrentPrayerSchedule(context, nowMillis)
                ?: return PrayerWidgetState(isLocationAvailable = false)
            val calendar = schedule.currentCalendar(nowMillis)
            val currentSeconds = schedule.currentSeconds(nowMillis)
            val currentDateKey = schedule.currentDateKey(nowMillis)
            val checkedToday = PrayerChecklistStore.checkedPrayerKeys(context, currentDateKey)
            val upcoming = upcomingPrayers(context, schedule, nowMillis)
            val nextScheduled = upcoming.firstOrNull()
                ?: return PrayerWidgetState(isLocationAvailable = false)
            val followingScheduled = upcoming.getOrElse(1) { nextScheduled }

            // The pill prioritizes an unfinished prayer whose time has entered.
            // If every due prayer is complete, show the latest due prayer so its
            // check can still be cancelled from the Widget. Future prayers remain
            // informative only and cannot be marked before their time begins.
            val duePrayers = schedule.prayerList.filter { it.totalSeconds <= currentSeconds }
            val dueUnfinished = duePrayers.firstOrNull { it.nameKey !in checkedToday }
                ?.let { prayer -> WidgetPrayer(prayer, currentDateKey, isChecked = false) }
            val dueChecked = duePrayers.lastOrNull { it.nameKey in checkedToday }
                ?.let { prayer -> WidgetPrayer(prayer, currentDateKey, isChecked = true) }
            val pillPrayer = dueUnfinished ?: dueChecked ?: nextScheduled
            val actionAvailable = dueUnfinished != null || dueChecked != null

            // Mahfudzot changes with the actual next scheduled prayer, not a
            // missed checklist entry shown in the pill.
            val currentKey = "${nextScheduled.dateKey}_${nextScheduled.prayer.nameKey}"
            val lastKey = widgetPrefs.getString(PrayerWidgetState.KEY_LAST_PRAYER_KEY, "")
            var quoteIdx = widgetPrefs.getInt(PrayerWidgetState.KEY_MAHFUDZOT_INDEX, 0)
            if (lastKey != currentKey && MahfudzotData.all.isNotEmpty()) {
                quoteIdx = (quoteIdx + 1 + (0 until MahfudzotData.all.size).random())
                    .mod(MahfudzotData.all.size)
                widgetPrefs.edit()
                    .putInt(PrayerWidgetState.KEY_MAHFUDZOT_INDEX, quoteIdx)
                    .putString(PrayerWidgetState.KEY_LAST_PRAYER_KEY, currentKey)
                    .apply()
            }
            val quote = MahfudzotData.all.getOrNull(quoteIdx) ?: MahfudzotData.all.firstOrNull()

            return PrayerWidgetState(
                isLocationAvailable = true,
                nextPrayerName = pillPrayer.prayer.name,
                nextPrayerNameKey = pillPrayer.prayer.nameKey,
                nextPrayerDateKey = pillPrayer.dateKey,
                nextPrayerTime = pillPrayer.prayer.timeString,
                nextScheduledPrayerTotalSeconds = nextScheduled.prayer.totalSeconds,
                followingScheduledPrayerTotalSeconds = followingScheduled.prayer.totalSeconds,
                currentHour = calendar.get(Calendar.HOUR_OF_DAY),
                currentMinute = calendar.get(Calendar.MINUTE),
                currentSecond = calendar.get(Calendar.SECOND),
                isChecked = pillPrayer.isChecked,
                isChecklistActionAvailable = actionAvailable,
                mahfudzotArabic = quote?.arabic.orEmpty(),
                mahfudzotMeaning = quote?.meaning.orEmpty(),
                showPrayerHands = true
            )
        }

        fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val state = computeState(context)
            val views = RemoteViews(context.packageName, R.layout.prayer_widget_layout)

            // ── Prayer pill ──
            views.setInt(
                R.id.prayer_pill,
                "setBackgroundResource",
                if (state.isChecked) R.drawable.widget_prayer_pill_checked
                else R.drawable.widget_prayer_pill
            )
            views.setTextViewText(
                R.id.prayer_name,
                if (state.isLocationAvailable) state.nextPrayerName else "Lokasi belum tersedia"
            )
            views.setTextColor(R.id.prayer_name, widgetPrayerNameColor(state.isChecked))
            views.setTextViewText(
                R.id.prayer_time,
                if (state.isLocationAvailable) state.nextPrayerTime else "Buka aplikasi"
            )
            views.setTextColor(R.id.prayer_time, widgetPrayerTimeColor(state.isChecked))
            views.setTextViewText(
                R.id.prayer_check,
                when {
                    !state.isLocationAvailable -> "!"
                    state.isChecked -> "\u2611"
                    state.isChecklistActionAvailable -> "\u2610"
                    else -> "\u25CB"
                }
            )
            views.setTextColor(R.id.prayer_check, widgetPrayerCheckColor(state.isChecked))
            val actionText = when {
                !state.isLocationAvailable -> ""
                state.isChecklistActionAvailable && state.isChecked -> "Ketuk untuk batalkan tanda"
                state.isChecklistActionAvailable -> "Ketuk untuk menandai"
                else -> ""
            }
            views.setTextViewText(R.id.prayer_action, actionText)
            views.setViewVisibility(
                R.id.prayer_action,
                if (actionText.isBlank()) View.GONE else View.VISIBLE
            )

            // ── Arabic-only Mahfudzot ──
            views.setTextViewText(
                R.id.quote_arabic,
                if (state.isLocationAvailable) state.mahfudzotArabic else ""
            )
            views.setTextColor(R.id.quote_arabic, WidgetMubinPalette.WarmOffWhite)

            // ── Analog clock: normal hands + two future-prayer hands ──
            views.setImageViewBitmap(
                R.id.analog_clock,
                drawAnalogClock(
                    hour = state.currentHour,
                    minute = state.currentMinute,
                    second = state.currentSecond,
                    nextPrayerTotalSeconds = state.nextScheduledPrayerTotalSeconds,
                    followingPrayerTotalSeconds = state.followingScheduledPrayerTotalSeconds,
                    showPrayerHands = state.showPrayerHands
                )
            )

            // ── Widget body tap → open app Salat tab ──
            val appIntent = Intent(context, com.sholatapp.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_tab", "salat")
            }
            val appPending = PendingIntent.getActivity(
                context,
                widgetId + 1000,
                appIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, appPending)
            // Explicit fallbacks clear stale checklist actions after a state
            // update. The action copy now sits beneath the pill, so it receives
            // the same route rather than becoming a dead visual affordance.
            views.setOnClickPendingIntent(R.id.prayer_check, appPending)
            views.setOnClickPendingIntent(R.id.prayer_pill, appPending)
            views.setOnClickPendingIntent(R.id.prayer_action, appPending)

            // ── Due-prayer checklist tap, handled by an internal receiver ──
            if (state.isLocationAvailable && state.isChecklistActionAvailable &&
                state.nextPrayerNameKey.isNotBlank()
            ) {
                val checkIntent = Intent(context, PrayerChecklistReceiver::class.java).apply {
                    action = PrayerChecklistReceiver.ACTION_TOGGLE_PRAYER
                    data = Uri.parse(
                        "sholatapp://widget/check/$widgetId/${state.nextPrayerDateKey}/${state.nextPrayerNameKey}"
                    )
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    putExtra(PrayerChecklistReceiver.EXTRA_PRAYER_DATE_KEY, state.nextPrayerDateKey)
                    putExtra(PrayerChecklistReceiver.EXTRA_PRAYER_NAME_KEY, state.nextPrayerNameKey)
                }
                val checkPending = PendingIntent.getBroadcast(
                    context,
                    widgetId,
                    checkIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.prayer_check, checkPending)
                views.setOnClickPendingIntent(R.id.prayer_pill, checkPending)
                views.setOnClickPendingIntent(R.id.prayer_action, checkPending)
            }

            manager.updateAppWidget(widgetId, views)
        }

        // ══════════════════════════════════════════════════
        // ANALOG CLOCK: normal time + two next-prayer hands
        // ══════════════════════════════════════════════════
        private fun drawAnalogClock(
            hour: Int,
            minute: Int,
            second: Int,
            nextPrayerTotalSeconds: Int,
            followingPrayerTotalSeconds: Int,
            showPrayerHands: Boolean,
            size: Int = 400
        ): Bitmap {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val cx = size / 2f
            val cy = size / 2f
            val radius = size / 2f - 16f

            val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = WidgetMubinPalette.HeroSurface
            }
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = WidgetMubinPalette.SoftGold
            }
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = WidgetMubinPalette.HeroTextMuted
                strokeWidth = 3f
                strokeCap = Paint.Cap.ROUND
            }
            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = WidgetMubinPalette.SoftGold
            }

            canvas.drawCircle(cx, cy, radius, facePaint)
            framePaint.strokeWidth = 4f
            canvas.drawCircle(cx, cy, radius, framePaint)
            framePaint.strokeWidth = 2f
            canvas.drawCircle(cx, cy, radius - 8f, framePaint)
            for (index in 0 until 12) {
                val angle = Math.toRadians(index * 30.0 - 90.0)
                val outerRadius = radius - 12f
                val innerRadius = radius - 28f
                canvas.drawLine(
                    cx + cos(angle).toFloat() * innerRadius,
                    cy + sin(angle).toFloat() * innerRadius,
                    cx + cos(angle).toFloat() * outerRadius,
                    cy + sin(angle).toFloat() * outerRadius,
                    tickPaint
                )
            }

            // Current time: hour, minute, then second hands. The clock face is
            // refreshed by normal Widget scheduling; prayer markers stay exact
            // to their scheduled time-of-day.
            val hourAngle = Math.toRadians((hour % 12) * 30.0 + minute * 0.5 - 90.0)
            drawHand(
                canvas,
                cx,
                cy,
                hourAngle,
                radius * 0.45f,
                5f,
                WidgetMubinPalette.WarmOffWhite
            )
            val minuteAngle = Math.toRadians(minute * 6.0 + second * 0.1 - 90.0)
            drawHand(
                canvas,
                cx,
                cy,
                minuteAngle,
                radius * 0.65f,
                3.5f,
                WidgetMubinPalette.WarmOffWhite
            )
            val secondAngle = Math.toRadians(second * 6.0 - 90.0)
            drawHand(
                canvas,
                cx,
                cy,
                secondAngle,
                radius * 0.72f,
                1.5f,
                WidgetMubinPalette.SoftGold
            )

            if (showPrayerHands) {
                drawPrayerHand(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    angle = prayerTimeAngle(nextPrayerTotalSeconds),
                    length = radius * 0.74f,
                    width = 4f,
                    color = WidgetMubinPalette.GoldLight,
                    label = "1"
                )
                drawPrayerHand(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    angle = prayerTimeAngle(followingPrayerTotalSeconds),
                    length = radius * 0.62f,
                    width = 2.5f,
                    color = WidgetMubinPalette.GoldMuted,
                    label = "2"
                )
            }

            canvas.drawCircle(cx, cy, 6f, centerPaint)
            return bitmap
        }

        /** Converts an HH:mm:ss value to its 12-hour-clock direction. */
        internal fun prayerTimeAngle(totalSeconds: Int): Double {
            val halfDaySeconds = 12 * 60 * 60
            val normalized = ((totalSeconds % halfDaySeconds) + halfDaySeconds) % halfDaySeconds
            return Math.toRadians(normalized / 120.0 - 90.0)
        }

        private fun drawPrayerHand(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            angle: Double,
            length: Float,
            width: Float,
            color: Int,
            label: String
        ) {
            val tipX = cx + cos(angle).toFloat() * length
            val tipY = cy + sin(angle).toFloat() * length
            val tailLength = length * 0.14f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                strokeWidth = width
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(
                cx - cos(angle).toFloat() * tailLength,
                cy - sin(angle).toFloat() * tailLength,
                tipX,
                tipY,
                paint
            )
            canvas.drawCircle(tipX, tipY, width * 1.35f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
            })
            val labelRadius = length + 19f
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val labelX = cx + cos(angle).toFloat() * labelRadius
            val labelY = cy + sin(angle).toFloat() * labelRadius -
                (labelPaint.ascent() + labelPaint.descent()) / 2f
            canvas.drawText(label, labelX, labelY, labelPaint)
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
                cx + cos(angleRad).toFloat() * length,
                cy + sin(angleRad).toFloat() * length,
                paint
            )
        }
    }
}
