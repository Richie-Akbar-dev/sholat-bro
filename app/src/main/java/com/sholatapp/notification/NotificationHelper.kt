package com.sholatapp.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.sholatapp.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Helper for creating and showing prayer time notifications.
 */
class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "prayer_time_channel"
        const val CHANNEL_NAME = "Waktu Sholat"
        const val CHANNEL_DESC = "Notifikasi waktu sholat dan pengingat azan"

        const val PREP_CHANNEL_ID = "prep_alarm_channel"
        const val PREP_CHANNEL_NAME = "Pengingat Sholat"
        const val PREP_CHANNEL_DESC = "Alarm 20 menit sebelum waktu sholat"

        const val EXTRA_OPEN_PRAYER_DETAIL = "open_prayer_notification_detail"
        const val EXTRA_PRAYER_NAME = "notification_prayer_name"
        const val EXTRA_PRAYER_TIME = "notification_prayer_time"
        const val EXTRA_NOTIFICATION_TYPE = "notification_type"
        const val EXTRA_NOTIFICATION_TITLE = "notification_title"
        const val EXTRA_NOTIFICATION_TIMESTAMP = "notification_timestamp"

        /** JSON archive work must not occupy an alarm receiver's main thread. */
        private val historyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /**
     * Create notification channels (required for Android 8.0+).
     */
    fun createNotificationChannel() {
        // Notification channels were introduced in Android 8.0. Notifications on
        // Android 7.0–7.1 work without them, so never instantiate this API there.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        // Main prayer channel
        val mainChannel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESC
            enableVibration(true)
            vibrationPattern = longArrayOf(200, 300, 200, 300)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(mainChannel)

        // Prep alarm channel
        val prepChannel = NotificationChannel(
            PREP_CHANNEL_ID,
            PREP_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = PREP_CHANNEL_DESC
            enableVibration(true)
            vibrationPattern = longArrayOf(500, 200, 500, 200, 500, 200)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(prepChannel)
    }

    /**
     * Show a prayer time notification (azan time).
     */
    fun showPrayerNotification(
        prayerName: String,
        prayerTime: String,
        notificationId: Int,
        onHistoryArchived: (() -> Unit)? = null,
        /** Caller must already be on Dispatchers.IO when true. */
        archiveOnCallingThread: Boolean = false
    ) {
        val title = "Waktunya $prayerName!"
        val message = "Sudah masuk waktu $prayerName pukul $prayerTime. Segera laksanakan sholat."
        val timestamp = System.currentTimeMillis()
        val pendingIntent = prayerDetailPendingIntent(
            notificationId = notificationId,
            prayerName = prayerName,
            prayerTime = prayerTime,
            title = title,
            type = "prayer",
            timestampMillis = timestamp
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Sudah masuk waktu $prayerName pukul $prayerTime.\nSegera laksanakan sholat.")
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(notificationId, notification)
        recordHistory(
            title = title,
            message = message,
            type = "prayer",
            prayerName = prayerName,
            prayerTime = prayerTime,
            timestampMillis = timestamp,
            onHistoryArchived = onHistoryArchived,
            archiveOnCallingThread = archiveOnCallingThread
        )
    }

    /**
     * Show a prep alarm notification (20 min before prayer).
     */
    fun showPrepNotification(
        prayerName: String,
        prayerTime: String,
        notificationId: Int,
        onHistoryArchived: (() -> Unit)? = null,
        /** Caller must already be on Dispatchers.IO when true. */
        archiveOnCallingThread: Boolean = false
    ) {
        val title = "Bangun! $prayerName dalam 20 menit"
        val message = "Waktu $prayerName pukul $prayerTime. Segera bersiap-siap dan berwudhu."
        val timestamp = System.currentTimeMillis()
        val pendingIntent = prayerDetailPendingIntent(
            notificationId = notificationId,
            prayerName = prayerName,
            prayerTime = prayerTime,
            title = title,
            type = "prep",
            timestampMillis = timestamp
        )
        val notification = NotificationCompat.Builder(context, PREP_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Waktu $prayerName pukul $prayerTime.\nSegera bersiap-siap dan berwudhu.")
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(notificationId, notification)
        recordHistory(
            title = title,
            message = message,
            type = "prep",
            prayerName = prayerName,
            prayerTime = prayerTime,
            timestampMillis = timestamp,
            onHistoryArchived = onHistoryArchived,
            archiveOnCallingThread = archiveOnCallingThread
        )
    }

    private fun recordHistory(
        title: String,
        message: String,
        type: String,
        prayerName: String,
        prayerTime: String,
        timestampMillis: Long,
        onHistoryArchived: (() -> Unit)?,
        archiveOnCallingThread: Boolean
    ) {
        val archive = {
            try {
                runCatching {
                    NotificationHistoryStore.record(
                        context = context.applicationContext,
                        title = title,
                        message = message,
                        type = type,
                        prayerName = prayerName,
                        prayerTime = prayerTime,
                        timestampMillis = timestampMillis
                    )
                }
            } finally {
                // A BroadcastReceiver can retain its async lifecycle until the
                // archive finishes, while ordinary callers can omit this hook.
                onHistoryArchived?.invoke()
            }
        }
        if (archiveOnCallingThread) {
            archive()
        } else {
            historyScope.launch { archive() }
        }
    }

    private fun prayerDetailPendingIntent(
        notificationId: Int,
        prayerName: String,
        prayerTime: String,
        title: String,
        type: String,
        timestampMillis: Long
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_PRAYER_DETAIL, true)
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_PRAYER_TIME, prayerTime)
            putExtra(EXTRA_NOTIFICATION_TYPE, type)
            putExtra(EXTRA_NOTIFICATION_TITLE, title)
            putExtra(EXTRA_NOTIFICATION_TIMESTAMP, timestampMillis)
        }
        return PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancelNotification(notificationId: Int) {
        notificationManager.cancel(notificationId)
    }

    fun cancelAllNotifications() {
        notificationManager.cancelAll()
    }
}
