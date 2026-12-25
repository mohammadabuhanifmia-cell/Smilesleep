package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Lightweight, zero-lag launch splash screen with calm white copy and no heavy progress bar.
 * Tap anywhere to enter immediately.
 */
@Composable
fun SplashLoadingScreen(
    onFinished: () -> Unit,
) {
    LaunchedEffect(Unit) {
        delay(950L)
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
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
                .padding(bottom = 72.dp),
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
                text = "Take a calm breath. Your peaceful space is ready.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                ),
                color = Color.White.copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .size(144.dp),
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
