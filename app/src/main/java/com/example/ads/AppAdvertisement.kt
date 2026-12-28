package com.example.ads

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class AppAdvertisement(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val sourceLabel: String = "",
    val colorHex: String = "#111111",
    val active: Boolean = true,
    val actionRoute: String = "",
    val actionLabel: String = "",
    val createdBy: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

data class AdColorPreset(
    val name: String,
    val hex: String,
)

val AD_COLOR_PRESETS: List<AdColorPreset> = listOf(
    AdColorPreset("Obsidian", "#111111"),
    AdColorPreset("Clean White", "#FFFFFF"),
    AdColorPreset("Soft Gray", "#F3F3F5"),
    AdColorPreset("Slate", "#27272A"),
    AdColorPreset("Emerald", "#047857"),
    AdColorPreset("Amber", "#B45309"),
    AdColorPreset("Crimson", "#BE123C"),
    AdColorPreset("Teal", "#0F766E"),
)

val AD_APP_ROUTES: List<Pair<String, String>> = listOf(
    "" to "None",
    "explore" to "Explore",
    "arena" to "Arena",
    "library" to "Library",
    "alarms" to "Alarms",
    "prayer" to "Prayer",
    "sleep_mode" to "Sleep Mode",
    "sky_lanterns" to "Sky Lanterns",
    "dream_guard" to "Dream Guard",
    "ai" to "AI Assistant",
    "analytics" to "Analytics",
    "explore_hub" to "Explore Hub",
    "nightly" to "Nightly Reads",
    "subscription" to "Pro",
    "settings" to "Settings",
)

fun adRouteDisplayLabel(route: String): String {
    val clean = route.trim()
    if (clean.isBlank()) return ""
    if (clean.startsWith("https://") || clean.startsWith("http://")) return "Open Link"
    return AD_APP_ROUTES.firstOrNull { it.first.equals(clean, ignoreCase = true) }?.second
        ?.takeIf { it != "None" }
        ?.let { "Open $it" }
        ?: "Open Page"
}

private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

fun sanitizeAdColorHex(raw: String): String {
    val trimmed = raw.trim().let {
        if (it.startsWith("#")) it else "#$it"
    }.uppercase()
    return if (HEX_COLOR_REGEX.matches(trimmed)) trimmed else "#111111"
}

fun parseAdColor(hex: String, fallback: Color = Color(0xFF111111)): Color {
    val clean = sanitizeAdColorHex(hex)
    return runCatching {
        Color(android.graphics.Color.parseColor(clean))
    }.getOrDefault(fallback)
}

fun adContentColorFor(bg: Color): Color {
    return if (bg.luminance() > 0.56f) Color(0xFF0F0F12) else Color.White
}
