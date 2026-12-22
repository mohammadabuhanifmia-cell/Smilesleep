package com.example.ui.screens.dreamguard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.DreamGuardStats
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun DreamGuardCanvas(
    round: DreamGuardRoundState,
    stats: DreamGuardStats,
    onTapNormalized: (xFrac: Float, yFrac: Float, arenaW: Float, arenaH: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stars = remember { generateStars(36) }
    val pulse by rememberInfiniteTransition(label = "dg_pulse").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "dg_phase",
    )

    Canvas(
        modifier = modifier.pointerInput(round.phase) {
            detectTapGestures { offset ->
                if (size.width > 0 && size.height > 0) {
                    onTapNormalized(
                        offset.x / size.width.toFloat(),
                        offset.y / size.height.toFloat(),
                        size.width.toFloat(),
                        size.height.toFloat(),
                    )
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val arenaRadius = min(w, h) * 0.46f
        val chapter = round.chapter

        // 1. Calm chapter sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(chapter.skyTop, chapter.skyBottom),
            ),
        )

        // Subtle radial moon sanctuary glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF60A5FA).copy(alpha = 0.22f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = arenaRadius * 1.1f,
            ),
            center = Offset(cx, cy),
            radius = arenaRadius * 1.1f,
        )

        // 2. Twinkling starfield
        stars.forEach { star ->
            val twinkle = 0.35f + 0.65f * ((sin(pulse + star.twinkleOffset) + 1f) / 2f)
            drawCircle(
                color = Color.White.copy(alpha = twinkle * 0.72f),
                radius = min(w, h) * star.sizeFrac,
                center = Offset(star.xFrac * w, star.yFrac * h),
            )
        }

        // 3. Soft sanctuary orbit guides
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = arenaRadius * 0.92f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.11f),
            radius = arenaRadius * 0.56f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.2f),
        )

        // 4. Warm Blanket regenerative aura
        if (stats.warmBlanketLv > 0) {
            val blanketR = arenaRadius * (0.28f + 0.02f * sin(pulse * 1.5f))
            drawCircle(
                color = Color(0xFFFBBF24).copy(alpha = 0.14f),
                radius = blanketR,
                center = Offset(cx, cy),
            )
        }

        // 5. Lullaby Chime expanding shockwave ring
        if (round.chimeRingProgress in 0f..1f) {
            val r = arenaRadius * (0.18f + round.chimeRingProgress * 0.95f)
            drawCircle(
                color = Color(0xFFA78BFA).copy(alpha = (1f - round.chimeRingProgress) * 0.75f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 6f * (1f - round.chimeRingProgress * 0.5f)),
            )
        }

        // 6. Rain Shield protective dome
        if (round.shield > 0f && round.maxShield > 0f) {
            val alpha = (round.shield / round.maxShield).coerceIn(0.25f, 1f) * 0.65f
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = alpha * 0.18f),
                radius = arenaRadius * 0.34f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = alpha),
                radius = arenaRadius * 0.34f,
                center = Offset(cx, cy),
                style = Stroke(width = 4.5f),
            )
        }

        // 7. Central Dream Core (sleeping sanctuary heart)
        val coreBreath = 1f + 0.05f * sin(pulse * 1.4f)
        val coreR = arenaRadius * 0.16f * coreBreath
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFF60A5FA), Color(0xFF1D4ED8).copy(alpha = 0.1f)),
                center = Offset(cx, cy),
                radius = coreR * 1.85f,
            ),
            center = Offset(cx, cy),
            radius = coreR * 1.85f,
        )
        drawCircle(
            color = Color(0xFFFDE047),
            radius = coreR,
            center = Offset(cx, cy),
        )
        // Crescent cut inside core for cozy moon feel
        drawCircle(
            color = chapter.skyBottom.copy(alpha = 0.62f),
            radius = coreR * 0.76f,
            center = Offset(cx + coreR * 0.34f, cy - coreR * 0.22f),
        )

        // 8. Orbiting Moon Lantern auto-defense turret
        val lanternDist = arenaRadius * 0.32f
        val lx = cx + cos(round.lanternAngle) * lanternDist
        val ly = cy + sin(round.lanternAngle) * lanternDist
        drawCircle(
            color = Color(0xFFFDE047).copy(alpha = 0.32f),
            radius = arenaRadius * 0.085f,
            center = Offset(lx, ly),
        )
        drawCircle(
            color = Color(0xFFFEF9C3),
            radius = arenaRadius * 0.045f,
            center = Offset(lx, ly),
        )

        // 9. Auto-defense Moon Lantern beams
        round.beams.forEach { beam ->
            val a = (beam.life / 0.22f).coerceIn(0f, 1f)
            drawLine(
                color = beam.color.copy(alpha = a),
                start = Offset(lx, ly),
                end = Offset(beam.targetX * w, beam.targetY * h),
                strokeWidth = 5f * a + 1.5f,
                cap = StrokeCap.Round,
            )
        }

        // 10. Floating golden Dream Orbs
        round.orbs.forEach { orb ->
            val ox = orb.xFrac * w
            val oy = orb.yFrac * h + sin(pulse * 2f + orb.phase) * 6f
            val orbR = min(w, h) * 0.040f
            drawCircle(
                color = Color(0xFFFACC15).copy(alpha = 0.30f),
                radius = orbR * 1.65f,
                center = Offset(ox, oy),
            )
            drawCircle(
                color = Color(0xFFFDE047),
                radius = orbR,
                center = Offset(ox, oy),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.78f),
                radius = orbR * 0.35f,
                center = Offset(ox - orbR * 0.28f, oy - orbR * 0.28f),
            )
        }

        // 11. Monsters
        round.monsters.forEach { m ->
            val (mx, my) = monsterScreenPos(m, cx, cy, arenaRadius)
            val wobbleY = sin(pulse * 3f + m.wobblePhase) * 4f
            val center = Offset(mx, my + wobbleY)
            val r = min(w, h) * m.kind.radiusFrac
            drawDreamMonster(m, center, r)
        }

        // 12. Tap ripples
        round.ripples.forEach { rp ->
            val alpha = (1f - rp.progress).coerceIn(0f, 1f) * 0.72f
            drawCircle(
                color = rp.color.copy(alpha = alpha),
                radius = min(w, h) * (0.03f + rp.progress * 0.09f),
                center = Offset(rp.xFrac * w, rp.yFrac * h),
                style = Stroke(width = 3.5f * alpha + 1f),
            )
        }

        // 13. Dream Freeze calm ice tint
        if (round.freezeRemainingSec > 0f) {
            drawRect(
                color = Color(0xFF38BDF8).copy(alpha = 0.16f),
            )
            drawRoundRect(
                color = Color(0xFF7DD3FC).copy(alpha = 0.55f),
                topLeft = Offset(4f, 4f),
                size = Size(w - 8f, h - 8f),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 6f),
            )
        }

        // 14. Starlight Burst flash
        if (round.burstFlash > 0f) {
            drawRect(
                color = Color(0xFFFEF08A).copy(alpha = (round.burstFlash * 0.45f).coerceIn(0f, 0.5f)),
            )
        }
    }
}

