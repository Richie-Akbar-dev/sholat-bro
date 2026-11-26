package com.sholatapp.azan
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.sholatapp.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Handles playing bundled and custom azan audio.
 * Supports 3 built-in azan sounds: Makkah, Madinah, Mishary Alafasy.
 */
class AzanPlayer(private val context: Context) {

    /**
     * Azan options available in the app.
     * resourceId: 0 means it's a custom azan (path stored in prefs).
     */
    data class AzanOption(
        val id: String,
        val name: String,
        val description: String,
        val resourceId: Int
    )

    companion object {
        private const val PREFS_NAME = "azan_prefs"
        private const val KEY_SELECTED_AZAN = "selected_azan"
        private const val KEY_CUSTOM_AZAN = "custom_azan_path"
        private const val KEY_AZAN_READY = "azan_ready"

        val ALL_AZAN_OPTIONS = listOf(
            AzanOption(
                id = "makkah",
                name = "Makkah",
                description = "Adzan Masjidil Haram, Mekkah",
                resourceId = R.raw.azan_makkah
            ),
            AzanOption(
                id = "madinah",
                name = "Madinah",
                description = "Adzan Masjid Nabawi, Madinah",
                resourceId = R.raw.azan_madinah
            ),
            AzanOption(
                id = "mishary",
                name = "Mishary Alafasy",
                description = "Adzan oleh Mishary Rashid Alafasy",
                resourceId = R.raw.azan_mishary
            )
        )

        /**
         * Get the default azan option.
         */
        val DEFAULT_AZAN = ALL_AZAN_OPTIONS[0] // Makkah
    }

    // Preview/file reads and MediaPlayer.prepare() can block. Serialize them
    // off the UI dispatcher and invalidate older requests on every new action.
    private val playerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val playerMutex = Mutex()
    private val playbackToken = AtomicLong(0L)
    private var mediaPlayer: MediaPlayer? = null

    /**
     * Get the currently selected azan option ID.
     */
    fun getSelectedAzanId(): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SELECTED_AZAN, DEFAULT_AZAN.id) ?: DEFAULT_AZAN.id
    }

    /**
     * Get the AzanOption object for the currently selected azan.
     */
    fun getSelectedAzanOption(): AzanOption {
        val id = getSelectedAzanId()
        return ALL_AZAN_OPTIONS.find { it.id == id } ?: DEFAULT_AZAN
    }

    /**
     * Set the selected azan by ID and save to preferences.
     */
    fun setSelectedAzan(azanId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_AZAN, azanId)
            .putBoolean(KEY_AZAN_READY, true)
            .apply()
    }

    /**
     * Check if an azan has been selected (for first-run flow).
     */
    fun hasSelectedAzan(): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(KEY_SELECTED_AZAN) || prefs.getBoolean(KEY_AZAN_READY, false)
    }

    /**
     * Marks the first-run picker as completed while retaining the default azan.
     * This lets a user skip choosing a voice without returning to onboarding.
     */
    fun markAzanPickerCompleted() {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AZAN_READY, true)
            .apply()
    }

    /**
     * Check if azan audio is available.
     */
    fun isAzanAvailable(): Boolean {
        if (getCustomAzanFile()?.exists() == true) return true
        return getSelectedAzanOption().resourceId > 0
    }

    /**
     * Play the Azan audio. Preference/file reads and synchronous prepare() stay
     * on the local IO lane; a later stop or preview invalidates this request.
     */
    fun playAzan() {
        val token = playbackToken.incrementAndGet()
        playerScope.launch {
            playerMutex.withLock {
                releasePlayer()
                if (token != playbackToken.get()) return@withLock

                val customFile = getCustomAzanFile()
                if (customFile != null && customFile.exists()) {
                    playFile(customFile, token)
                    return@withLock
                }

                getSelectedAzanOption().resourceId.takeIf { it > 0 }?.let { resourceId ->
                    playResource(resourceId, token)
                }
            }
        }
    }

    /**
     * Play a specific bundled option for the picker preview without blocking
     * Compose input or the frame renderer.
     */
    fun playPreview(azanId: String) {
        val resourceId = ALL_AZAN_OPTIONS.firstOrNull { it.id == azanId }?.resourceId ?: return
        val token = playbackToken.incrementAndGet()
        playerScope.launch {
            playerMutex.withLock {
                releasePlayer()
                if (resourceId > 0 && token == playbackToken.get()) {
                    playResource(resourceId, token)
                }
            }
        }
    }

    /** Stops playback asynchronously so release never occupies the UI thread. */
    fun stopAzan() {
        playbackToken.incrementAndGet()
        playerScope.launch {
            playerMutex.withLock { releasePlayer() }
        }
    }

    /**
     * Retained for callers that only need a best-effort status. The app does
     * not use it to drive UI state, so no frame-critical path depends on it.
     */
    fun isPlaying(): Boolean = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    // --- Custom azan support ---

    fun setCustomAzanPath(path: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_AZAN, path)
            .putBoolean(KEY_AZAN_READY, true)
            .apply()
    }

    fun getCustomAzanFile(): File? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val path = prefs.getString(KEY_CUSTOM_AZAN, null) ?: return null
        val file = File(path)
        return if (file.exists()) file else null
    }

    fun clearCustomAzan() {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_CUSTOM_AZAN)
            .apply()
    }

    // --- Private helpers ---

    private fun playResource(resourceId: Int, token: Long) {
        var player: MediaPlayer? = null
        runCatching {
            val descriptor = requireNotNull(context.resources.openRawResourceFd(resourceId)) {
                "Audio Azan tidak ditemukan"
            }
            val preparedPlayer = MediaPlayer()
            player = preparedPlayer
            try {
                preparedPlayer.setAudioAttributes(audioAttributes())
                preparedPlayer.setDataSource(
                    descriptor.fileDescriptor,
                    descriptor.startOffset,
                    descriptor.length
                )
                preparedPlayer.prepare()
            } finally {
                descriptor.close()
            }
            startPreparedPlayer(preparedPlayer, token)
        }.onFailure {
            runCatching { player?.release() }
        }
    }

    private fun playFile(file: File, token: Long) {
        var player: MediaPlayer? = null
        runCatching {
            val preparedPlayer = MediaPlayer()
            player = preparedPlayer
            preparedPlayer.apply {
                setAudioAttributes(audioAttributes())
                setDataSource(file.absolutePath)
                prepare()
            }
            startPreparedPlayer(preparedPlayer, token)
        }.onFailure {
            runCatching { player?.release() }
        }
    }

    private fun audioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /** Called while [playerMutex] is held on Dispatchers.IO. */
    private fun startPreparedPlayer(player: MediaPlayer, token: Long) {
        if (token != playbackToken.get()) {
            runCatching { player.release() }
            return
        }
        mediaPlayer = player
        player.setOnCompletionListener { completedPlayer ->
            playerScope.launch {
                playerMutex.withLock {
                    if (mediaPlayer === completedPlayer) {
                        runCatching { completedPlayer.release() }
                        mediaPlayer = null
                    }
                }
            }
        }
        player.start()
    }

    /** Called while [playerMutex] is held on Dispatchers.IO. */
    private fun releasePlayer() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (player.isPlaying) player.stop()
            player.reset()
            player.release()
        }
    }
}
