package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.delay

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

/**
 * Clean Google Play / Material 3 style animated checkmark confirmation dialog.
 * Replaces the previous balloons/confetti popup with a crisp stroke-drawn circle
 * and sequential checkmark animation plus a minimal receipt summary.
 */
@Composable
fun CelebrationPopupDialog(
    event: CelebrationEvent,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val isCredits = event is CelebrationEvent.CreditsPurchased
    val accent = if (isCredits) Color(0xFF0F9D58) else Color(0xFF1A73E8)
    val checkColor = Color(0xFF0F9D58)

    val cardScale = remember(event) { Animatable(0.90f) }
    val cardAlpha = remember(event) { Animatable(0f) }
    val ringProgress = remember(event) { Animatable(0f) }
    val fillAlpha = remember(event) { Animatable(0f) }
    val checkProgress = remember(event) { Animatable(0f) }

    LaunchedEffect(event) {
        cardAlpha.snapTo(0f)
        cardScale.snapTo(0.90f)
        ringProgress.snapTo(0f)
        fillAlpha.snapTo(0f)
        checkProgress.snapTo(0f)

        cardAlpha.animateTo(1f, tween(200, easing = LinearOutSlowInEasing))
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
        // Step 1: Circle arc traces itself
        ringProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        )
        // Step 2: Soft fill blooms + checkmark stroke draws smoothly
        fillAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        )
        delay(40)
        checkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        )
    }

    val haloTransition = rememberInfiniteTransition(label = "check_halo")
    val haloScale by haloTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_scale",
    )
    val haloAlpha by haloTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_alpha",
    )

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
                .background(Color.Black.copy(alpha = if (smile.isNight) 0.62f else 0.42f))
                .testTag("celebration_popup_dialog"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (smile.isNight) smile.cardSurface else Color.White,
                border = BorderStroke(1.dp, smile.divider.copy(alpha = 0.8f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .scale(cardScale.value)
                    .alpha(cardAlpha.value),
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
                            contentDescription = "Close confirmation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Animated Google-style circle + checkmark stroke
                        Box(
                            modifier = Modifier.size(104.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .scale(haloScale)
                                    .background(
                                        color = checkColor.copy(alpha = haloAlpha * fillAlpha.value),
                                        shape = CircleShape,
                                    ),
                            )

                            Canvas(modifier = Modifier.size(76.dp)) {
                                val strokePx = 4.5.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)

                                // Subtle base ring
                                drawArc(
                                    color = checkColor.copy(alpha = 0.14f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )

                                // Soft inner fill bloom
                                if (fillAlpha.value > 0f) {
                                    drawCircle(
                                        color = checkColor.copy(alpha = 0.12f * fillAlpha.value),
                                        radius = (size.minDimension / 2f) - inset,
                                        center = Offset(size.width / 2f, size.height / 2f),
                                    )
                                }

                                // Sweeping active arc
                                if (ringProgress.value > 0f) {
                                    drawArc(
                                        color = checkColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * ringProgress.value,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                    )
                                }

                                // Sequential checkmark stroke
                                if (checkProgress.value > 0f) {
                                    val fullCheck = Path().apply {
                                        moveTo(size.width * 0.28f, size.height * 0.52f)
                                        lineTo(size.width * 0.44f, size.height * 0.67f)
                                        lineTo(size.width * 0.73f, size.height * 0.36f)
                                    }
                                    val measure = PathMeasure()
                                    measure.setPath(fullCheck, false)
                                    val partial = Path()
                                    measure.getSegment(
                                        startDistance = 0f,
                                        stopDistance = measure.length * checkProgress.value,
                                        destination = partial,
                                        startWithMoveTo = true,
                                    )
                                    drawPath(
                                        path = partial,
                                        color = checkColor,
                                        style = Stroke(
                                            width = 5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = checkColor.copy(alpha = 0.12f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCredits) Icons.Rounded.AutoAwesome else Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = checkColor,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isCredits) "TOP-UP VERIFIED" else "SUBSCRIPTION ACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = checkColor,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = when (event) {
                                is CelebrationEvent.ProSubscribed -> "Smilesleep Pro Active"
                                is CelebrationEvent.CreditsPurchased -> "+${event.creditsAdded} AI Credits Added"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = when (event) {
                                is CelebrationEvent.ProSubscribed ->
                                    "Your account has been upgraded. All Pro themes, rings, widgets, and credits are ready to use."
                                is CelebrationEvent.CreditsPurchased ->
                                    "Your payment has been verified and added to your Smilesleep account balance."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(18.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (smile.isNight) Color.White.copy(alpha = 0.05f) else Color(0xFFF6F8FB),
                            border = BorderStroke(1.dp, smile.divider.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                when (event) {
                                    is CelebrationEvent.ProSubscribed -> {
                                        ReceiptSummaryRow("Plan", event.planLabel)
                                        HorizontalDivider(color = smile.divider.copy(alpha = 0.55f))
                                        ReceiptSummaryRow("AI Credits", "${event.aiCredits} credits ready")
                                        HorizontalDivider(color = smile.divider.copy(alpha = 0.55f))
                                        ReceiptSummaryRow("Status", "Active", highlight = checkColor)
                                    }

                                    is CelebrationEvent.CreditsPurchased -> {
                                        ReceiptSummaryRow("Credits Added", "+${event.creditsAdded}")
                                        HorizontalDivider(color = smile.divider.copy(alpha = 0.55f))
                                        ReceiptSummaryRow("Payment", "${event.paymentMethod} • ${event.amountLabel}")
                                        HorizontalDivider(color = smile.divider.copy(alpha = 0.55f))
                                        ReceiptSummaryRow("New Balance", "${event.newBalance} credits", highlight = accent)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("celebration_continue_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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

@Composable
private fun ReceiptSummaryRow(
    label: String,
    value: String,
    highlight: Color? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = highlight ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
    }
}
