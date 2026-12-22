package com.example.ui.screens.dreamguard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class PuzzleTileTheme(
    val shapeId: Int,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val surface: Color,
)

val PUZZLE_TILE_THEMES = listOf(
    PuzzleTileTheme(0, "Solar Star", Color(0xFFF59E0B), Color(0xFFFEF08A), Color(0xFF2B1F0A)),
    PuzzleTileTheme(1, "Moon Crest", Color(0xFF818CF8), Color(0xFFE0E7FF), Color(0xFF171A3D)),
    PuzzleTileTheme(2, "Storm Bolt", Color(0xFF06B6D4), Color(0xFFCFFAFE), Color(0xFF082633)),
    PuzzleTileTheme(3, "Aegis Shield", Color(0xFF10B981), Color(0xFFA7F3D0), Color(0xFF08291F)),
    PuzzleTileTheme(4, "Rose Prism", Color(0xFFEC4899), Color(0xFFFCE7F3), Color(0xFF311024)),
    PuzzleTileTheme(5, "Rune Hex", Color(0xFF8B5CF6), Color(0xFFDDD6FE), Color(0xFF21123D)),
    PuzzleTileTheme(6, "Frost Lotus", Color(0xFF38BDF8), Color(0xFFE0F2FE), Color(0xFF0B2336)),
    PuzzleTileTheme(7, "Tide Pearl", Color(0xFF3B82F6), Color(0xFFDBEAFE), Color(0xFF0E1F3D)),
)

@Composable
fun FlipMatchTile(
    shapeId: Int,
    isFlipped: Boolean,
    isMatched: Boolean,
    matchedByMe: Boolean?,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val showFront = isFlipped || isMatched
    val theme = PUZZLE_TILE_THEMES[shapeId.coerceIn(0, PUZZLE_TILE_THEMES.lastIndex)]
    val rotation by animateFloatAsState(
        targetValue = if (showFront) 180f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "flip_$testTag",
    )
    val scale by animateFloatAsState(
        targetValue = if (isMatched) 0.94f else 1f,
        animationSpec = tween(durationMillis = 240),
        label = "scale_$testTag",
    )
    val borderColor = when {
        isMatched && matchedByMe == true -> Color(0xFF22C55E)
        isMatched && matchedByMe == false -> Color(0xFFEF4444)
        isMatched -> theme.primary
        showFront -> theme.primary
        else -> Color(0xFF334155)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                rotationY = rotation
                scaleX = scale
                scaleY = scale
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled && !showFront, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        if (rotation >= 90f) {
            // Front Face (illustrated emblem)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = theme.surface,
                border = BorderStroke(2.dp, borderColor),
                shadowElevation = if (isMatched) 0.dp else 4.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    theme.primary.copy(alpha = if (isMatched) 0.22f else 0.34f),
                                    theme.surface,
                                ),
                            ),
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPuzzleEmblem(shapeId, theme.primary, theme.secondary)
                    }
                }
            }
        } else {
            // Back Face (sleek carved game card)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF141C33),
                border = BorderStroke(1.5.dp, Color(0xFF3B4D7A)),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF1B2542), Color(0xFF0F172A)),
                        ),
                    )
                    val inset = size.minDimension * 0.14f
                    drawRoundRect(
                        color = Color(0xFF4F67A3).copy(alpha = 0.45f),
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2, size.height - inset * 2),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = 2.5f),
                    )
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.17f
                    val diamond = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r * 0.85f, cy)
                        lineTo(cx, cy + r)
                        lineTo(cx - r * 0.85f, cy)
                        close()
                    }
                    drawPath(
                        path = diamond,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF60A5FA).copy(alpha = 0.65f), Color(0xFF818CF8).copy(alpha = 0.45f)),
                        ),
                    )
                    drawCircle(color = Color(0xFFE0E7FF).copy(alpha = 0.7f), radius = r * 0.24f, center = Offset(cx, cy))
                }
            }
        }
    }
}

