package com.example.smartcontrols

import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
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
        title = "Double-Tap Screen Off & Turn On",
        subtitle = "Double-tap to turn your screen off or wake it back on; pauses smartly during videos",
        category = "Screen & Gestures",
        keywords = listOf(
            "double tap", "lock", "screen off", "turn off", "turn on", "wake", "wake up",
            "knock", "sleep", "power button", "close phone", "tap screen", "gesture", "youtube",
            "video", "overlay", "accessibility",
        ),
        icon = Icons.Rounded.TouchApp,
        isBuiltInSheet = true,
    ),
    SmartControlItem(
        id = "focus_mode",
        title = "Focus Mode",
        subtitle = "Pause distracting apps & mute notifications on a schedule while keeping SIM calls & SMS",
        category = "Focus & Productivity",
        keywords = listOf(
            "focus", "focus mode", "block apps", "pause apps", "distraction", "study", "work",
            "notifications", "silence", "mute", "sim calls", "sim sms", "timer", "schedule", "loop",
        ),
        icon = Icons.Rounded.SelfImprovement,
        isBuiltInSheet = true,
    ),
    SmartControlItem(
        id = "app_lock",
        title = "App Lock",
        subtitle = "Lock apps & Phone Settings with PIN, Pattern, Password, Face Unlock & Intruder Selfie",
        category = "Privacy & Security",
        keywords = listOf(
            "app lock", "lock app", "pin", "pattern", "password", "face unlock", "intruder selfie",
            "privacy", "security", "protect", "settings lock", "wallpaper", "security question",
        ),
        icon = Icons.Rounded.Lock,
        isBuiltInSheet = true,
    ),
    SmartControlItem(
        id = "smart_files_hider",
        title = "Smart Files Hider",
        subtitle = "Encrypt & hide private photos, videos, files & apps inside an uninstall-safe vault",
        category = "Privacy & Vault",
        keywords = listOf(
            "hide", "hider", "vault", "files", "photos", "videos", "hide apps", "secret",
            "private", "encrypt", "gallery", "backup", "restore", "smart files hider",
        ),
        icon = Icons.Rounded.VisibilityOff,
        isBuiltInSheet = true,
    ),
    SmartControlItem(
        id = "phone_restriction",
        title = "Phone Restriction Mode",
        subtitle = "Full-screen calm lock on schedule or 15 min at prayer times; dialer & camera stay open",
        category = "Focus & Wellbeing",
        keywords = listOf(
            "restrict", "restriction", "phone lock", "detox", "prayer lock", "salah",
            "emergency code", "dialer", "camera", "digital wellbeing", "calm", "no phone",
        ),
        icon = Icons.Rounded.PhoneDisabled,
        isBuiltInSheet = true,
    ),
)

fun buildSafeSettingsIntent(action: String): Intent =
    Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
