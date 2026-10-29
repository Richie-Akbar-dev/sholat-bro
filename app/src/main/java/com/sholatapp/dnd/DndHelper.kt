package com.sholatapp.dnd

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

/**
 * Controls the temporary Focus Mode used around a prayer alarm. The helper
 * stores the prior interruption filter only when this app actually changes it,
 * so a user's own DND choice is never overwritten on restore.
 */
object DndHelper {

    private const val PREFS_NAME = "dnd_focus_session"
    private const val KEY_OWNS_SESSION = "owns_session"
    private const val KEY_PREVIOUS_FILTER = "previous_filter"

    fun hasDndPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.isNotificationPolicyAccessGranted
        } else {
            false
        }
    }

    fun requestDndPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    /**
     * Starts or extends an app-owned temporary Priority DND session.
     * Returns true only when this app owns the session and therefore may later
     * restore it. Any pre-existing DND mode is treated as the user's state
     * and remains untouched.
     */
    fun enableDnd(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || !hasDndPermission(context)) {
            return false
        }

        val prefs = prefs(context)
        if (prefs.getBoolean(KEY_OWNS_SESSION, false)) return true

        val notificationManager = notificationManager(context)
        val previousFilter = notificationManager.currentInterruptionFilter
        // Any existing DND filter can be a deliberate user choice (Priority,
        // Alarms only, or Total silence). Do not replace it; Focus is started
        // only from the normal unrestricted state.
        if (previousFilter != NotificationManager.INTERRUPTION_FILTER_ALL) {
            return false
        }

        val changed = runCatching {
            notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }.isSuccess
        if (!changed) return false

        prefs.edit()
            .putInt(KEY_PREVIOUS_FILTER, previousFilter)
            .putBoolean(KEY_OWNS_SESSION, true)
            .apply()
        return true
    }

    /**
     * Restores the exact filter that existed before an app-owned Focus session.
     * If the user changed the filter while the session was active, leave that
     * newer user choice intact.
     */
    fun restoreDndIfOwned(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || !hasDndPermission(context)) return

        val prefs = prefs(context)
        if (!prefs.getBoolean(KEY_OWNS_SESSION, false)) return

        val notificationManager = notificationManager(context)
        val previousFilter = prefs.getInt(
            KEY_PREVIOUS_FILTER,
            NotificationManager.INTERRUPTION_FILTER_ALL
        )
        if (notificationManager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
            runCatching { notificationManager.setInterruptionFilter(previousFilter) }
        }
        clearSession(context)
    }

    fun isAppOwnedSession(context: Context): Boolean =
        prefs(context).getBoolean(KEY_OWNS_SESSION, false)

    private fun clearSession(context: Context) {
        prefs(context).edit()
            .remove(KEY_OWNS_SESSION)
            .remove(KEY_PREVIOUS_FILTER)
            .apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun notificationManager(context: Context): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
}
