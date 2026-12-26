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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ui.theme.SmileTheme
import com.example.util.CountryCatalog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val MEMBER_COUNT_ICON_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqonO7oXTDI9gpPCKZY2vnb3oVdhOiW7LmEeGQ"

fun serverCountryName(code: String?): String = CountryCatalog.nameForCode(code)

/**
 * Crisp country emblem loading high-res flag artwork from CountryCatalog with
 * custom Canvas artwork fallback when loading or offline.
 */
@Composable
fun CountryIllustrationBadge(
    countryCode: String,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        CountryCatalog.ensureLoaded(context)
    }
    val rawCc = countryCode.trim().uppercase()
    val cc = if (rawCc == "UK") "GB" else rawCc
    val imageUrl = remember(cc) { CountryCatalog.imageUrlFor(cc) }
    val imageRequest = remember(imageUrl, context) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(140)
            .build()
    }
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
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = "${serverCountryName(cc)} flag",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { CountryCanvasEmblem(cc = cc) },
                error = { CountryCanvasEmblem(cc = cc) },
            )
        }
    }
}

@Composable
private fun CountryCanvasEmblem(cc: String) {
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
                    "EG" -> {
                        drawRect(color = Color(0xFFCE1126), topLeft = Offset.Zero, size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFFFFFFF), topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
                        drawRect(color = Color(0xFF000000), topLeft = Offset(0f, h * 2f / 3f), size = Size(w, h / 3f))
                        drawCircle(color = Color(0xFFC09300), radius = w * 0.08f, center = Offset(cx, cy))
                    }
                    "DE" -> {
                        drawRect(color = Color(0xFF000000), topLeft = Offset.Zero, size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFDD0000), topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFFFCE00), topLeft = Offset(0f, h * 2f / 3f), size = Size(w, h / 3f))
                    }
                    "RU" -> {
                        drawRect(color = Color(0xFFFFFFFF), topLeft = Offset.Zero, size = Size(w, h / 3f))
                        drawRect(color = Color(0xFF0039A6), topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFD52B1E), topLeft = Offset(0f, h * 2f / 3f), size = Size(w, h / 3f))
                    }
                    "FR" -> {
                        drawRect(color = Color(0xFF0055A4), topLeft = Offset.Zero, size = Size(w / 3f, h))
                        drawRect(color = Color(0xFFFFFFFF), topLeft = Offset(w / 3f, 0f), size = Size(w / 3f, h))
                        drawRect(color = Color(0xFFEF4135), topLeft = Offset(w * 2f / 3f, 0f), size = Size(w / 3f, h))
                    }
                    "IT" -> {
                        drawRect(color = Color(0xFF009246), topLeft = Offset.Zero, size = Size(w / 3f, h))
                        drawRect(color = Color(0xFFFFFFFF), topLeft = Offset(w / 3f, 0f), size = Size(w / 3f, h))
                        drawRect(color = Color(0xFFCE2B37), topLeft = Offset(w * 2f / 3f, 0f), size = Size(w / 3f, h))
                    }
                    "TR" -> {
                        drawRect(color = Color(0xFFE30A17), size = this.size)
                        drawCircle(color = Color.White, radius = w * 0.24f, center = Offset(w * 0.43f, cy))
                        drawCircle(color = Color(0xFFE30A17), radius = w * 0.19f, center = Offset(w * 0.49f, cy))
                        drawStar(center = Offset(w * 0.68f, cy), outerR = w * 0.09f, color = Color.White)
                    }
                    "JP" -> {
                        drawRect(color = Color.White, size = this.size)
                        drawCircle(color = Color(0xFFBC002D), radius = w * 0.26f, center = Offset(cx, cy))
                    }
                    "QA" -> {
                        drawRect(color = Color(0xFF8A1538), size = this.size)
                        drawRect(color = Color.White, topLeft = Offset.Zero, size = Size(w * 0.34f, h))
                    }
                    "KW" -> {
                        drawRect(color = Color(0xFF007A3D), topLeft = Offset.Zero, size = Size(w, h / 3f))
                        drawRect(color = Color.White, topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFCE1126), topLeft = Offset(0f, h * 2f / 3f), size = Size(w, h / 3f))
                        val p = Path().apply {
                            moveTo(0f, 0f); lineTo(w * 0.30f, h / 3f); lineTo(w * 0.30f, h * 2f / 3f); lineTo(0f, h); close()
                        }
                        drawPath(p, color = Color.Black)
                    }
                    "CA" -> {
                        drawRect(color = Color(0xFFFF0000), topLeft = Offset.Zero, size = Size(w * 0.26f, h))
                        drawRect(color = Color.White, topLeft = Offset(w * 0.26f, 0f), size = Size(w * 0.48f, h))
                        drawRect(color = Color(0xFFFF0000), topLeft = Offset(w * 0.74f, 0f), size = Size(w * 0.26f, h))
                        drawStar(center = Offset(cx, cy), outerR = w * 0.14f, color = Color(0xFFFF0000))
                    }
                    "BR" -> {
                        drawRect(color = Color(0xFF009C3B), size = this.size)
                        val diamond = Path().apply {
                            moveTo(cx, h * 0.18f); lineTo(w * 0.84f, cy); lineTo(cx, h * 0.82f); lineTo(w * 0.16f, cy); close()
                        }
                        drawPath(diamond, color = Color(0xFFFFDF00))
                        drawCircle(color = Color(0xFF002776), radius = w * 0.19f, center = Offset(cx, cy))
                    }
                    "SG" -> {
                        drawRect(color = Color(0xFFEF3340), topLeft = Offset.Zero, size = Size(w, h / 2f))
                        drawRect(color = Color.White, topLeft = Offset(0f, h / 2f), size = Size(w, h / 2f))
                        drawCircle(color = Color.White, radius = w * 0.15f, center = Offset(w * 0.30f, h * 0.27f))
                        drawCircle(color = Color(0xFFEF3340), radius = w * 0.12f, center = Offset(w * 0.35f, h * 0.27f))
                    }
                    "MA" -> {
                        drawRect(color = Color(0xFFC1272D), size = this.size)
                        drawStar(center = Offset(cx, cy), outerR = w * 0.20f, color = Color(0xFF006233))
                    }
                    "NG" -> {
                        drawRect(color = Color(0xFF008751), topLeft = Offset.Zero, size = Size(w / 3f, h))
                        drawRect(color = Color.White, topLeft = Offset(w / 3f, 0f), size = Size(w / 3f, h))
                        drawRect(color = Color(0xFF008751), topLeft = Offset(w * 2f / 3f, 0f), size = Size(w / 3f, h))
                    }
                    "ZA" -> {
                        drawRect(color = Color(0xFFE03C31), topLeft = Offset.Zero, size = Size(w, h * 0.4f))
                        drawRect(color = Color(0xFF001489), topLeft = Offset(0f, h * 0.6f), size = Size(w, h * 0.4f))
                        drawRect(color = Color.White, topLeft = Offset(0f, h * 0.4f), size = Size(w, h * 0.2f))
                        drawRect(color = Color(0xFF007749), topLeft = Offset(0f, h * 0.43f), size = Size(w, h * 0.14f))
                        val tri = Path().apply { moveTo(0f, 0f); lineTo(w * 0.42f, cy); lineTo(0f, h); close() }
                        drawPath(tri, color = Color(0xFF007749))
                        val blk = Path().apply { moveTo(0f, h * 0.22f); lineTo(w * 0.25f, cy); lineTo(0f, h * 0.78f); close() }
                        drawPath(blk, color = Color.Black)
                    }
                    "KR" -> {
                        drawRect(color = Color.White, size = this.size)
                        drawArc(color = Color(0xFFCD2E3A), startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - w * 0.21f, cy - w * 0.21f), size = Size(w * 0.42f, w * 0.42f))
                        drawArc(color = Color(0xFF0047A0), startAngle = 0f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - w * 0.21f, cy - w * 0.21f), size = Size(w * 0.42f, w * 0.42f))
                    }
                    "OM" -> {
                        drawRect(color = Color.White, topLeft = Offset.Zero, size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFDB161B), topLeft = Offset(0f, h / 3f), size = Size(w, h / 3f))
                        drawRect(color = Color(0xFF008000), topLeft = Offset(0f, h * 2f / 3f), size = Size(w, h / 3f))
                        drawRect(color = Color(0xFFDB161B), topLeft = Offset.Zero, size = Size(w * 0.30f, h))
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