private fun DrawScope.drawDreamMonster(m: DreamMonster, center: Offset, r: Float) {
    val flashMix = if (m.hitFlash > 0f) Color.White else m.kind.bodyColor
    val glow = if (m.slowTimer > 0f) Color(0xFF7DD3FC) else m.kind.glowColor

    // Soft outer glow
    drawCircle(
        color = glow.copy(alpha = 0.28f),
        radius = r * 1.4f,
        center = center,
    )

    when (m.kind) {
        MonsterKind.WORRY_CLOUD -> {
            drawCircle(flashMix, radius = r * 0.8f, center = Offset(center.x - r * 0.45f, center.y))
            drawCircle(flashMix, radius = r * 0.85f, center = Offset(center.x + r * 0.4f, center.y + r * 0.08f))
            drawCircle(flashMix, radius = r * 0.9f, center = Offset(center.x, center.y - r * 0.35f))
        }
        MonsterKind.STATIC_BUG -> {
            val path = Path().apply {
                moveTo(center.x, center.y - r * 1.15f)
                lineTo(center.x + r * 1.1f, center.y)
                lineTo(center.x, center.y + r * 1.15f)
                lineTo(center.x - r * 1.1f, center.y)
                close()
            }
            drawPath(path, color = flashMix)
        }
        MonsterKind.NIGHTMARE_GOLEM -> {
            drawRoundRect(
                color = flashMix,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                cornerRadius = CornerRadius(r * 0.4f, r * 0.4f),
            )
            // Tiny horns
            drawCircle(glow, radius = r * 0.3f, center = Offset(center.x - r * 0.65f, center.y - r * 0.95f))
            drawCircle(glow, radius = r * 0.3f, center = Offset(center.x + r * 0.65f, center.y - r * 0.95f))
        }
        else -> {
            drawCircle(color = flashMix, radius = r, center = center)
        }
    }

    // Playful glowing eyes
    val eyeOffsetX = r * 0.32f
    val eyeOffsetY = -r * 0.1f
    val eyeR = r * 0.18f
    drawCircle(Color.White, radius = eyeR, center = Offset(center.x - eyeOffsetX, center.y + eyeOffsetY))
    drawCircle(Color.White, radius = eyeR, center = Offset(center.x + eyeOffsetX, center.y + eyeOffsetY))
    drawCircle(Color(0xFF0F172A), radius = eyeR * 0.52f, center = Offset(center.x - eyeOffsetX, center.y + eyeOffsetY))
    drawCircle(Color(0xFF0F172A), radius = eyeR * 0.52f, center = Offset(center.x + eyeOffsetX, center.y + eyeOffsetY))

    // HP bar if damaged
    if (m.hp < m.maxHp) {
        val barW = r * 2.1f
        val barH = 6f
        val topLeft = Offset(center.x - barW / 2f, center.y - r - 12f)
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = topLeft,
            size = Size(barW, barH),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = Color(0xFF4ADE80),
            topLeft = topLeft,
            size = Size(barW * (m.hp / m.maxHp).coerceIn(0f, 1f), barH),
            cornerRadius = CornerRadius(3f, 3f),
        )
    }
}
