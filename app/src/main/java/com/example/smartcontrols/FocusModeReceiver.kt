package com.example.smartcontrols

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class FocusModeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            ACTION_TURN_OFF_FOCUS -> {
                FocusModePrefs.stopFocus(context)
                Toast.makeText(context, "Focus Mode turned off", Toast.LENGTH_SHORT).show()
            }
            ACTION_FOCUS_END_ALARM -> {
                val cfg = FocusModePrefs.get(context)
                if (cfg.active && !cfg.loopUntilTurnedOff) {
                    FocusModePrefs.stopFocus(context)
                    Toast.makeText(context, "Focus session finished!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        const val ACTION_TURN_OFF_FOCUS = "com.example.smartcontrols.ACTION_TURN_OFF_FOCUS"
        const val ACTION_FOCUS_END_ALARM = "com.example.smartcontrols.ACTION_FOCUS_END_ALARM"
    }
}
