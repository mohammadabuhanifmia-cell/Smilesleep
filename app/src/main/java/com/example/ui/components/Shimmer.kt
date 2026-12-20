package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SmileTheme

/**
 * Smooth animated shimmer skeleton brush adapted to Day Light and Dim Night modes.
 */
fun Modifier.shimmerEffect(): Modifier = composed {
    val isNight = SmileTheme.colors.isNight
    val base = if (isNight) Color(0xFF1F2A3A) else Color(0xFFE7EDF5)
    val highlight = if (isNight) Color(0xFF2D3C52) else Color(0xFFF6F9FC)

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_offset",
    )

    background(
        brush = Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(translate, 0f),
            end = Offset(translate + 450f, 180f),
        ),
    )
}
