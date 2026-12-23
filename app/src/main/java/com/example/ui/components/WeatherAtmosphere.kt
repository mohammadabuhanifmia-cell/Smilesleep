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
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.graphicsLayer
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
 * Non-blocking ambient weather atmosphere overlay for HomeScreen.
 * Uses a smooth `withFrameNanos` clock and pure Compose Canvas vector shapes (no font/emoji glitches)
 * so every weather mood renders visibly and gracefully across every Android device.
 *
 * When live Open-Meteo weather is still unavailable (e.g. before location permission is granted),
 * uses a calm seasonal ambiance so the Home screen always feels alive without showing fake weather data.
 */
@Composable
fun WeatherAtmosphereOverlay(
    weather: LocalWeatherSnapshot?,
    modifier: Modifier = Modifier,
) {
    val mood = remember(weather?.mood) {
        weather?.mood ?: LocalWeatherHelper.seasonalFallbackMood()
    }
    val smile = SmileTheme.colors

    // Plays one calm ~11-second welcome burst, then gracefully fades away so it never loops or disturbs.
    val burstDurationSec = 11.0f
    var timeSec by remember(mood, weather?.updatedAtMs) { androidx.compose.runtime.mutableFloatStateOf(0f) }
    androidx.compose.runtime.LaunchedEffect(mood, weather?.updatedAtMs) {
        timeSec = 0f
        var lastNs = 0L
        while (timeSec < burstDurationSec) {
            androidx.compose.runtime.withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    timeSec += dt
                }
                lastNs = ns
            }
        }
    }

    if (timeSec >= burstDurationSec) return

    val burstEnvelope = when {
        timeSec < 1.2f -> (timeSec / 1.2f).coerceIn(0f, 1f)
        timeSec > burstDurationSec - 2.4f -> ((burstDurationSec - timeSec) / 2.4f).coerceIn(0f, 1f)
        else -> 1f
    }

    val particles = remember(mood) {
        when (mood) {
            WeatherMood.SNOW_WINTER -> List(28) { i ->
                val isCrystal = i % 2 == 0
                AmbientParticle(
                    xFraction = ((i * 0.137f + 0.04f) % 0.94f) + 0.03f,
                    phaseOffset = (i * 0.083f) % 1f,
                    speed = if (isCrystal) 0.075f + (i % 4) * 0.018f else 0.105f + (i % 3) * 0.022f,
                    sizeDp = if (isCrystal) 5.5f + (i % 3) * 2.2f else 2.2f + (i % 3) * 1.1f,
                    swayAmplitude = if (isCrystal) 22f + (i % 4) * 6f else 14f + (i % 3) * 5f,
                    isGlyph = isCrystal,
                )
            }
            WeatherMood.RAIN, WeatherMood.STORM -> List(30) { i ->
                AmbientParticle(
                    xFraction = ((i * 0.097f + 0.02f) % 0.98f),
                    phaseOffset = (i * 0.131f) % 1f,
                    speed = if (mood == WeatherMood.STORM) 0.85f + (i % 4) * 0.18f else 0.60f + (i % 4) * 0.14f,
                    sizeDp = 22f + (i % 4) * 8f,
                    swayAmplitude = 0f,
                    isGlyph = i % 5 == 0,
                )
            }
            WeatherMood.HOT_SUN -> List(12) { i ->
                AmbientParticle(
                    xFraction = 0.07f + (i * 0.08f) % 0.88f,
                    phaseOffset = (i * 0.17f) % 1f,
                    speed = 0.11f + (i % 3) * 0.03f,
                    sizeDp = 42f + (i % 3) * 16f,
                    swayAmplitude = 18f + (i % 2) * 8f,
                    isGlyph = i < 7,
                )
            }
            WeatherMood.CLEAR_SUN -> List(18) { i ->
                AmbientParticle(
                    xFraction = ((i * 0.113f + 0.05f) % 0.92f) + 0.04f,
                    phaseOffset = (i * 0.149f) % 1f,
                    speed = 0.055f + (i % 4) * 0.015f,
                    sizeDp = 2.6f + (i % 3) * 1.4f,
                    swayAmplitude = 18f + (i % 3) * 7f,
                    isGlyph = i % 4 == 0,
                )
            }
            WeatherMood.CLOUDY -> List(14) { i ->
                AmbientParticle(
                    xFraction = ((i * 0.17f + 0.03f) % 0.94f),
                    phaseOffset = (i * 0.21f) % 1f,
                    speed = if (i < 4) 0.025f + i * 0.008f else 0.07f + (i % 3) * 0.02f,
                    sizeDp = if (i < 4) 90f + i * 24f else 2.5f + (i % 3) * 1.0f,
                    swayAmplitude = 16f,
                    isGlyph = i < 4,
                )
            }
            WeatherMood.FOG_MIST -> List(10) { i ->
                AmbientParticle(
                    xFraction = ((i * 0.19f + 0.02f) % 0.95f),
                    phaseOffset = (i * 0.25f) % 1f,
                    speed = if (i < 5) 0.03f + i * 0.006f else 0.08f,
                    sizeDp = if (i < 5) 140f else 3f,
                    swayAmplitude = 28f,
                    isGlyph = i < 5,
                )
            }
            WeatherMood.CLEAR_NIGHT -> List(20) { i ->
                AmbientParticle(
                    xFraction = ((i * 0.143f + 0.04f) % 0.92f) + 0.04f,
                    phaseOffset = (i * 0.193f) % 1f,
                    speed = 0.35f + (i % 4) * 0.12f,
                    sizeDp = if (i % 3 == 0) 4.5f else 2.2f + (i % 2) * 0.8f,
                    swayAmplitude = 0f,
                    isGlyph = i % 3 == 0,
                )
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = burstEnvelope },
    ) {
        val w = size.width
        val h = size.height
        val tBase = timeSec

        when (mood) {
            WeatherMood.SNOW_WINTER -> {
                // Soft crisp wintry sheen along top edge
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF93C5FD).copy(alpha = if (smile.isNight) 0.13f else 0.16f),
                            Color(0xFFDBEAFE).copy(alpha = if (smile.isNight) 0.03f else 0.06f),
                            Color.Transparent,
                        ),
                        endY = h * 0.32f,
                    ),
                )
                val flakeColor = if (smile.isNight) Color(0xFFEAF4FF) else Color(0xFF3B82F6)
                val coreColor = if (smile.isNight) Color.White else Color(0xFF60A5FA)
                particles.forEachIndexed { idx, p ->
                    val t = (tBase * p.speed + p.phaseOffset) % 1f
                    val sway = sin(t * 2.0 * PI * 1.6 + idx * 1.1).toFloat() * p.swayAmplitude.dp.toPx()
                    val x = w * p.xFraction + sway
                    val y = -28.dp.toPx() + t * (h + 56.dp.toPx())
                    val fade = when {
                        t < 0.07f -> t / 0.07f
                        t > 0.86f -> (1f - t) / 0.14f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    if (p.isGlyph) {
                        val r = p.sizeDp.dp.toPx()
                        val alpha = fade * if (smile.isNight) 0.72f else 0.62f
                        val spin = (tBase * (0.45f + (idx % 3) * 0.18f) + idx) * (if (idx % 2 == 0) 1f else -1f)
                        drawSnowflakeCrystal(
                            center = Offset(x, y),
                            radius = r,
                            rotationRad = spin,
                            color = flakeColor.copy(alpha = alpha),
                            strokePx = (1.35.dp.toPx()).coerceAtLeast(1.6f),
                        )
                    } else {
                        val r = p.sizeDp.dp.toPx()
                        drawCircle(
                            color = coreColor.copy(alpha = fade * if (smile.isNight) 0.56f else 0.42f),
                            radius = r,
                            center = Offset(x, y),
                        )
                    }
                }
            }

            WeatherMood.RAIN, WeatherMood.STORM -> {
                val topAlpha = if (mood == WeatherMood.STORM) 0.18f else 0.11f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(if (mood == WeatherMood.STORM) 0xFF334155 else 0xFF3B82F6).copy(alpha = if (smile.isNight) topAlpha else topAlpha * 0.8f),
                            Color.Transparent,
                        ),
                        endY = h * 0.30f,
                    ),
                )
                val dropColor = if (smile.isNight) Color(0xFF93C5FD) else Color(0xFF2563EB)
                particles.forEachIndexed { idx, p ->
                    val t = (tBase * p.speed + p.phaseOffset) % 1f
                    val x = (w * p.xFraction - t * 34.dp.toPx() + w) % w
                    val y = -36.dp.toPx() + t * (h + 72.dp.toPx())
                    val fade = when {
                        t < 0.08f -> t / 0.08f
                        t > 0.88f -> (1f - t) / 0.12f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val len = p.sizeDp.dp.toPx()
                    drawLine(
                        color = dropColor.copy(alpha = fade * if (smile.isNight) 0.42f else 0.34f),
                        start = Offset(x, y),
                        end = Offset(x - len * 0.18f, y + len),
                        strokeWidth = (1.6.dp.toPx()).coerceAtLeast(1.8f),
                        cap = StrokeCap.Round,
                    )
                    if (p.isGlyph && t > 0.90f) {
                        val ripple = (t - 0.90f) / 0.10f
                        drawOval(
                            color = dropColor.copy(alpha = (1f - ripple) * 0.25f),
                            topLeft = Offset(x - 10.dp.toPx() * ripple, h - 18.dp.toPx() - (idx % 3) * 14.dp.toPx()),
                            size = Size(20.dp.toPx() * ripple, 5.dp.toPx() * ripple),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
            }

            WeatherMood.HOT_SUN -> {
                val pulse = 0.85f + 0.15f * sin(tBase * 1.4f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF97316).copy(alpha = (if (smile.isNight) 0.13f else 0.12f) * pulse),
                            Color(0xFFFBBF24).copy(alpha = 0.05f * pulse),
                            Color.Transparent,
                        ),
                        endY = h * 0.38f,
                    ),
                )
                particles.forEachIndexed { idx, p ->
                    val t = (tBase * p.speed + p.phaseOffset) % 1f
                    val fade = sin(t * PI).toFloat().coerceIn(0f, 1f)
                    val startX = w * p.xFraction + sin(t * 2.0 * PI + idx).toFloat() * p.swayAmplitude.dp.toPx()
                    if (p.isGlyph) {
                        // Delicate rising amber heat-vapour ribbon
                        val yBottom = h * 0.72f - t * (h * 0.62f)
                        val waveH = p.sizeDp.dp.toPx() * 1.7f
                        val path = Path().apply {
                            moveTo(startX, yBottom)
                            cubicTo(
                                startX - 20.dp.toPx(), yBottom - waveH * 0.33f,
                                startX + 20.dp.toPx(), yBottom - waveH * 0.66f,
                                startX - 4.dp.toPx() + (idx % 2) * 8.dp.toPx(), yBottom - waveH,
                            )
                        }
                        drawPath(
                            path = path,
                            color = Color(0xFFFB923C).copy(alpha = fade * if (smile.isNight) 0.19f else 0.22f),
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    } else {
                        // Warm floating sun-dust motes drifting slowly upward
                        val y = h * 0.85f - t * (h * 0.80f)
                        drawCircle(
                            color = Color(0xFFFBBF24).copy(alpha = fade * 0.42f),
                            radius = (2.8.dp.toPx() + (idx % 3) * 1.0.dp.toPx()),
                            center = Offset(startX, y),
                        )
                    }
                }
            }

            WeatherMood.CLEAR_SUN -> {
                // Soft golden sun glow in upper right corner
                val glowRadius = w * 0.65f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE047).copy(alpha = if (smile.isNight) 0.08f else 0.14f),
                            Color(0xFFFBBF24).copy(alpha = if (smile.isNight) 0.02f else 0.04f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.88f, 0f),
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = Offset(w * 0.88f, 0f),
                )
                // Gently falling golden pollen / sunlight motes
                particles.forEachIndexed { idx, p ->
                    val t = (tBase * p.speed + p.phaseOffset) % 1f
                    val sway = sin(t * 2.0 * PI * 1.3 + idx * 0.9f).toFloat() * p.swayAmplitude.dp.toPx()
                    val x = w * p.xFraction + sway
                    val y = -16.dp.toPx() + t * (h * 0.85f + 32.dp.toPx())
                    val fade = sin(t * PI).toFloat().coerceIn(0f, 1f)
                    if (p.isGlyph) {
                        drawSparkleStar(
                            center = Offset(x, y),
                            radius = p.sizeDp.dp.toPx() * 1.4f,
                            color = Color(0xFFF59E0B).copy(alpha = fade * 0.46f),
                        )
                    } else {
                        drawCircle(
                            color = Color(0xFFFBBF24).copy(alpha = fade * 0.36f),
                            radius = p.sizeDp.dp.toPx(),
                            center = Offset(x, y),
                        )
                    }
                }
            }

            WeatherMood.CLOUDY -> {
                val puffColor = if (smile.isNight) Color(0xFF94A3B8) else Color(0xFF64748B)
                particles.forEachIndexed { idx, p ->
                    val t = (tBase * p.speed + p.phaseOffset) % 1f
                    if (p.isGlyph) {
                        val cx = -p.sizeDp.dp.toPx() + t * (w + p.sizeDp.dp.toPx() * 2f)
                        val cy = h * (0.06f + (idx % 4) * 0.08f)
                        drawOval(
                            color = puffColor.copy(alpha = if (smile.isNight) 0.09f else 0.08f),
                            topLeft = Offset(cx - p.sizeDp.dp.toPx() / 2f, cy - 18.dp.toPx()),
                            size = Size(p.sizeDp.dp.toPx(), 36.dp.toPx()),
                        )
                    } else {
                        val x = w * p.xFraction + sin(t * 2.0 * PI + idx).toFloat() * p.swayAmplitude.dp.toPx()
                        val y = -12.dp.toPx() + t * (h * 0.72f)
                        val fade = sin(t * PI).toFloat().coerceIn(0f, 1f)
                        drawCircle(
                            color = puffColor.copy(alpha = fade * 0.25f),
                            radius = p.sizeDp.dp.toPx(),
                            center = Offset(x, y),
                        )
                    }
                }
            }

            WeatherMood.FOG_MIST -> {
                val mistColor = if (smile.isNight) Color(0xFFE2E8F0) else Color(0xFF94A3B8)
                particles.forEachIndexed { idx, p ->
                    val t = (tBase * p.speed + p.phaseOffset) % 1f
                    if (p.isGlyph) {
                        val cx = -120.dp.toPx() + t * (w + 240.dp.toPx())
                        val cy = h * (0.07f + (idx % 5) * 0.10f)
                        drawOval(
                            color = mistColor.copy(alpha = if (smile.isNight) 0.09f else 0.11f),
                            topLeft = Offset(cx - 120.dp.toPx(), cy - 28.dp.toPx()),
                            size = Size(240.dp.toPx(), 56.dp.toPx()),
                        )
                    } else {
                        val x = w * p.xFraction + sin(t * 2.0 * PI + idx).toFloat() * 14.dp.toPx()
                        val y = -10.dp.toPx() + t * (h * 0.65f)
                        val fade = sin(t * PI).toFloat().coerceIn(0f, 1f)
                        drawCircle(
                            color = mistColor.copy(alpha = fade * 0.30f),
                            radius = p.sizeDp.dp.toPx(),
                            center = Offset(x, y),
                        )
                    }
                }
            }

            WeatherMood.CLEAR_NIGHT -> {
                val starColor = if (smile.isNight) Color(0xFFFDE68A) else Color(0xFF6366F1)
                particles.forEachIndexed { idx, p ->
                    val twinkle = (0.35f + 0.65f * ((sin(tBase * p.speed * 2.2f + idx * 1.7f) + 1f) * 0.5f))
                        .coerceIn(0.15f, 1f)
                    val cx = w * p.xFraction
                    val cy = h * (0.03f + ((idx * 0.071f) % 0.42f))
                    if (p.isGlyph) {
                        drawSparkleStar(
                            center = Offset(cx, cy),
                            radius = p.sizeDp.dp.toPx() * (0.7f + twinkle * 0.5f),
                            color = starColor.copy(alpha = twinkle * if (smile.isNight) 0.65f else 0.38f),
                        )
                    } else {
                        drawCircle(
                            color = starColor.copy(alpha = twinkle * if (smile.isNight) 0.52f else 0.28f),
                            radius = p.sizeDp.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }
                }
                // Delicate periodic shooting star across the upper sky every 8 seconds
                val meteorCycle = tBase % 8.0f
                if (meteorCycle < 1.1f) {
                    val m = meteorCycle / 1.1f
                    val startX = w * 0.85f - m * w * 0.65f
                    val startY = h * 0.04f + m * h * 0.16f
                    val fade = sin(m * PI).toFloat().coerceIn(0f, 1f)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(starColor.copy(alpha = 0.72f * fade), Color.Transparent),
                            start = Offset(startX, startY),
                            end = Offset(startX + 46.dp.toPx(), startY - 11.dp.toPx()),
                        ),
                        start = Offset(startX, startY),
                        end = Offset(startX + 46.dp.toPx(), startY - 11.dp.toPx()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSnowflakeCrystal(
    center: Offset,
    radius: Float,
    rotationRad: Float,
    color: Color,
    strokePx: Float,
) {
    for (i in 0 until 6) {
        val angle = rotationRad + i * (PI / 3.0)
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        val tip = Offset(center.x + dx * radius, center.y + dy * radius)
        drawLine(color = color, start = center, end = tip, strokeWidth = strokePx, cap = StrokeCap.Round)
        // Tiny side branches for a delicate real crystal silhouette
        val branchAnchor = Offset(center.x + dx * radius * 0.62f, center.y + dy * radius * 0.62f)
        val bLen = radius * 0.34f
        val leftAngle = angle + 0.65
        val rightAngle = angle - 0.65
        drawLine(
            color = color.copy(alpha = color.alpha * 0.85f),
            start = branchAnchor,
            end = Offset(branchAnchor.x + cos(leftAngle).toFloat() * bLen, branchAnchor.y + sin(leftAngle).toFloat() * bLen),
            strokeWidth = strokePx * 0.75f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color.copy(alpha = color.alpha * 0.85f),
            start = branchAnchor,
            end = Offset(branchAnchor.x + cos(rightAngle).toFloat() * bLen, branchAnchor.y + sin(rightAngle).toFloat() * bLen),
            strokeWidth = strokePx * 0.75f,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(color = color.copy(alpha = (color.alpha * 0.9f).coerceIn(0f, 1f)), radius = strokePx * 0.9f, center = center)
}

private fun DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}
