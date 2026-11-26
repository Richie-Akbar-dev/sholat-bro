package com.sholatapp.azan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sholatapp.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

/**
 * Owns prayer-time Azan playback outside a short-lived BroadcastReceiver.
 * Running as a media foreground service keeps the process alive during playback
 * and exposes a clear Stop action in the system notification.
 */
class AzanPlaybackService : Service() {

    private val playbackScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val playbackToken = AtomicLong(0L)
    private val playerLock = Any()

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopPlayback()
            ACTION_PLAY, null -> startPlayback()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        playbackToken.incrementAndGet()
        // Service teardown can arrive before a queued IO task starts. Release
        // defensively here as well so an orphaned player never keeps audio alive.
        releasePlayer()
        playbackScope.cancel()
        super.onDestroy()
    }

    private fun startPlayback() {
        createChannel()
        // Android requires foreground promotion promptly, but source preference
        // reads, custom-file checks, raw-resource descriptors, and MediaPlayer
        // preparation all happen below on Dispatchers.IO.
        startAsForeground()
        val token = playbackToken.incrementAndGet()
        playbackScope.launch {
            releasePlayer()
            if (token != playbackToken.get()) return@launch

            val azanPlayer = AzanPlayer(applicationContext)
            val customFile = azanPlayer.getCustomAzanFile()
            val resourceId = azanPlayer.getSelectedAzanOption().resourceId
            if (customFile == null && resourceId <= 0) {
                stopPlayback()
                return@launch
            }

            val player = MediaPlayer()
            val prepared = runCatching {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                if (customFile != null) {
                    player.setDataSource(customFile.absolutePath)
                } else {
                    val descriptor = requireNotNull(
                        applicationContext.resources.openRawResourceFd(resourceId)
                    ) { "Audio Azan tidak ditemukan" }
                    try {
                        player.setDataSource(
                            descriptor.fileDescriptor,
                            descriptor.startOffset,
                            descriptor.length
                        )
                    } finally {
                        descriptor.close()
                    }
                }
                player.setOnPreparedListener { preparedPlayer ->
                    if (token == playbackToken.get()) {
                        preparedPlayer.start()
                    } else {
                        runCatching { preparedPlayer.release() }
                    }
                }
                player.setOnCompletionListener {
                    if (token == playbackToken.get()) stopPlayback()
                }
                player.setOnErrorListener { _, _, _ ->
                    if (token == playbackToken.get()) stopPlayback()
                    true
                }
                val stillCurrent = synchronized(playerLock) {
                    if (token == playbackToken.get()) {
                        mediaPlayer = player
                        true
                    } else {
                        false
                    }
                }
                if (!stillCurrent) {
                    runCatching { player.release() }
                    false
                } else {
                    player.prepareAsync()
                    true
                }
            }.getOrDefault(false)

            if (!prepared) {
                runCatching { player.release() }
                if (token == playbackToken.get()) stopPlayback()
            }
        }
    }

    private fun stopPlayback() {
        playbackToken.incrementAndGet()
        playbackScope.launch { releasePlayer() }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlayer() {
        val player = synchronized(playerLock) {
            mediaPlayer.also { mediaPlayer = null }
        } ?: return
        runCatching {
            if (player.isPlaying) player.stop()
            player.reset()
            player.release()
        }
    }

    private fun startAsForeground() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Azan sedang diputar")
            .setContentText("Ketuk Berhenti untuk menghentikan pemutaran Azan.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    REQUEST_OPEN_APP,
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("open_tab", "salat")
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .addAction(
                android.R.drawable.ic_media_pause,
                "Berhenti",
                PendingIntent.getService(
                    this,
                    REQUEST_STOP,
                    Intent(this, AzanPlaybackService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pemutaran Azan",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Kontrol pemutaran Azan saat waktu salat masuk"
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "azan_playback_channel"
        private const val NOTIFICATION_ID = 700
        private const val REQUEST_STOP = 701
        private const val REQUEST_OPEN_APP = 702

        const val ACTION_PLAY = "com.sholatapp.azan.action.PLAY"
        const val ACTION_STOP = "com.sholatapp.azan.action.STOP"

        fun start(context: Context) {
            val intent = Intent(context, AzanPlaybackService::class.java).setAction(ACTION_PLAY)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
