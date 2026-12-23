package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SmileTheme
import com.example.util.LocalWeatherHelper
import com.example.util.LocalWeatherSnapshot
import com.example.util.WeatherMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticle(
    val xFraction: Float,
    val phaseOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val swayAmplitude: Float,
    val isGlyph: Boolean,
)

/**
 * Illustrated live local weather card shown directly under Appearance in the right drawer.
 */
@Composable
fun DrawerWeatherCard(
    weather: LocalWeatherSnapshot?,
    isLoading: Boolean,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val mood = weather?.mood ?: WeatherMood.CLEAR_SUN
    val isDarkCard = smile.isNight || mood == WeatherMood.CLEAR_NIGHT || mood == WeatherMood.STORM

    val gradientColors = when (mood) {
        WeatherMood.SNOW_WINTER -> if (smile.isNight) {
            listOf(Color(0xFF17253D), Color(0xFF223656))
        } else {
            listOf(Color(0xFFEAF4FF), Color(0xFFF3F8FF))
        }
        WeatherMood.HOT_SUN -> if (smile.isNight) {
            listOf(Color(0xFF362115), Color(0xFF472A18))
        } else {
            listOf(Color(0xFFFFF3E0), Color(0xFFFFE6CC))
        }
        WeatherMood.RAIN -> if (smile.isNight) {
            listOf(Color(0xFF142436), Color(0xFF1D354F))
        } else {
            listOf(Color(0xFFE6F0FA), Color(0xFFDCE8F6))
        }
        WeatherMood.STORM -> listOf(Color(0xFF1A1F36), Color(0xFF2A254D))
        WeatherMood.FOG_MIST -> if (smile.isNight) {
            listOf(Color(0xFF1F2733), Color(0xFF2B3544))
        } else {
            listOf(Color(0xFFEDF1F5), Color(0xFFE3E9F0))
        }
        WeatherMood.CLEAR_NIGHT -> listOf(Color(0xFF111C38), Color(0xFF1F2D54))
        WeatherMood.CLOUDY -> if (smile.isNight) {
            listOf(Color(0xFF1B2438), Color(0xFF24304A))
        } else {
            listOf(Color(0xFFEDF3FC), Color(0xFFF2F5FA))
        }
        WeatherMood.CLEAR_SUN -> if (smile.isNight) {
            listOf(Color(0xFF192440), Color(0xFF253257))
        } else {
            listOf(Color(0xFFEAF5FF), Color(0xFFFFF7E6))
        }
    }

    val textPrimary = if (isDarkCard) Color.White else Color(0xFF142033)
    val textSecondary = if (isDarkCard) Color.White.copy(alpha = 0.74f) else Color(0xFF4A5B73)
    val accent = when (mood) {
        WeatherMood.HOT_SUN -> Color(0xFFEA580C)
        WeatherMood.SNOW_WINTER -> if (isDarkCard) Color(0xFF93C5FD) else Color(0xFF2563EB)
        WeatherMood.RAIN -> if (isDarkCard) Color(0xFF7DD3FC) else Color(0xFF0284C7)
        WeatherMood.STORM -> Color(0xFFFACC15)
        WeatherMood.CLEAR_NIGHT -> Color(0xFFFDE68A)
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (isDarkCard) Color.White.copy(alpha = 0.14f) else accent.copy(alpha = 0.18f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("drawer_weather_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors)),
        ) {
            // Illustrated Canvas backdrop for the weather mood
            Canvas(modifier = Modifier.matchParentSize()) {
                drawWeatherMiniArt(mood = mood, accent = accent, isDark = isDarkCard)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = weather?.cityName ?: "Local Weather",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (!hasLocationPermission) onRequestLocationPermission() else onRefresh()
                        },
                        modifier = Modifier.size(36.dp).testTag("drawer_weather_refresh_btn"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = accent,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh local weather",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (weather != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = LocalWeatherHelper.formatTempC(weather.temperatureC),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 32.sp,
                                ),
                                color = textPrimary,
                            )
                            Text(
                                text = weather.conditionLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = accent,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Feels ${LocalWeatherHelper.formatTempC(weather.feelsLikeC)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = textSecondary, modifier = Modifier.size(12.dp))
                                    Text("${weather.humidityPercent}%", style = MaterialTheme.typography.labelSmall, color = textSecondary)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(Icons.Rounded.Air, contentDescription = null, tint = textSecondary, modifier = Modifier.size(12.dp))
                                    Text("${weather.windKmh.toInt()} km/h", style = MaterialTheme.typography.labelSmall, color = textSecondary)
                                }
                            }
                        }
                    }
                    if (!hasLocationPermission) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onRequestLocationPermission),
                        ) {
                            Text(
                                text = "Allow GPS for exact area",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (hasLocationPermission) {
                                "Fetching your local sky…"
                            } else {
                                "Enable location for live weather & sky effects on Home."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary,
                        )
                        if (!hasLocationPermission) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onRequestLocationPermission)
                                    .testTag("drawer_weather_allow_location_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Enable Weather",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawWeatherMiniArt(mood: WeatherMood, accent: Color, isDark: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w * 0.80f
    val cy = h * 0.34f

    when (mood) {
        WeatherMood.HOT_SUN, WeatherMood.CLEAR_SUN -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFBBF24).copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = h * 0.65f,
                ),
                radius = h * 0.65f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = if (mood == WeatherMood.HOT_SUN) Color(0xFFF97316).copy(alpha = 0.32f) else Color(0xFFFBBF24).copy(alpha = 0.42f),
                radius = h * 0.19f,
                center = Offset(cx, cy),
            )
        }
        WeatherMood.SNOW_WINTER -> {
            drawCircle(color = accent.copy(alpha = 0.18f), radius = h * 0.24f, center = Offset(cx, cy))
            listOf(
                Offset(w * 0.64f, h * 0.20f) to 3.5f,
                Offset(w * 0.90f, h * 0.18f) to 2.5f,
                Offset(w * 0.72f, h * 0.54f) to 3.0f,
                Offset(w * 0.88f, h * 0.48f) to 4.0f,
            ).forEach { (pt, r) ->
                drawCircle(color = if (isDark) Color.White.copy(alpha = 0.45f) else accent.copy(alpha = 0.35f), radius = r, center = pt)
            }
        }
        WeatherMood.RAIN, WeatherMood.STORM -> {
            val cloud = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF64748B).copy(alpha = 0.18f)
            drawCircle(color = cloud, radius = h * 0.17f, center = Offset(cx - 16f, cy))
            drawCircle(color = cloud, radius = h * 0.22f, center = Offset(cx + 6f, cy - 4f))
            drawCircle(color = cloud, radius = h * 0.14f, center = Offset(cx + 26f, cy + 4f))
            for (i in 0..3) {
                val rx = cx - 22f + i * 16f
                drawLine(
                    color = accent.copy(alpha = 0.35f),
                    start = Offset(rx, cy + 20f),
                    end = Offset(rx - 6f, cy + 36f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
        }
        WeatherMood.CLEAR_NIGHT -> {
            drawCircle(color = Color(0xFFFDE68A).copy(alpha = 0.34f), radius = h * 0.19f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF1A2648), radius = h * 0.15f, center = Offset(cx + h * 0.08f, cy - h * 0.05f))
            listOf(Offset(w * 0.60f, h * 0.22f), Offset(w * 0.92f, h * 0.25f), Offset(w * 0.68f, h * 0.56f)).forEach {
                drawCircle(color = Color(0xFFFDE68A).copy(alpha = 0.45f), radius = 2.6f, center = it)
            }
        }
        WeatherMood.FOG_MIST, WeatherMood.CLOUDY -> {
            val c = if (isDark) Color.White.copy(alpha = 0.12f) else accent.copy(alpha = 0.14f)
            drawCircle(color = c, radius = h * 0.20f, center = Offset(cx - 14f, cy + 2f))
            drawCircle(color = c, radius = h * 0.24f, center = Offset(cx + 12f, cy - 4f))
            drawLine(
                color = c,
                start = Offset(w * 0.56f, h * 0.58f),
                end = Offset(w * 0.94f, h * 0.58f),
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Subtle, non-blocking ambient weather atmosphere overlay for HomeScreen.
 * Gently falls sparse snowflakes in winter/cold weather, shows soft shimmering heat vapour
 * when hot (>= 30C), delicate rain streaks when raining, or calm mist wisps when foggy.
 * Never blocks touch input or obscures text readability.
 */
@Composable
fun WeatherAtmosphereOverlay(
    weather: LocalWeatherSnapshot?,
    modifier: Modifier = Modifier,
) {
    if (weather == null) return
    val mood = weather.mood
    val smile = SmileTheme.colors

    val particles = remember(mood) {
        when (mood) {
            WeatherMood.SNOW_WINTER -> listOf(
                AmbientParticle(0.08f, 0.05f, 1.0f, 13f, 18f, true),
                AmbientParticle(0.22f, 0.42f, 0.85f, 10f, 14f, true),
                AmbientParticle(0.39f, 0.18f, 0.72f, 6f, 12f, false),
                AmbientParticle(0.55f, 0.67f, 1.05f, 12f, 16f, true),
                AmbientParticle(0.71f, 0.31f, 0.78f, 5f, 14f, false),
                AmbientParticle(0.84f, 0.82f, 0.92f, 11f, 20f, true),
                AmbientParticle(0.93f, 0.14f, 0.80f, 6f, 12f, false),
                AmbientParticle(0.15f, 0.74f, 0.90f, 5f, 16f, false),
                AmbientParticle(0.63f, 0.90f, 0.88f, 9f, 15f, true),
                AmbientParticle(0.47f, 0.50f, 0.75f, 4.5f, 11f, false),
            )
            WeatherMood.RAIN, WeatherMood.STORM -> List(14) { i ->
                AmbientParticle(
                    xFraction = (i * 0.073f + 0.03f) % 0.96f,
                    phaseOffset = (i * 0.19f) % 1f,
                    speed = 1.6f + (i % 3) * 0.25f,
                    sizeDp = 18f + (i % 4) * 5f,
                    swayAmplitude = 0f,
                    isGlyph = false,
                )
            }
            WeatherMood.HOT_SUN -> List(6) { i ->
                AmbientParticle(
                    xFraction = 0.12f + i * 0.15f,
                    phaseOffset = (i * 0.23f) % 1f,
                    speed = 0.65f + (i % 2) * 0.15f,
                    sizeDp = 50f + (i % 3) * 14f,
                    swayAmplitude = 18f,
                    isGlyph = false,
                )
            }
            WeatherMood.FOG_MIST -> List(3) { i ->
                AmbientParticle(
                    xFraction = 0.1f + i * 0.35f,
                    phaseOffset = i * 0.33f,
                    speed = 0.45f,
                    sizeDp = 140f,
                    swayAmplitude = 35f,
                    isGlyph = false,
                )
            }
            WeatherMood.CLEAR_NIGHT -> List(6) { i ->
                AmbientParticle(
                    xFraction = 0.10f + i * 0.16f,
                    phaseOffset = (i * 0.27f) % 1f,
                    speed = 0.8f,
                    sizeDp = 3f + (i % 2),
                    swayAmplitude = 0f,
                    isGlyph = false,
                )
            }
            else -> emptyList()
        }
    }

    if (particles.isEmpty() && mood != WeatherMood.HOT_SUN) return

    val infinite = rememberInfiniteTransition(label = "weather_atmosphere")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mood == WeatherMood.RAIN || mood == WeatherMood.STORM) 3_600 else 11_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "weather_progress",
    )

    val paint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (mood) {
            WeatherMood.SNOW_WINTER -> {
                // Very gentle top cool sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF93C5FD).copy(alpha = if (smile.isNight) 0.08f else 0.09f),
                            Color.Transparent,
                        ),
                        endY = h * 0.28f,
                    ),
                )
                particles.forEach { p ->
                    val t = (progress * p.speed + p.phaseOffset) % 1f
                    val x = w * p.xFraction + sin(t * 2.0 * PI + p.phaseOffset * 8f).toFloat() * p.swayAmplitude.dp.toPx()
                    val y = -30f + t * (h * 0.85f + 60f)
                    val fade = when {
                        t < 0.08f -> t / 0.08f
                        t > 0.82f -> (1f - t) / 0.18f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    if (p.isGlyph) {
                        paint.textSize = p.sizeDp.dp.toPx()
                        paint.alpha = (fade * if (smile.isNight) 150 else 125).toInt()
                        drawContext.canvas.nativeCanvas.drawText("❄️", x, y, paint)
                    } else {
                        drawCircle(
                            color = (if (smile.isNight) Color.White else Color(0xFF60A5FA)).copy(alpha = fade * 0.34f),
                            radius = p.sizeDp.dp.toPx() / 2f,
                            center = Offset(x, y),
                        )
                    }
                }
            }

            WeatherMood.HOT_SUN -> {
                // Subtle warm amber glow at the very top edge
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF97316).copy(alpha = if (smile.isNight) 0.09f else 0.08f),
                            Color(0xFFFBBF24).copy(alpha = 0.03f),
                            Color.Transparent,
                        ),
                        endY = h * 0.34f,
                    ),
                )
                // Rising gentle heat-vapour wisps (noticeable but very delicate)
                particles.forEachIndexed { idx, p ->
                    val t = (progress * p.speed + p.phaseOffset) % 1f
                    val startX = w * p.xFraction + sin(t * 2.0 * PI).toFloat() * p.swayAmplitude.dp.toPx()
                    val yBottom = h * 0.48f - t * (h * 0.36f)
                    val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f) * if (smile.isNight) 0.11f else 0.13f
                    val path = Path().apply {
                        moveTo(startX, yBottom)
                        cubicTo(
                            startX - 18f, yBottom - 26f,
                            startX + 18f, yBottom - 54f,
                            startX - 4f + (idx % 2) * 8f, yBottom - 84f,
                        )
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFFFB923C).copy(alpha = alpha),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            WeatherMood.RAIN, WeatherMood.STORM -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF3B82F6).copy(alpha = if (smile.isNight) 0.08f else 0.05f),
                            Color.Transparent,
                        ),
                        endY = h * 0.25f,
                    ),
                )
                particles.forEach { p ->
                    val t = (progress * p.speed + p.phaseOffset) % 1f
                    val x = w * p.xFraction
                    val y = -40f + t * (h * 0.78f + 80f)
                    val alpha = (1f - t * 0.4f).coerceIn(0f, 1f) * if (smile.isNight) 0.24f else 0.18f
                    val len = p.sizeDp.dp.toPx()
                    drawLine(
                        color = Color(0xFF60A5FA).copy(alpha = alpha),
                        start = Offset(x, y),
                        end = Offset(x - len * 0.16f, y + len),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            WeatherMood.FOG_MIST -> {
                particles.forEach { p ->
                    val t = (progress * p.speed + p.phaseOffset) % 1f
                    val x = w * p.xFraction + sin(t * 2.0 * PI).toFloat() * p.swayAmplitude.dp.toPx()
                    val y = h * (0.08f + p.phaseOffset * 0.22f)
                    drawOval(
                        color = (if (smile.isNight) Color.White else Color(0xFF94A3B8)).copy(alpha = 0.06f),
                        topLeft = Offset(x - 180f, y - 38f),
                        size = Size(360f, 76f),
                    )
                }
            }

            WeatherMood.CLEAR_NIGHT -> {
                particles.forEach { p ->
                    val twinkle = (0.35f + 0.65f * sin((progress * 2.0 * PI + p.phaseOffset * 12f)).toFloat() * 0.5f + 0.32f).coerceIn(0.1f, 0.7f)
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = twinkle * 0.35f),
                        radius = p.sizeDp.dp.toPx(),
                        center = Offset(w * p.xFraction, h * (0.04f + p.phaseOffset * 0.18f)),
                    )
                }
            }

            else -> Unit
        }
    }
}
