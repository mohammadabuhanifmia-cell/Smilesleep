package com.example.smartcontrols

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Filters incoming notifications while Focus Mode is active.
 * Allows Smilesleep's own Focus notification, plus SIM Phone calls and SIM SMS only when enabled.
 */
class FocusNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _connected.value = true
        FocusModePrefs.load(this)
    }

    override fun onListenerDisconnected() {
        _connected.value = false
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val cfg = FocusModePrefs.get(this)
        if (!cfg.isEffectivelyActive() || !cfg.blockNotifications) return

        val pkg = sbn.packageName.orEmpty()
        if (pkg == packageName) return
        val notification = sbn.notification

        // Always allow system carrier calls if enabled (non-VoIP carrier dialer / telecom)
        val isSimCallPkg = FocusModePrefs.isSimDialerPackage(this, pkg)
        if (cfg.allowSimCalls && isSimCallPkg) return
        if (cfg.allowSimCalls && notification?.category == Notification.CATEGORY_CALL && pkg.startsWith("com.android.")) {
            return
        }

        // Always allow default SIM SMS app if enabled
        val isSimSmsPkg = FocusModePrefs.isSimSmsPackage(this, pkg)
        if (cfg.allowSimSms && isSimSmsPkg) return

        // Suppress all other notifications while Focus Mode is running
        runCatching { cancelNotification(sbn.key) }
    }

    companion object {
        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected.asStateFlow()

        fun isEnabledInSystemSettings(context: Context): Boolean {
            if (_connected.value) return true
            val flat = ComponentName(context, FocusNotificationListenerService::class.java).flattenToString()
            val raw = runCatching {
                Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            }.getOrNull().orEmpty()
            return raw.split(':').any { it.equals(flat, ignoreCase = true) }
        }
    }
}
