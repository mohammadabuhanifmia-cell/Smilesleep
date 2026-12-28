package com.example.smartcontrols

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TapZonePosition(val id: String, val label: String, val description: String) {
    TOP_STRIP("top_strip", "Top Edge Strip", "Quiet strip along the top edge near the status bar."),
    RIGHT_EDGE("right_edge", "Right Side Edge", "Slim thumb-friendly strip along the right side."),
    LEFT_EDGE("left_edge", "Left Side Edge", "Slim thumb-friendly strip along the left side."),
    BOTTOM_RIGHT("bottom_right", "Bottom-Right Corner", "Compact zone near the bottom-right corner."),
    BOTTOM_LEFT("bottom_left", "Bottom-Left Corner", "Compact zone near the bottom-left corner.");

    companion object {
        fun fromId(id: String?): TapZonePosition = entries.firstOrNull { it.id == id } ?: TOP_STRIP
    }
}

data class DoubleTapScreenOffConfig(
    val enabled: Boolean = false,
    val doubleTapTurnOnEnabled: Boolean = false,
    val wakeSensitivity: Int = 2, // 1=Gentle, 2=Balanced, 3=Firm
    val smartVideoProtection: Boolean = true,
    val zonePosition: TapZonePosition = TapZonePosition.TOP_STRIP,
    val zoneSizeDp: Int = 56,
    val doubleTapWindowMs: Int = 360,
    val showZoneOutline: Boolean = true,
    val hapticFeedback: Boolean = true,
)

object SmartScreenOffPrefs {
    private const val PREFS_NAME = "smart_controls_prefs"
    private const val KEY_ENABLED = "double_tap_enabled"
    private const val KEY_TURN_ON_ENABLED = "double_tap_turn_on_enabled"
    private const val KEY_WAKE_SENSITIVITY = "wake_sensitivity"
    private const val KEY_VIDEO_PROTECTION = "smart_video_protection"
    private const val KEY_ZONE_POSITION = "zone_position"
    private const val KEY_ZONE_SIZE_DP = "zone_size_dp"
    private const val KEY_DOUBLE_TAP_WINDOW_MS = "double_tap_window_ms"
    private const val KEY_SHOW_OUTLINE = "show_zone_outline"
    private const val KEY_HAPTIC = "haptic_feedback"

    private val _config = MutableStateFlow(DoubleTapScreenOffConfig())
    val config: StateFlow<DoubleTapScreenOffConfig> = _config.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): DoubleTapScreenOffConfig {
        val p = prefs(context)
        val cfg = DoubleTapScreenOffConfig(
            enabled = p.getBoolean(KEY_ENABLED, false),
            doubleTapTurnOnEnabled = p.getBoolean(KEY_TURN_ON_ENABLED, false),
            wakeSensitivity = p.getInt(KEY_WAKE_SENSITIVITY, 2).coerceIn(1, 3),
            smartVideoProtection = p.getBoolean(KEY_VIDEO_PROTECTION, true),
            zonePosition = TapZonePosition.fromId(p.getString(KEY_ZONE_POSITION, TapZonePosition.TOP_STRIP.id)),
            zoneSizeDp = p.getInt(KEY_ZONE_SIZE_DP, 56).coerceIn(36, 96),
            doubleTapWindowMs = p.getInt(KEY_DOUBLE_TAP_WINDOW_MS, 360).coerceIn(220, 550),
            showZoneOutline = p.getBoolean(KEY_SHOW_OUTLINE, true),
            hapticFeedback = p.getBoolean(KEY_HAPTIC, true),
        )
        _config.value = cfg
        loaded = true
        return cfg
    }

    fun get(context: Context): DoubleTapScreenOffConfig =
        if (loaded) _config.value else load(context)

    fun update(context: Context, transform: (DoubleTapScreenOffConfig) -> DoubleTapScreenOffConfig) {
        val current = get(context)
        val next = transform(current)
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, next.enabled)
            .putBoolean(KEY_TURN_ON_ENABLED, next.doubleTapTurnOnEnabled)
            .putInt(KEY_WAKE_SENSITIVITY, next.wakeSensitivity.coerceIn(1, 3))
            .putBoolean(KEY_VIDEO_PROTECTION, next.smartVideoProtection)
            .putString(KEY_ZONE_POSITION, next.zonePosition.id)
            .putInt(KEY_ZONE_SIZE_DP, next.zoneSizeDp.coerceIn(36, 96))
            .putInt(KEY_DOUBLE_TAP_WINDOW_MS, next.doubleTapWindowMs.coerceIn(220, 550))
            .putBoolean(KEY_SHOW_OUTLINE, next.showZoneOutline)
            .putBoolean(KEY_HAPTIC, next.hapticFeedback)
            .apply()
        _config.value = next
        SmartControlsService.syncFromPrefs(context)
        SmartControlsService.refreshOverlayFromPrefs()
        SmartControlsService.refreshWakeSensorFromPrefs()
    }
}
