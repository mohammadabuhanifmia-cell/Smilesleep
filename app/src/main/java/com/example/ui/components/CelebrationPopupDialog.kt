package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.SmileTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

sealed class CelebrationEvent {
    data class ProSubscribed(
        val planLabel: String,
        val aiCredits: Int,
    ) : CelebrationEvent()

    data class CreditsPurchased(
        val creditsAdded: Int,
        val newBalance: Int,
        val paymentMethod: String,
        val amountLabel: String,
    ) : CelebrationEvent()
}

private data class ConfettiSpec(
    val xFraction: Float,
    val startDelayFraction: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val isCircle: Boolean,
    val swayAmplitudeDp: Float,
    val swaySpeed: Float,
    val spinSpeed: Float,
    val color: Color,
)

private data class BalloonSpec(
    val xFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val startOffset: Float,
    val swayAmplitudeDp: Float,
    val color: Color,
    val highlightColor: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CelebrationPopupDialog(
    event: CelebrationEvent,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primaryBlue = Color(0xFF1877F2)
    val accentGold = Color(0xFFFFB300)
    val accentEmerald = Color(0xFF16A34A)
    val isCredits = event is CelebrationEvent.CreditsPurchased

    val cardScale = remember { Animatable(0.78f) }
    LaunchedEffect(event) {
        cardScale.snapTo(0.78f)
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "celebration_particles")
    val fallProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "confetti_fall",
    )
    val balloonProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "balloon_rise",
    )
    val pulseBadge by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "medallion_pulse",
    )

    val confettiList = remember {
        val palette = listOf(
            Color(0xFF1877F2),
            Color(0xFFFFB300),
            Color(0xFFE85D75),
            Color(0xFF22C55E),
            Color(0xFF8B5CF6),
            Color(0xFF38BDF8),
            Color(0xFFF97316),
        )
        val rng = Random(4207)
        List(58) { idx ->
            ConfettiSpec(
                xFraction = rng.nextFloat(),
                startDelayFraction = rng.nextFloat(),
                speedFactor = 0.75f + rng.nextFloat() * 0.7f,
                sizeDp = 7f + rng.nextFloat() * 7f,
                isCircle = idx % 4 == 0,
                swayAmplitudeDp = 12f + rng.nextFloat() * 20f,
                swaySpeed = 1.5f + rng.nextFloat() * 2.5f,
                spinSpeed = 180f + rng.nextFloat() * 360f,
                color = palette[idx % palette.size],
            )
        }
    }

    val balloonList = remember {
        val pairs = listOf(
            Color(0xFF1877F2) to Color(0xFF93C5FD),
            Color(0xFFE85D75) to Color(0xFFFDA4AF),
            Color(0xFFFFB300) to Color(0xFFFDE68A),
            Color(0xFF22C55E) to Color(0xFF86EFAC),
            Color(0xFF8B5CF6) to Color(0xFFC4B5FD),
            Color(0xFF06B6D4) to Color(0xFFA5F3FC),
        )
        val rng = Random(8811)
        List(10) { idx ->
            val pair = pairs[idx % pairs.size]
            BalloonSpec(
                xFraction = 0.06f + (idx / 9.5f) * 0.88f,
                radiusDp = 20f + rng.nextFloat() * 10f,
                speedFactor = 0.82f + rng.nextFloat() * 0.45f,
                startOffset = rng.nextFloat(),
                swayAmplitudeDp = 10f + rng.nextFloat() * 14f,
                color = pair.first,
                highlightColor = pair.second,
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .testTag("celebration_popup_dialog"),
            contentAlignment = Alignment.Center,
        ) {
            // Fullscreen animated Balloons + Falling Confetti layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val density = density

                // Floating Balloons rising from bottom
                balloonList.forEach { b ->
                    val t = (balloonProgress * b.speedFactor + b.startOffset) % 1f
                    val rPx = b.radiusDp * density
                    val balloonH = rPx * 2.35f
                    val balloonW = rPx * 1.85f
                    val cy = (h + balloonH) - t * (h + balloonH * 2.2f)
                    val sway = sin(t * 2f * PI.toFloat() * 2f) * (b.swayAmplitudeDp * density)
                    val cx = (b.xFraction * w + sway).coerceIn(rPx, w - rPx)

                    // Curvy balloon string
                    val stringPath = Path().apply {
                        val topY = cy + balloonH * 0.52f
                        moveTo(cx, topY)
                        cubicTo(
                            cx - 8f * density,
                            topY + 22f * density,
                            cx + 10f * density,
                            topY + 44f * density,
                            cx - 4f * density,
                            topY + 72f * density,
                        )
                    }
                    drawPath(
                        path = stringPath,
                        color = Color.White.copy(alpha = 0.65f),
                        style = Stroke(width = 1.6f * density, cap = StrokeCap.Round),
                    )

                    // Little knot
                    val knotPath = Path().apply {
                        val ky = cy + balloonH * 0.48f
                        moveTo(cx - 4f * density, ky + 6f * density)
                        lineTo(cx + 4f * density, ky + 6f * density)
                        lineTo(cx, ky)
                        close()
                    }
                    drawPath(knotPath, color = b.color.copy(alpha = 0.92f))

                    // Glossy balloon body
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(b.highlightColor, b.color),
                            center = Offset(cx - balloonW * 0.18f, cy - balloonH * 0.18f),
                            radius = balloonH * 0.72f,
                        ),
                        topLeft = Offset(cx - balloonW / 2f, cy - balloonH / 2f),
                        size = Size(balloonW, balloonH),
                        alpha = 0.94f,
                    )

                    // Specular shine spot
                    drawOval(
                        color = Color.White.copy(alpha = 0.42f),
                        topLeft = Offset(cx - balloonW * 0.28f, cy - balloonH * 0.30f),
                        size = Size(balloonW * 0.20f, balloonH * 0.24f),
                    )
                }

                // Falling Confetti ribbons & dots
                confettiList.forEach { c ->
                    val t = (fallProgress * c.speedFactor + c.startDelayFraction) % 1f
                    val pxSize = c.sizeDp * density
                    val y = -pxSize * 2f + t * (h + pxSize * 4f)
                    val sway = cos(t * 2f * PI.toFloat() * c.swaySpeed) * (c.swayAmplitudeDp * density)
                    val x = (c.xFraction * w + sway).coerceIn(0f, w)
                    val angle = t * c.spinSpeed

                    if (c.isCircle) {
                        drawCircle(
                            color = c.color,
                            radius = pxSize * 0.42f,
                            center = Offset(x, y),
                            alpha = 0.95f,
                        )
                    } else {
                        rotate(degrees = angle, pivot = Offset(x, y)) {
                            drawRoundRect(
                                color = c.color,
                                topLeft = Offset(x - pxSize * 0.55f, y - pxSize * 0.24f),
                                size = Size(pxSize * 1.1f, pxSize * 0.48f),
                                cornerRadius = CornerRadius(2f * density, 2f * density),
                                alpha = 0.95f,
                            )
                        }
                    }
                }
            }

            // Centered Celebration Thank-You Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (smile.isNight) smile.cardSurface else Color.White,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = (if (isCredits) accentGold else primaryBlue).copy(alpha = 0.45f),
                ),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .padding(horizontal = 22.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .scale(cardScale.value),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("celebration_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close celebration",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Celebratory Medallion
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .scale(pulseBadge)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = if (isCredits) {
                                            listOf(Color(0xFFFFB300), Color(0xFFF97316))
                                        } else {
                                            listOf(primaryBlue, Color(0xFF6366F1))
                                        },
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isCredits) Icons.Rounded.AutoAwesome else Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(40.dp),
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (isCredits) accentGold else accentEmerald).copy(alpha = 0.14f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Celebration,
                                    contentDescription = null,
                                    tint = if (isCredits) Color(0xFFD97706) else accentEmerald,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isCredits) "TOP-UP APPROVED" else "THANK YOU!",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = if (isCredits) Color(0xFFD97706) else accentEmerald,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = when (event) {
                                is CelebrationEvent.ProSubscribed -> "You're Subscribed to Pro!"
                                is CelebrationEvent.CreditsPurchased -> "+${event.creditsAdded} AI Credits Added!"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = when (event) {
                                is CelebrationEvent.ProSubscribed ->
                                    "Thank you for unlocking ${event.planLabel}! Your Pro perks and ${event.aiCredits} AI credits are active right now."
                                is CelebrationEvent.CreditsPurchased ->
                                    "Thank you for your support! Your ${event.paymentMethod} (${event.amountLabel}) top-up was verified and added to your balance."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(14.dp))

                        when (event) {
                            is CelebrationEvent.ProSubscribed -> {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    listOf(
                                        "${event.aiCredits} AI Credits",
                                        "Pro Badges & Rings",
                                        "Custom Themes",
                                        "Home Widgets",
                                    ).forEach { perk ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = smile.blueSoft,
                                            border = BorderStroke(1.dp, primaryBlue.copy(alpha = 0.25f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = primaryBlue,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = perk,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = primaryBlue,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            is CelebrationEvent.CreditsPurchased -> {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = smile.blueSoft,
                                    border = BorderStroke(1.dp, primaryBlue.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = "Updated AI Credit Balance",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${event.newBalance} Credits",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = primaryBlue,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCredits) Color(0xFFD97706) else primaryBlue,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("celebration_continue_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Celebration,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isCredits) "Awesome, Continue!" else "Explore Pro Now!",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}
