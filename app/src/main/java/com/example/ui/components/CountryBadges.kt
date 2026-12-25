package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.SmileTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val MEMBER_COUNT_ICON_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqonO7oXTDI9gpPCKZY2vnb3oVdhOiW7LmEeGQ"

/**
 * Crisp custom-drawn illustrated country emblem (replaces inconsistent Unicode flag emojis).
 */
@Composable
fun CountryIllustrationBadge(
    countryCode: String,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    val cc = countryCode.trim().uppercase()
    val borderColor = if (SmileTheme.colors.isNight) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color(0xFFCBD5E1)
    }

    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke((if (size >= 36.dp) 1.5.dp else 1.dp), borderColor),
        shadowElevation = if (size >= 36.dp) 2.dp else 0.dp,
        modifier = modifier.size(size),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f

                when (cc) {
                    "BD" -> {
                        drawRect(color = Color(0xFF006A4E), size = this.size)
                        drawCircle(
                            color = Color(0xFFF42A41),
                            radius = w * 0.27f,
                            center = Offset(w * 0.46f, cy),
                        )
                    }
                    "IN" -> {
                        drawRect(color = Color(0xFFFF9933), topLeft = Offset.Zero, size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFFFFFFF), topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
                        drawRect(color = Color(0xFF138808), topLeft = Offset(0f, h * 2f / 3f), size = Size(w, h / 3f))
                        drawCircle(
                            color = Color(0xFF000080),
                            radius = w * 0.12f,
                            center = Offset(cx, cy),
                            style = Stroke(width = w * 0.03f),
                        )
                        drawCircle(
                            color = Color(0xFF000080),
                            radius = w * 0.035f,
                            center = Offset(cx, cy),
                        )
                    }
                    "PK" -> {
                        drawRect(color = Color(0xFFFFFFFF), size = Size(w * 0.28f, h))
                        drawRect(color = Color(0xFF01411C), topLeft = Offset(w * 0.28f, 0f), size = Size(w * 0.72f, h))
                        val moonCenter = Offset(w * 0.62f, cy)
                        drawCircle(color = Color.White, radius = w * 0.22f, center = moonCenter)
                        drawCircle(
                            color = Color(0xFF01411C),
                            radius = w * 0.18f,
                            center = Offset(w * 0.68f, cy - w * 0.05f),
                        )
                        drawStar(center = Offset(w * 0.73f, cy - w * 0.1f), outerR = w * 0.07f, color = Color.White)
                    }
                    "SA" -> {
                        drawRect(color = Color(0xFF006C35), size = this.size)
                        drawLine(
                            color = Color.White,
                            start = Offset(w * 0.24f, h * 0.68f),
                            end = Offset(w * 0.76f, h * 0.68f),
                            strokeWidth = h * 0.06f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(w * 0.28f, h * 0.42f),
                            end = Offset(w * 0.72f, h * 0.42f),
                            strokeWidth = h * 0.075f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.85f),
                            start = Offset(w * 0.34f, h * 0.54f),
                            end = Offset(w * 0.66f, h * 0.54f),
                            strokeWidth = h * 0.05f,
                            cap = StrokeCap.Round,
                        )
                    }
                    "AE" -> {
                        drawRect(color = Color(0xFF00732F), topLeft = Offset(w * 0.28f, 0f), size = Size(w * 0.72f, h / 3f))
                        drawRect(color = Color(0xFFFFFFFF), topLeft = Offset(w * 0.28f, h / 3f), size = Size(w * 0.72f, h / 3f))
                        drawRect(color = Color(0xFF000000), topLeft = Offset(w * 0.28f, h * 2f / 3f), size = Size(w * 0.72f, h / 3f))
                        drawRect(color = Color(0xFFFF0000), topLeft = Offset.Zero, size = Size(w * 0.28f, h))
                    }
                    "ID" -> {
                        drawRect(color = Color(0xFFCE1126), topLeft = Offset.Zero, size = Size(w, h / 2f))
                        drawRect(color = Color(0xFFFFFFFF), topLeft = Offset(0f, h / 2f), size = Size(w, h / 2f))
                    }
                    "MY" -> {
                        val stripeH = h / 14f
                        for (i in 0 until 14) {
                            drawRect(
                                color = if (i % 2 == 0) Color(0xFFCC0001) else Color.White,
                                topLeft = Offset(0f, i * stripeH),
                                size = Size(w, stripeH + 0.5f),
                            )
                        }
                        drawRect(color = Color(0xFF010066), topLeft = Offset.Zero, size = Size(w * 0.54f, h * 0.56f))
                        drawCircle(color = Color(0xFFFFCC00), radius = w * 0.14f, center = Offset(w * 0.26f, h * 0.3f))
                        drawCircle(color = Color(0xFF010066), radius = w * 0.115f, center = Offset(w * 0.3f, h * 0.3f))
                        drawStar(center = Offset(w * 0.38f, h * 0.28f), outerR = w * 0.065f, color = Color(0xFFFFCC00))
                    }
                    "GB", "UK" -> {
                        drawRect(color = Color(0xFF012169), size = this.size)
                        drawLine(Color.White, Offset(0f, 0f), Offset(w, h), strokeWidth = w * 0.18f)
                        drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = w * 0.18f)
                        drawLine(Color(0xFFC8102E), Offset(0f, 0f), Offset(w, h), strokeWidth = w * 0.08f)
                        drawLine(Color(0xFFC8102E), Offset(w, 0f), Offset(0f, h), strokeWidth = w * 0.08f)
                        drawRect(Color.White, Offset(w * 0.38f, 0f), Size(w * 0.24f, h))
                        drawRect(Color.White, Offset(0f, h * 0.38f), Size(w, h * 0.24f))
                        drawRect(Color(0xFFC8102E), Offset(w * 0.43f, 0f), Size(w * 0.14f, h))
                        drawRect(Color(0xFFC8102E), Offset(0f, h * 0.43f), Size(w, h * 0.14f))
                    }
                    "EU" -> {
                        drawRect(color = Color(0xFF003399), size = this.size)
                        val r = w * 0.31f
                        for (i in 0 until 12) {
                            val angle = Math.toRadians((i * 30).toDouble())
                            drawCircle(
                                color = Color(0xFFFFCC00),
                                radius = w * 0.042f,
                                center = Offset(cx + (r * cos(angle)).toFloat(), cy + (r * sin(angle)).toFloat()),
                            )
                        }
                    }
                    "US" -> {
                        val stripeH = h / 13f
                        for (i in 0 until 13) {
                            drawRect(
                                color = if (i % 2 == 0) Color(0xFFB22234) else Color.White,
                                topLeft = Offset(0f, i * stripeH),
                                size = Size(w, stripeH + 0.5f),
                            )
                        }
                        drawRect(color = Color(0xFF3C3B6E), topLeft = Offset.Zero, size = Size(w * 0.52f, h * 0.54f))
                        for (r in 0..2) {
                            for (c in 0..2) {
                                drawCircle(
                                    color = Color.White,
                                    radius = w * 0.032f,
                                    center = Offset(w * (0.14f + c * 0.13f), h * (0.15f + r * 0.13f)),
                                )
                            }
                        }
                    }
                    else -> {
                        // Crisp illustrated Global Sleep Emblem
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF1D4ED8), Color(0xFF0EA5E9)),
                            ),
                            size = this.size,
                        )
                        val s = Stroke(width = w * 0.055f)
                        drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.32f, center = Offset(cx, cy), style = s)
                        drawOval(
                            Color.White.copy(alpha = 0.8f),
                            topLeft = Offset(w * 0.34f, h * 0.18f),
                            size = Size(w * 0.32f, h * 0.64f),
                            style = s,
                        )
                        drawLine(
                            Color.White.copy(alpha = 0.8f),
                            Offset(w * 0.18f, cy),
                            Offset(w * 0.82f, cy),
                            strokeWidth = w * 0.05f,
                        )
                    }
                }

                // Subtle top-left glass sheen so emblems look crafted & illustrated
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.45f,
                    ),
                    topLeft = Offset(w * 0.12f, h * 0.04f),
                    size = Size(w * 0.76f, h * 0.38f),
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStar(
    center: Offset,
    outerR: Float,
    color: Color,
) {
    val innerR = outerR * 0.42f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (-PI / 2.0) + (i * PI / 5.0)
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Replaces the Unicode 👥 emoji with the user-requested custom illustrated members icon.
 */
@Composable
fun MemberCountBadge(
    count: Int,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Dp = 15.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            maxLines = 1,
            softWrap = false,
        )
        AsyncImage(
            model = MEMBER_COUNT_ICON_URL,
            contentDescription = "$count members",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(iconSize)
                .clip(CircleShape),
        )
    }
}
