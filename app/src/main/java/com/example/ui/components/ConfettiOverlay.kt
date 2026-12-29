package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val driftAmp: Float,
    val driftPhase: Float,
    val widthDp: Float,
    val heightDp: Float,
    val rotSpeed: Float,
    val color: Color,
    val isCircle: Boolean,
)

@Composable
fun ConfettiOverlay(
    modifier: Modifier = Modifier,
    pieceCount: Int = 64,
    active: Boolean = true,
) {
    if (!active) return
    val pieces = remember(pieceCount) {
        val rng = Random(2026)
        val colors = listOf(
            Color(0xFFF7DC91),
            Color(0xFFD9AC52),
            Color(0xFF0B47B5),
            Color(0xFF22C55E),
            Color(0xFFEF4444),
            Color(0xFFFFFFFF),
            Color(0xFF3B82F6),
            Color(0xFFF59E0B),
        )
        List(pieceCount) {
            ConfettiPiece(
                xFraction = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.22f + rng.nextFloat() * 0.42f,
                driftAmp = 14f + rng.nextFloat() * 34f,
                driftPhase = rng.nextFloat() * 6.283f,
                widthDp = 5f + rng.nextFloat() * 7f,
                heightDp = 3f + rng.nextFloat() * 6f,
                rotSpeed = (if (rng.nextBoolean()) 1f else -1f) * (120f + rng.nextFloat() * 260f),
                color = colors[rng.nextInt(colors.size)],
                isCircle = rng.nextFloat() < 0.28f,
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti_fall")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confetti_progress",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val density = this.density
        pieces.forEach { p ->
            val yFrac = (p.yOffset + progress * p.speed * 2.8f) % 1.18f - 0.12f
            val x = p.xFraction * w + sin(progress * 6.283f * 2f + p.driftPhase) * p.driftAmp * density
            val y = yFrac * h
            val pw = p.widthDp * density
            val ph = p.heightDp * density
            val angle = progress * p.rotSpeed
            val alpha = when {
                yFrac < 0.0f -> 0f
                yFrac > 0.90f -> ((1.06f - yFrac) / 0.16f).coerceIn(0f, 1f)
                else -> 0.92f
            }
            if (alpha <= 0.02f) return@forEach
            val color = p.color.copy(alpha = alpha)
            if (p.isCircle) {
                drawCircle(
                    color = color,
                    radius = pw * 0.45f,
                    center = Offset(x, y),
                )
            } else {
                rotate(degrees = angle + cos(p.driftPhase) * 20f, pivot = Offset(x, y)) {
                    drawRect(
                        color = color,
                        topLeft = Offset(x - pw / 2f, y - ph / 2f),
                        size = Size(pw, ph),
                    )
                }
            }
        }
    }
}
