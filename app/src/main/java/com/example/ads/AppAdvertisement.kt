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
    val colorHex: String = "#1D4ED8",
    val active: Boolean = true,
    val createdBy: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

data class AdColorPreset(
    val name: String,
    val hex: String,
)

val AD_COLOR_PRESETS: List<AdColorPreset> = listOf(
    AdColorPreset("Deep Blue", "#1D4ED8"),
    AdColorPreset("Midnight", "#0F172A"),
    AdColorPreset("Emerald", "#047857"),
    AdColorPreset("Crimson", "#BE123C"),
    AdColorPreset("Amber", "#B45309"),
    AdColorPreset("Violet", "#6D28D9"),
    AdColorPreset("Teal", "#0F766E"),
    AdColorPreset("Rose", "#E11D48"),
    AdColorPreset("Soft Sky", "#DBEAFE"),
    AdColorPreset("Clean White", "#FFFFFF"),
)

private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

fun sanitizeAdColorHex(raw: String): String {
    val trimmed = raw.trim().let {
        if (it.startsWith("#")) it else "#$it"
    }.uppercase()
    return if (HEX_COLOR_REGEX.matches(trimmed)) trimmed else "#1D4ED8"
}

fun parseAdColor(hex: String, fallback: Color = Color(0xFF1D4ED8)): Color {
    val clean = sanitizeAdColorHex(hex)
    return runCatching {
        Color(android.graphics.Color.parseColor(clean))
    }.getOrDefault(fallback)
}

fun adContentColorFor(bg: Color): Color {
    return if (bg.luminance() > 0.56f) Color(0xFF0F172A) else Color.White
}
