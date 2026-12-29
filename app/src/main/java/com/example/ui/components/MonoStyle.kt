package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SmileTheme

/**
 * Shared clean monochrome palette matching ExploreScreen's Audio Tracks aesthetic.
 */
data class MonoPalette(
    val isNight: Boolean,
    val bg: Color,
    val card: Color,
    val pill: Color,
    val ink: Color,
    val muted: Color,
    val divider: Color,
    val accentBg: Color,
    val accentFg: Color,
)

@Composable
fun rememberMonoPalette(): MonoPalette {
    val isNight = SmileTheme.colors.isNight
    return remember(isNight) {
        if (isNight) {
            MonoPalette(
                isNight = true,
                bg = Color(0xFF0B0B0D),
                card = Color(0xFF151518),
                pill = Color(0xFF222226),
                ink = Color(0xFFFFFFFF),
                muted = Color(0xFF9E9EA6),
                divider = Color(0xFF2A2A2F),
                accentBg = Color(0xFFFFFFFF),
                accentFg = Color(0xFF0B0B0D),
            )
        } else {
            MonoPalette(
                isNight = false,
                bg = Color(0xFFFFFFFF),
                card = Color(0xFFFFFFFF),
                pill = Color(0xFFF3F3F5),
                ink = Color(0xFF0F0F12),
                muted = Color(0xFF6B6B73),
                divider = Color(0xFFE6E6EA),
                accentBg = Color(0xFF0F0F12),
                accentFg = Color(0xFFFFFFFF),
            )
        }
    }
}
