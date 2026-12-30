package com.example.smartcontrols

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Ensures Smilesleep Smart Controls & Screen Time Limit enforcement keeps running
 * even if the OS kills the process or the user swipes Smilesleep away from recents.
 */
class SmartControlsWatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appCtx = context.applicationContext
        if (SmartControlsService.isAnySmartControlActive(appCtx)) {
            SmartControlsService.syncFromPrefs(appCtx)
            SmartControlsService.scheduleWatchdog(appCtx, delayMs = 60_000L)
        } else {
            SmartControlsService.cancelWatchdog(appCtx)
        }
    }
}
