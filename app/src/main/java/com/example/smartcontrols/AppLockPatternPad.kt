package com.example.smartcontrols

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import kotlin.math.hypot

/**
 * Interactive 3x3 touch-drawn pattern lock grid.
 * Respects [showPath] so users can hide their drawn trail on setup and lock screens.
 */
@Composable
fun AppLockPatternPad(
    showPath: Boolean,
    hapticSoundEnabled: Boolean,
    isError: Boolean,
    accentColor: Color,
    idleDotColor: Color,
    errorColor: Color = Color(0xFFDC2626),
    modifier: Modifier = Modifier,
    onPatternCompleted: (String) -> Unit,
) {
    val view = LocalView.current
    val selectedNodes = remember { mutableStateListOf<Int>() }
    var currentFinger by remember { mutableStateOf<Offset?>(null) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("app_lock_pattern_pad")
            .pointerInput(hapticSoundEnabled) {
                fun nodeCenter(index: Int): Offset {
                    val col = index % 3
                    val row = index / 3
                    val cellW = size.width / 3f
                    val cellH = size.height / 3f
                    return Offset(cellW * (col + 0.5f), cellH * (row + 0.5f))
                }

                fun hitNode(pos: Offset): Int? {
                    val radius = (minOf(size.width, size.height) / 3f) * 0.40f
                    for (i in 0 until 9) {
                        val c = nodeCenter(i)
                        if (hypot(pos.x - c.x, pos.y - c.y) <= radius) return i
                    }
                    return null
                }

                fun pulseFeedback() {
                    if (!hapticSoundEnabled) return
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                }

                detectDragGestures(
                    onDragStart = { start ->
                        selectedNodes.clear()
                        currentFinger = start
                        hitNode(start)?.let { idx ->
                            selectedNodes.add(idx)
                            pulseFeedback()
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        currentFinger = pos
                        val hit = hitNode(pos)
                        if (hit != null && hit !in selectedNodes) {
                            selectedNodes.add(hit)
                            pulseFeedback()
                        }
                    },
                    onDragEnd = {
                        currentFinger = null
                        if (selectedNodes.isNotEmpty()) {
                            val encoded = selectedNodes.joinToString("-")
                            selectedNodes.clear()
                            onPatternCompleted(encoded)
                        }
                    },
                    onDragCancel = {
                        currentFinger = null
                        selectedNodes.clear()
                    },
                )
            },
    ) {
        val cellW = size.width / 3f
        val cellH = size.height / 3f
        val lineColor = if (isError) errorColor else accentColor

        fun center(index: Int): Offset {
            val col = index % 3
            val row = index / 3
            return Offset(cellW * (col + 0.5f), cellH * (row + 0.5f))
        }

        // Draw connecting path only when visibility is enabled
        if (showPath && selectedNodes.isNotEmpty()) {
            for (i in 0 until selectedNodes.size - 1) {
                drawLine(
                    color = lineColor.copy(alpha = 0.85f),
                    start = center(selectedNodes[i]),
                    end = center(selectedNodes[i + 1]),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round,
                )
            }
            val finger = currentFinger
            if (finger != null) {
                drawLine(
                    color = lineColor.copy(alpha = 0.45f),
                    start = center(selectedNodes.last()),
                    end = finger,
                    strokeWidth = 8f,
                    cap = StrokeCap.Round,
                )
            }
        }

        val dotRadius = minOf(cellW, cellH) * 0.095f
        val ringRadius = minOf(cellW, cellH) * 0.24f

        for (i in 0 until 9) {
            val c = center(i)
            val isSelected = showPath && i in selectedNodes
            if (isSelected) {
                drawCircle(
                    color = lineColor.copy(alpha = 0.16f),
                    radius = ringRadius,
                    center = c,
                )
                drawCircle(
                    color = lineColor,
                    radius = ringRadius,
                    center = c,
                    style = Stroke(width = 4f, join = StrokeJoin.Round),
                )
                drawCircle(
                    color = lineColor,
                    radius = dotRadius * 1.15f,
                    center = c,
                )
            } else {
                drawCircle(
                    color = if (isError) errorColor.copy(alpha = 0.65f) else idleDotColor,
                    radius = dotRadius,
                    center = c,
                )
            }
        }
    }
}
