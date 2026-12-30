package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

enum class PaymentVerificationPhase {
    IDLE,
    VERIFYING,
    SUCCESS,
    ERROR,
}

@Composable
fun PaymentVerificationModal(
    phase: PaymentVerificationPhase,
    title: String = "Verifying Payment",
    subtitle: String = "Please keep this window open while we confirm your order.",
    successTitle: String = "Payment Successful",
    successSubtitle: String = "Your purchase has been confirmed and completed.",
    errorMessage: String? = null,
    primaryButtonText: String = "Continue",
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    if (phase == PaymentVerificationPhase.IDLE) return

    val mono = rememberMonoPalette()
    var activeStepIdx by remember(phase) { mutableIntStateOf(0) }

    LaunchedEffect(phase) {
        if (phase == PaymentVerificationPhase.VERIFYING) {
            activeStepIdx = 0
            delay(550L)
            activeStepIdx = 1
            delay(650L)
            activeStepIdx = 2
        }
    }

    val steps = remember {
        listOf(
            "Checking payment details",
            "Verifying balance & security",
            "Completing your order",
        )
    }

    Dialog(
        onDismissRequest = {
            if (phase == PaymentVerificationPhase.SUCCESS || phase == PaymentVerificationPhase.ERROR) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = phase != PaymentVerificationPhase.VERIFYING,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .testTag("payment_verification_modal"),
        ) {
            AnimatedContent(
                targetState = phase,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut() },
                label = "payment_verify_phase",
            ) { current ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (current) {
                        PaymentVerificationPhase.VERIFYING -> {
                            Surface(
                                shape = CircleShape,
                                color = mono.pill,
                                modifier = Modifier.size(72.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        color = mono.ink,
                                        trackColor = mono.divider,
                                        strokeWidth = 3.5.dp,
                                        modifier = Modifier.size(44.dp),
                                    )
                                }
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                textAlign = TextAlign.Center,
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                steps.forEachIndexed { idx, label ->
                                    val done = idx < activeStepIdx
                                    val active = idx == activeStepIdx
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        when {
                                            done -> Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Done",
                                                tint = Color(0xFF16A34A),
                                                modifier = Modifier.size(18.dp),
                                            )
                                            active -> CircularProgressIndicator(
                                                color = mono.ink,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            else -> Surface(
                                                shape = CircleShape,
                                                color = mono.divider,
                                                modifier = Modifier.size(16.dp),
                                            ) {}
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (active || done) FontWeight.SemiBold else FontWeight.Normal,
                                            ),
                                            color = when {
                                                done -> Color(0xFF16A34A)
                                                active -> mono.ink
                                                else -> mono.muted
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        PaymentVerificationPhase.SUCCESS -> {
                            val popScale by animateFloatAsState(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                label = "pay_ok_scale",
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(80.dp)
                                    .scale(popScale),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Payment successful",
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(48.dp),
                                    )
                                }
                            }
                            Text(
                                text = successTitle,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = successSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = mono.accentBg,
                                    contentColor = mono.accentFg,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("payment_verification_done_btn"),
                            ) {
                                Text(primaryButtonText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }

                        PaymentVerificationPhase.ERROR -> {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFDC2626).copy(alpha = 0.12f),
                                modifier = Modifier.size(72.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = "Payment failed",
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(40.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Could Not Complete",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = errorMessage?.takeIf { it.isNotBlank() }
                                    ?: "We couldn't verify this payment right now. Please check your connection and try again.",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (onRetry != null) {
                                    Button(
                                        onClick = onRetry,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = mono.accentBg,
                                            contentColor = mono.accentFg,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Text("Try Again", fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.pill,
                                        contentColor = mono.ink,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("payment_verification_close_btn"),
                                ) {
                                    Text("Close", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        PaymentVerificationPhase.IDLE -> Unit
                    }
                }
            }
        }
    }
}
