package com.sholatapp.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sholatapp.azan.AzanPlaybackService
import com.sholatapp.azan.AzanPlayer
import com.sholatapp.dnd.DndHelper
import com.sholatapp.notification.NotificationHelper
import com.sholatapp.widget.PrayerWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Handles prayer/preparation alarms and the app-owned temporary DND session. */
class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (ACTION_DISABLE_DND == intent.action) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    DndHelper.restoreDndIfOwned(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val prayerName = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val prayerTime = intent.getStringExtra(AlarmScheduler.EXTRA_PRAYER_TIME) ?: return
        val isPrep = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_PREP, false)
        val notificationId = getNotificationId(prayerName, isPrep)

        // Notification creation, history archiving, widget redraw, local
        // Azan lookup, and DND preference access all use local services/files.
        // Keep the receiver alive while doing them outside its main-thread path.
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val notificationHelper = NotificationHelper(appContext)
                notificationHelper.createNotificationChannel()
                val historyArchived: () -> Unit = {}
                if (isPrep) {
                    notificationHelper.showPrepNotification(
                        prayerName = prayerName,
                        prayerTime = prayerTime,
                        notificationId = notificationId,
                        onHistoryArchived = historyArchived,
                        archiveOnCallingThread = true
                    )
                    return@launch
                }

                notificationHelper.showPrayerNotification(
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    notificationId = notificationId,
                    onHistoryArchived = historyArchived,
                    archiveOnCallingThread = true
                )

                // Make the newly due prayer actionable immediately rather than
                // waiting for the Widget's 15-minute periodic refresh.
                PrayerWidgetReceiver.updateAllWidgets(appContext)

                // Foreground playback is resilient when this receiver finishes.
                // A direct-player fallback remains for devices that reject a
                // background foreground-service start.
                if (AzanPlayer(appContext).isAzanAvailable()) {
                    runCatching { AzanPlaybackService.start(appContext) }
                        .onFailure { AzanPlayer(appContext).playAzan() }
                }

                val prefs = appContext.getSharedPreferences("sholat_prefs", Context.MODE_PRIVATE)
                if (prefs.getBoolean("dnd_enabled", false) && DndHelper.enableDnd(appContext)) {
                    scheduleDndDisable(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun getNotificationId(prayerName: String, isPrep: Boolean): Int {
        val base = when (prayerName) {
            "Subuh" -> 1
            "Dzuhur" -> 2
            "Ashar" -> 3
            "Maghrib" -> 4
            "Isya" -> 5
            else -> 0
        }
        return if (isPrep) base + 100 else base + 200
    }

    companion object {
        private const val DND_DURATION_MS = 30 * 60 * 1000L
        private const val ACTION_DISABLE_DND = "com.sholatapp.action.DISABLE_DND"
        private const val REQUEST_CODE_DND_DISABLE = 999

        /** Extends the auto-restore deadline for an app-owned Focus session. */
        fun scheduleDndDisable(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            // FLAG_UPDATE_CURRENT creates this PendingIntent. The platform API
            // is nullable because FLAG_NO_CREATE is also supported, so guard
            // the creation path before handing it to AlarmManager.
            val pendingIntent = dndDisablePendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            val triggerAt = System.currentTimeMillis() + DND_DURATION_MS
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }

        /** Cancels a pending restore when Focus Mode is switched off manually. */
        fun cancelDndDisable(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingIntent = dndDisablePendingIntent(context, PendingIntent.FLAG_NO_CREATE)
            pendingIntent?.let(alarmManager::cancel)
        }

        private fun dndDisablePendingIntent(context: Context, flags: Int): PendingIntent? {
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_DISABLE_DND
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_DND_DISABLE,
                intent,
                flags or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
