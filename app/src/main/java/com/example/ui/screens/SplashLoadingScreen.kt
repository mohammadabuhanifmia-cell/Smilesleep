package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AnimatedCosmeticImage
import kotlinx.coroutines.delay

private const val SPLASH_BOTTOM_ANIM_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqhdkIgZ6fHcGxtLuykg1QNnlP4zpwBDAUWqR3"

/**
 * Fast, calm launch splash screen with crisp white text and bottom-centered animation.
 * Tap anywhere to skip immediately.
 */
@Composable
fun SplashLoadingScreen(
    onFinished: () -> Unit,
) {
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val steps = 20
        val stepMs = 55L
        for (i in 1..steps) {
            progress = i.toFloat() / steps.toFloat()
            delay(stepMs)
        }
        delay(80L)
        onFinished()
    }

    val backdropBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF071124),
            Color(0xFF0C1D3A),
            Color(0xFF102A52),
        ),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished,
            ),
    ) {
        // Center crisp white branding
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .padding(bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Smilesleep",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 38.sp,
                    letterSpacing = (-0.5).sp,
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Your calm space for restful nights",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                ),
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth(0.46f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
            )
        }

        // Bottom-middle looping animation
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .size(164.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedCosmeticImage(
                source = SPLASH_BOTTOM_ANIM_URL,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
