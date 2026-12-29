package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Full-screen payment success confirmation styled cleanly after the receipt mockup:
 * soft blob backdrop, crisp receipt with "$" mark, green checkmark badge,
 * bold "Payment successful" headline, and green return button.
 */
@Composable
fun PaymentSuccessOverlay(
    headline: String = "Payment successful",
    subtitle: String? = null,
    buttonLabel: String = "Back to Smilesleep",
    onDone: () -> Unit,
) {
    BackHandler { onDone() }

    val mono = rememberMonoPalette()
    val successGreen = Color(0xFF1B8A4B)
    val badgeGreen = Color(0xFF16A34A)
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "payment_success_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (mono.isNight) mono.bg else Color.White)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("payment_success_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 32.dp)
                .scale(scale),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Soft organic blob backdrop
                    val blobColor = if (mono.isNight) Color(0xFF1E2421) else Color(0xFFEDF1F4)
                    drawCircle(
                        color = blobColor,
                        radius = w * 0.40f,
                        center = Offset(w * 0.50f, h * 0.47f),
                    )
                    drawCircle(
                        color = blobColor,
                        radius = w * 0.28f,
                        center = Offset(w * 0.30f, h * 0.56f),
                    )
                    drawCircle(
                        color = blobColor,
                        radius = w * 0.26f,
                        center = Offset(w * 0.68f, h * 0.54f),
                    )

                    // Receipt paper card with subtle shadow
                    val cardW = w * 0.54f
                    val cardH = h * 0.62f
                    val left = (w - cardW) / 2f
                    val top = h * 0.14f
                    drawRoundRect(
                        color = Color.Black.copy(alpha = if (mono.isNight) 0.35f else 0.08f),
                        topLeft = Offset(left, top + 8f),
                        size = Size(cardW, cardH),
                        cornerRadius = CornerRadius(18f, 18f),
                    )
                    drawRoundRect(
                        color = if (mono.isNight) Color(0xFF232629) else Color(0xFFF9FAFB),
                        topLeft = Offset(left, top),
                        size = Size(cardW, cardH),
                        cornerRadius = CornerRadius(18f, 18f),
                    )

                    // Receipt header pill & lines
                    val lineColor = if (mono.isNight) Color(0xFF3E454C) else Color(0xFFD5DBE0)
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(left + cardW * 0.15f, top + cardH * 0.40f),
                        size = Size(cardW * 0.70f, cardH * 0.09f),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.75f),
                        topLeft = Offset(left + cardW * 0.15f, top + cardH * 0.58f),
                        size = Size(cardW * 0.70f, cardH * 0.06f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.75f),
                        topLeft = Offset(left + cardW * 0.15f, top + cardH * 0.69f),
                        size = Size(cardW * 0.70f, cardH * 0.06f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.75f),
                        topLeft = Offset(left + cardW * 0.15f, top + cardH * 0.80f),
                        size = Size(cardW * 0.52f, cardH * 0.06f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )

                    // Subtle zigzag tail under receipt
                    val tailPath = Path().apply {
                        moveTo(left + 12f, top + cardH)
                        lineTo(left + cardW * 0.25f, top + cardH + 6f)
                        lineTo(left + cardW * 0.50f, top + cardH)
                        lineTo(left + cardW * 0.75f, top + cardH + 6f)
                        lineTo(left + cardW - 12f, top + cardH)
                    }
                    drawPath(tailPath, color = Color.Transparent)
                }

                // "$" symbol at top of receipt
                Text(
                    text = "$",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (mono.isNight) Color.White else Color(0xFF1F2937),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 34.dp),
                )

                // Green checkmark circle overlapping bottom of receipt
                Surface(
                    shape = CircleShape,
                    color = badgeGreen,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp)
                        .size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Success",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                ),
                color = mono.ink,
                textAlign = TextAlign.Center,
            )

            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.muted,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(28.dp))

            Button(
                onClick = onDone,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = successGreen,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("payment_success_done_button"),
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    ),
                )
            }
        }
    }
}
