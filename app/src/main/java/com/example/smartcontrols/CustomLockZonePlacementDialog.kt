package com.example.smartcontrols

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt

/**
 * Full-screen interactive drag-and-resize canvas so users can place their
 * subtle quick-lock zone anywhere on screen (below the status bar) and save it.
 */
@Composable
fun CustomLockZonePlacementDialog(
    initialXFraction: Float,
    initialYFraction: Float,
    initialWidthDp: Int,
    initialHeightDp: Int,
    onDismiss: () -> Unit,
    onSave: (xFraction: Float, yFraction: Float, widthDp: Int, heightDp: Int) -> Unit,
) {
    var xFraction by remember { mutableFloatStateOf(initialXFraction.coerceIn(0f, 1f)) }
    var yFraction by remember { mutableFloatStateOf(initialYFraction.coerceIn(0.06f, 0.96f)) }
    var widthDp by remember { mutableIntStateOf(initialWidthDp.coerceIn(40, 220)) }
    var heightDp by remember { mutableIntStateOf(initialHeightDp.coerceIn(36, 180)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .testTag("custom_zone_placement_dialog"),
        ) {
            val density = LocalDensity.current
            val screenWpx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val screenHpx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val zoneWpx = with(density) { widthDp.dp.toPx() }
            val zoneHpx = with(density) { heightDp.dp.toPx() }

            // Safe vertical region avoids the system status bar area at the very top
            val safeTopPx = with(density) { 44.dp.toPx() }
            val maxLeft = (screenWpx - zoneWpx).coerceAtLeast(0f)
            val maxTop = (screenHpx - zoneHpx).coerceAtLeast(safeTopPx)
            val currentLeft = (xFraction * maxLeft).coerceIn(0f, maxLeft)
            val currentTop = (yFraction * (maxTop - safeTopPx) + safeTopPx).coerceIn(safeTopPx, maxTop)

            // Visual indicator of reserved status bar strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(Color.Red.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Status bar (reserved by Android)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.65f),
                )
            }

            // Faint center guide hairlines
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.10f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(1.dp)
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.10f)),
            )

            // Draggable live preview zone
            Box(
                modifier = Modifier
                    .offset { IntOffset(currentLeft.roundToInt(), currentTop.roundToInt()) }
                    .size(width = widthDp.dp, height = heightDp.dp)
                    .background(Color.White.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                    .border(2.dp, Color.White, RoundedCornerShape(16.dp))
                    .pointerInput(screenWpx, screenHpx, widthDp, heightDp) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val nextLeft = ((xFraction * (screenWpx - zoneWpx).coerceAtLeast(1f)) + dragAmount.x)
                                .coerceIn(0f, (screenWpx - zoneWpx).coerceAtLeast(0f))
                            val spanY = ((screenHpx - zoneHpx) - safeTopPx).coerceAtLeast(1f)
                            val nextTop = ((yFraction * spanY + safeTopPx) + dragAmount.y)
                                .coerceIn(safeTopPx, (screenHpx - zoneHpx).coerceAtLeast(safeTopPx))
                            xFraction = if ((screenWpx - zoneWpx) > 1f) nextLeft / (screenWpx - zoneWpx) else 0.5f
                            yFraction = ((nextTop - safeTopPx) / spanY).coerceIn(0f, 1f)
                        }
                    }
                    .testTag("custom_zone_drag_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = "Drag to place quick-lock zone",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Drag",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    )
                }
            }

            // Bottom floating control card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF141414).copy(alpha = 0.96f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Place Quick-Lock Zone Anywhere",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Drag the white box wherever feels best, then adjust its width and height. Double-tapping that spot will lock your screen.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Width", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            Text("$widthDp dp", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                        }
                        Slider(
                            value = widthDp.toFloat(),
                            onValueChange = { widthDp = it.toInt() },
                            valueRange = 40f..220f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                        )
                    }
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Height", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            Text("$heightDp dp", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                        }
                        Slider(
                            value = heightDp.toFloat(),
                            onValueChange = { heightDp = it.toInt() },
                            valueRange = 36f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cancel", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = { onSave(xFraction, yFraction, widthDp, heightDp) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F0F0F)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("custom_zone_save_button"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Position", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
