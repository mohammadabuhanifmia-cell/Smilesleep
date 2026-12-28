package com.example.smartcontrols

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * Minimal Device Admin receiver (force-lock only) allowing Double-Tap Screen Off
 * to lock the display cleanly without requiring Accessibility Service permissions.
 */
class SmartDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        SmartControlsService.syncFromPrefs(context)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        SmartControlsService.syncFromPrefs(context)
    }
}
