package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Interactive 3D-flippable Smilesleep Premium Card matching the exact HTML reference design.
 * Supports tap-to-flip, masked/revealed CVV, and optional automatic flip after 10s.
 */
@Composable
fun FlippableSmilesleepCard(
    holderName: String,
    cardNumber: String,
    expiry: String,
    cvv: String,
    sperxBalance: Long,
    flipped: Boolean,
    revealCvv: Boolean = true,
    onFlipToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val frontBmp = remember(holderName, cardNumber, expiry, sperxBalance) {
        CardBitmapExporter.renderCardFrontBitmap(
            context = context,
            holderName = holderName,
            cardNumber = cardNumber,
            expiry = expiry,
            sperxBalance = sperxBalance,
            outWidth = 1048,
            outHeight = 578,
        ).asImageBitmap()
    }
    val backBmp = remember(holderName, cvv, revealCvv) {
        CardBitmapExporter.renderCardBackBitmap(
            context = context,
            holderName = holderName,
            cvv = cvv,
            revealCvv = revealCvv,
            outWidth = 1048,
            outHeight = 578,
        ).asImageBitmap()
    }

    val rotationY by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "smilesleep_card_flip",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1310f / 722f)
            .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFF030F2E), spotColor = Color(0xFF0B47B5))
            .graphicsLayer {
                this.rotationY = rotationY
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFlipToggle,
            )
            .testTag("smilesleep_credit_card_view"),
    ) {
        if (rotationY <= 90f) {
            Image(
                bitmap = frontBmp,
                contentDescription = "Smilesleep Premium Card front",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                bitmap = backBmp,
                contentDescription = "Smilesleep Premium Card back",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.rotationY = 180f },
            )
        }
    }
}

/**
 * Sleek auto-playing, looping, silent, control-less FinTech promo banner
 * previewing the Smilesleep Premium Card at the top of the Card Intro page.
 * Displays a skeleton shimmer first before starting the live animation loop.
 */
@Composable
fun SmilesleepCardPreviewBanner(
    holderName: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var loaded by remember { mutableStateOf(false) }
    var flipped by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(650L)
        loaded = true
        while (true) {
            delay(3600L)
            flipped = !flipped
        }
    }

    val frontBmp = remember(holderName) {
        CardBitmapExporter.renderCardFrontBitmap(
            context = context,
            holderName = holderName.ifBlank { "SMILESLEEP MEMBER" },
            cardNumber = "5490 •••• •••• 8842",
            expiry = "12/30",
            sperxBalance = 500L,
            outWidth = 960,
            outHeight = 529,
        ).asImageBitmap()
    }
    val backBmp = remember(holderName) {
        CardBitmapExporter.renderCardBackBitmap(
            context = context,
            holderName = holderName.ifBlank { "Smilesleep Member" },
            cvv = "•••",
            revealCvv = false,
            outWidth = 960,
            outHeight = 529,
        ).asImageBitmap()
    }

    val transition = rememberInfiniteTransition(label = "card_promo_loop")
    val sheenProgress by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "card_sheen",
    )
    val tiltZ by transition.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "card_tilt",
    )
    val floatY by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "card_float",
    )
    val rotY by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "promo_flip",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(0.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF020617),
                        Color(0xFF061B4A),
                        Color(0xFF020617),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            ShimmerSkeletonBox(
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Soft ambient spotlight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1D4ED8).copy(alpha = 0.34f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            // Floating 3D animated card
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1310f / 722f)
                    .padding(vertical = 8.dp)
                    .graphicsLayer {
                        translationY = floatY * density
                        rotationZ = tiltZ
                        rotationY = rotY
                        cameraDistance = 14f * density
                    }
                    .shadow(22.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                if (rotY <= 90f) {
                    Image(
                        bitmap = frontBmp,
                        contentDescription = "Smilesleep Card live preview",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        bitmap = backBmp,
                        contentDescription = "Smilesleep Card back preview",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f },
                    )
                }
                // Glossy diagonal light sheen sweep
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                                start = Offset(sheenProgress * 900f - 180f, 0f),
                                end = Offset(sheenProgress * 900f + 160f, 520f),
                            ),
                        ),
                )
            }
        }
    }
}