private fun DrawScope.drawPuzzleEmblem(shapeId: Int, primary: Color, secondary: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.44f

    // Soft glowing backdrop halo
    drawCircle(
        brush = Brush.radialGradient(
            listOf(primary.copy(alpha = 0.36f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.15f,
        ),
        radius = r * 1.15f,
        center = Offset(cx, cy),
    )

    when (shapeId % 8) {
        0 -> {
            // 8-point Solar Starburst
            val path = Path()
            for (i in 0 until 16) {
                val angle = (i * 22.5 - 90.0) * PI / 180.0
                val dist = if (i % 2 == 0) r else r * 0.46f
                val px = cx + (cos(angle) * dist).toFloat()
                val py = cy + (sin(angle) * dist).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, Brush.linearGradient(listOf(secondary, primary)))
            drawCircle(Color.White.copy(alpha = 0.85f), r * 0.2f, Offset(cx, cy))
        }

        1 -> {
            // Crescent Moon + Twin Sparkles
            val moon = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - r * 0.85f, cy - r * 0.85f, cx + r * 0.85f, cy + r * 0.85f))
            }
            val cutout = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(cx - r * 0.35f, cy - r * 0.95f, cx + r * 1.15f, cy + r * 0.55f))
            }
            val crescent = Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, moon, cutout)
            drawPath(crescent, Brush.linearGradient(listOf(secondary, primary)))
            drawCircle(secondary, r * 0.14f, Offset(cx + r * 0.38f, cy - r * 0.35f))
            drawCircle(Color.White, r * 0.08f, Offset(cx + r * 0.55f, cy - r * 0.05f))
        }

        2 -> {
            // Storm Crystal Bolt
            val bolt = Path().apply {
                moveTo(cx + r * 0.14f, cy - r)
                lineTo(cx - r * 0.52f, cy + r * 0.06f)
                lineTo(cx - r * 0.02f, cy + r * 0.06f)
                lineTo(cx - r * 0.22f, cy + r)
                lineTo(cx + r * 0.55f, cy - r * 0.12f)
                lineTo(cx + r * 0.05f, cy - r * 0.12f)
                close()
            }
            drawPath(bolt, Brush.verticalGradient(listOf(secondary, primary)))
            drawPath(bolt, Color.White.copy(alpha = 0.65f), style = Stroke(width = 2.5f))
        }

        3 -> {
            // Aegis Knight Shield
            val shield = Path().apply {
                moveTo(cx, cy - r * 0.92f)
                lineTo(cx + r * 0.78f, cy - r * 0.56f)
                lineTo(cx + r * 0.62f, cy + r * 0.28f)
                lineTo(cx, cy + r * 0.96f)
                lineTo(cx - r * 0.62f, cy + r * 0.28f)
                lineTo(cx - r * 0.78f, cy - r * 0.56f)
                close()
            }
            drawPath(shield, Brush.verticalGradient(listOf(secondary, primary)))
            drawLine(Color.White.copy(alpha = 0.8f), Offset(cx, cy - r * 0.52f), Offset(cx, cy + r * 0.54f), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.8f), Offset(cx - r * 0.36f, cy - r * 0.12f), Offset(cx + r * 0.36f, cy - r * 0.12f), strokeWidth = 4f, cap = StrokeCap.Round)
        }

        4 -> {
            // Faceted Rose Prism Diamond
            val gem = Path().apply {
                moveTo(cx, cy - r * 0.92f)
                lineTo(cx + r * 0.8f, cy - r * 0.22f)
                lineTo(cx, cy + r * 0.95f)
                lineTo(cx - r * 0.8f, cy - r * 0.22f)
                close()
            }
            drawPath(gem, Brush.verticalGradient(listOf(secondary, primary)))
            val facet = Path().apply {
                moveTo(cx - r * 0.35f, cy - r * 0.22f)
                lineTo(cx, cy - r * 0.92f)
                lineTo(cx + r * 0.35f, cy - r * 0.22f)
                lineTo(cx, cy + r * 0.45f)
                close()
            }
            drawPath(facet, Color.White.copy(alpha = 0.38f))
            drawPath(gem, Color.White.copy(alpha = 0.7f), style = Stroke(width = 2.2f))
        }

        5 -> {
            // Double-Beveled Rune Hexagon
            val outer = Path()
            val inner = Path()
            for (i in 0 until 6) {
                val angle = (i * 60.0 - 30.0) * PI / 180.0
                val ox = cx + (cos(angle) * r * 0.92f).toFloat()
                val oy = cy + (sin(angle) * r * 0.92f).toFloat()
                val ix = cx + (cos(angle) * r * 0.48f).toFloat()
                val iy = cy + (sin(angle) * r * 0.48f).toFloat()
                if (i == 0) {
                    outer.moveTo(ox, oy)
                    inner.moveTo(ix, iy)
                } else {
                    outer.lineTo(ox, oy)
                    inner.lineTo(ix, iy)
                }
            }
            outer.close()
            inner.close()
            drawPath(outer, Brush.linearGradient(listOf(secondary, primary)))
            drawPath(inner, Color(0xFF21123D).copy(alpha = 0.55f))
            drawCircle(secondary, r * 0.22f, Offset(cx, cy))
        }

        6 -> {
            // Frost Lotus Snowflake Mandala
            for (i in 0 until 6) {
                val angle = (i * 60.0) * PI / 180.0
                val endX = cx + (cos(angle) * r * 0.92f).toFloat()
                val endY = cy + (sin(angle) * r * 0.92f).toFloat()
                drawLine(secondary, Offset(cx, cy), Offset(endX, endY), strokeWidth = 4.5f, cap = StrokeCap.Round)
                val branchBaseX = cx + (cos(angle) * r * 0.56f).toFloat()
                val branchBaseY = cy + (sin(angle) * r * 0.56f).toFloat()
                listOf(-32.0, 32.0).forEach { off ->
                    val bAng = (i * 60.0 + off) * PI / 180.0
                    drawLine(
                        primary,
                        Offset(branchBaseX, branchBaseY),
                        Offset(branchBaseX + (cos(bAng) * r * 0.3f).toFloat(), branchBaseY + (sin(bAng) * r * 0.3f).toFloat()),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            drawCircle(Color.White, r * 0.18f, Offset(cx, cy))
        }

        else -> {
            // Tide Pearl Droplet
            val drop = Path().apply {
                moveTo(cx, cy - r * 0.96f)
                cubicTo(cx + r * 0.92f, cy - r * 0.05f, cx + r * 0.88f, cy + r * 0.88f, cx, cy + r * 0.94f)
                cubicTo(cx - r * 0.88f, cy + r * 0.88f, cx - r * 0.92f, cy - r * 0.05f, cx, cy - r * 0.96f)
                close()
            }
            drawPath(drop, Brush.verticalGradient(listOf(secondary, primary)))
            drawCircle(Color.White.copy(alpha = 0.6f), r * 0.2f, Offset(cx - r * 0.2f, cy + r * 0.14f))
        }
    }
}
