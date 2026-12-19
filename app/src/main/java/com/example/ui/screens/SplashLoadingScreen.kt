package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure illustrated animated launch splash screen (no emojis).
 * Displays drifting layered clouds, twinkling geometric stars, concentric audio waves,
 * and the Smilesleep crescent logo before gracefully revealing the app.
 */
@Composable
fun SplashLoadingScreen(
    onFinished: () -> Unit,
) {
    val smile = SmileTheme.colors
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val steps = 34
        val stepMs = 46L
        for (i in 1..steps) {
            progress = i.toFloat() / steps.toFloat()
            delay(stepMs)
        }
        delay(120L)
        onFinished()
    }

    val infinite = rememberInfiniteTransition(label = "splash")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "wave",
    )
    val drift by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "drift",
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )
    val twinkle by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "twinkle",
    )

    val bgTop = if (smile.isNight) Color(0xFF0D1729) else Color(0xFFE5F1FE)
    val bgMid = if (smile.isNight) Color(0xFF13223A) else Color(0xFFF3F8FF)
    val bgBot = if (smile.isNight) Color(0xFF0E131B) else Color(0xFFFFFFFF)
    val accent = MaterialTheme.colorScheme.primary
    val cloudBack = if (smile.isNight) Color(0xFF1C2E4A).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.72f)
    val cloudFront = if (smile.isNight) Color(0xFF182840).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f)
    val starColor = if (smile.isNight) Color(0xFF9ACBFF) else Color(0xFF4A9AF5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBot)))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Full-bleed illustrated Canvas (clouds, stars, concentric ripples)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.42f

            // Twinkling four-point geometric stars
            val stars = listOf(
                Triple(0.16f, 0.16f, 11f),
                Triple(0.82f, 0.19f, 9f),
                Triple(0.24f, 0.30f, 7f),
                Triple(0.76f, 0.34f, 12f),
                Triple(0.14f, 0.56f, 8f),
                Triple(0.87f, 0.52f, 10f),
                Triple(0.35f, 0.12f, 6f),
                Triple(0.66f, 0.14f, 8f),
            )
            stars.forEachIndexed { idx, (fx, fy, radius) ->
                val phaseAlpha = if (idx % 2 == 0) twinkle else (1.25f - twinkle).coerceIn(0.2f, 1f)
                val sx = w * fx
                val sy = h * fy + sin(wavePhase * 2 * PI + idx).toFloat() * 5f
                val starPath = Path().apply {
                    moveTo(sx, sy - radius)
                    quadraticTo(sx, sy, sx + radius, sy)
                    quadraticTo(sx, sy, sx, sy + radius)
                    quadraticTo(sx, sy, sx - radius, sy)
                    quadraticTo(sx, sy, sx, sy - radius)
                    close()
                }
                drawPath(starPath, color = starColor.copy(alpha = phaseAlpha * 0.72f))
            }

            // Concentric expanding soundwave rings behind logo
            for (rIdx in 0..2) {
                val t = (wavePhase + rIdx * 0.33f) % 1f
                val ringRadius = w * (0.16f + t * 0.28f)
                val ringAlpha = (1f - t) * 0.24f
                drawCircle(
                    color = accent.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                )
            }

            // Back drifting cloud bank
            val backShift = drift * 22f
            drawCircle(cloudBack, radius = w * 0.28f, center = Offset(w * 0.15f + backShift, h * 0.87f))
            drawCircle(cloudBack, radius = w * 0.24f, center = Offset(w * 0.45f + backShift * 0.6f, h * 0.89f))
            drawCircle(cloudBack, radius = w * 0.30f, center = Offset(w * 0.82f + backShift, h * 0.85f))

            // Front soft cloud bank
            val frontShift = -drift * 16f
            drawCircle(cloudFront, radius = w * 0.26f, center = Offset(w * 0.08f + frontShift, h * 0.94f))
            drawCircle(cloudFront, radius = w * 0.29f, center = Offset(w * 0.40f + frontShift, h * 0.96f))
            drawCircle(cloudFront, radius = w * 0.25f, center = Offset(w * 0.72f + frontShift * 0.7f, h * 0.93f))
            drawCircle(cloudFront, radius = w * 0.28f, center = Offset(w * 0.96f + frontShift, h * 0.95f))
        }

        // Foreground emblem + wordmark + smooth progress capsule
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .scale(breathe)
                    .shadow(
                        elevation = if (smile.isNight) 0.dp else 18.dp,
                        shape = CircleShape,
                        ambientColor = accent.copy(alpha = 0.25f),
                        spotColor = accent.copy(alpha = 0.25f),
                    )
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.smilesleep_logo),
                    contentDescription = "Smilesleep",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Smilesleep",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Preparing your calm audio space…",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Smooth sleek capsule progress indicator
            Surface(
                shape = RoundedCornerShape(50),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier
                    .width(176.dp)
                    .height(6.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                }
            }
        }
    }
}
