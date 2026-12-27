package com.example.smartcontrols

import android.content.Intent
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector

data class UtilityRecommendation(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val imageBase64: String? = null,
    val submittedByUid: String = "",
    val submittedByName: String = "",
    val submittedByEmail: String? = null,
    val submittedByHandle: String? = null,
    val submittedByAvatarBase64: String? = null,
    val status: String = "pending", // pending, done, declined
    val adminMessage: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

data class SmartControlItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val keywords: List<String>,
    val icon: ImageVector,
    val isBuiltInSheet: Boolean = false,
    val settingsIntentAction: String? = null,
)

val SMART_CONTROLS_CATALOG: List<SmartControlItem> = listOf(
    SmartControlItem(
        id = "double_tap_screen_off",
        title = "Double-Tap Screen Off",
        subtitle = "Lock & turn off screen with a double-tap; smartly pauses during videos",
        category = "Screen & Gestures",
        keywords = listOf(
            "double tap", "lock", "screen off", "turn off", "sleep", "power button",
            "close phone", "tap screen", "gesture", "youtube", "video", "overlay", "accessibility",
        ),
        icon = Icons.Rounded.TouchApp,
        isBuiltInSheet = true,
    ),
    SmartControlItem(
        id = "display_brightness",
        title = "Display & Brightness",
        subtitle = "Adjust brightness level, dark mode, auto-brightness, and screen font size",
        category = "Display",
        keywords = listOf("display", "brightness", "dark mode", "theme", "font", "color", "night light", "screen"),
        icon = Icons.Rounded.Brightness6,
        settingsIntentAction = Settings.ACTION_DISPLAY_SETTINGS,
    ),
    SmartControlItem(
        id = "screen_timeout",
        title = "Screen Timeout & Lock",
        subtitle = "Open security and lock settings to customize auto-lock timing",
        category = "Screen & Gestures",
        keywords = listOf("timeout", "auto lock", "sleep time", "security", "pin", "fingerprint", "lock screen"),
        icon = Icons.Rounded.Timer,
        settingsIntentAction = Settings.ACTION_SECURITY_SETTINGS,
    ),
    SmartControlItem(
        id = "do_not_disturb",
        title = "Do Not Disturb",
        subtitle = "Silence alerts, schedule quiet hours, and control notification exceptions",
        category = "Sound & Focus",
        keywords = listOf("dnd", "do not disturb", "mute", "silent", "focus", "quiet", "notifications", "calls"),
        icon = Icons.Rounded.DoNotDisturbOn,
        settingsIntentAction = Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,
    ),
    SmartControlItem(
        id = "battery_saver",
        title = "Battery Saver",
        subtitle = "Reduce background activity and extend standby time across the day",
        category = "Power",
        keywords = listOf("battery", "saver", "power", "drain", "charging", "optimization", "standby"),
        icon = Icons.Rounded.BatterySaver,
        settingsIntentAction = Settings.ACTION_BATTERY_SAVER_SETTINGS,
    ),
    SmartControlItem(
        id = "accessibility_settings",
        title = "Accessibility Shortcuts",
        subtitle = "Manage system accessibility tools, touch timing, and installed services",
        category = "System",
        keywords = listOf("accessibility", "service", "permission", "shortcut", "touch", "assist"),
        icon = Icons.Rounded.AccessibilityNew,
        settingsIntentAction = Settings.ACTION_ACCESSIBILITY_SETTINGS,
    ),
)

fun buildSafeSettingsIntent(action: String): Intent =
    Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
