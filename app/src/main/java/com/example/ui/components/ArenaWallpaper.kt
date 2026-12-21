package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.ARENA_REACTIONS
import com.example.data.ArenaMessage
import com.example.data.ArenaMessageDeliveryState
import com.example.data.ArenaWallpaperStyle
import com.example.ui.theme.SmileTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm Smilesleep WhatsApp-inspired vector doodle wallpaper.
 * Renders subtle crescents, stars, clouds, headphones, waves, and lanterns across tiles.
 */
@Composable
fun ArenaDoodleWallpaperCanvas(
    wallpaper: ArenaWallpaperStyle,
    modifier: Modifier = Modifier,
) {
    val isNight = SmileTheme.colors.isNight
    val bgColor = Color(if (isNight) wallpaper.darkBgHex else wallpaper.lightBgHex)
    val ink = Color(if (isNight) wallpaper.darkPatternHex else wallpaper.lightPatternHex)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        val tile = 112.dp.toPx()
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val cols = (size.width / tile).toInt() + 2
        val rows = (size.height / tile).toInt() + 2

        for (r in 0..rows) {
            for (c in 0..cols) {
                val ox = c * tile + if (r % 2 == 1) tile * 0.45f else 0f
                val oy = r * tile
                val patternIdx = (r * 5 + c * 3) % 6
                val cx = ox + tile * 0.35f
                val cy = oy + tile * 0.35f

                when (patternIdx) {
                    0 -> {
                        // Crescent Moon + tiny star
                        val radius = 14.dp.toPx()
                        val path = Path().apply {
                            addOval(androidx.compose.ui.geometry.Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                        }
                        drawCircle(color = ink, radius = radius, center = Offset(cx, cy), style = stroke)
                        drawCircle(color = bgColor, radius = radius * 0.8f, center = Offset(cx + radius * 0.45f, cy - radius * 0.25f))
                        drawCircle(color = ink, radius = 2.dp.toPx(), center = Offset(cx + radius * 1.15f, cy - radius * 0.55f))
                        path.reset()
                    }
                    1 -> {
                        // Calm Wave Lines
                        val w = 24.dp.toPx()
                        val wavePath = Path().apply {
                            moveTo(cx - w / 2f, cy)
                            quadraticTo(cx - w / 4f, cy - 8.dp.toPx(), cx, cy)
                            quadraticTo(cx + w / 4f, cy + 8.dp.toPx(), cx + w / 2f, cy)
                            moveTo(cx - w / 2f, cy + 7.dp.toPx())
                            quadraticTo(cx - w / 4f, cy - 1.dp.toPx(), cx, cy + 7.dp.toPx())
                            quadraticTo(cx + w / 4f, cy + 15.dp.toPx(), cx + w / 2f, cy + 7.dp.toPx())
                        }
                        drawPath(wavePath, color = ink, style = stroke)
                    }
                    2 -> {
                        // Music Note / Chime
                        drawCircle(color = ink, radius = 4.5.dp.toPx(), center = Offset(cx - 5.dp.toPx(), cy + 8.dp.toPx()), style = stroke)
                        drawCircle(color = ink, radius = 4.5.dp.toPx(), center = Offset(cx + 8.dp.toPx(), cy + 5.dp.toPx()), style = stroke)
                        val notePath = Path().apply {
                            moveTo(cx - 1.dp.toPx(), cy + 6.dp.toPx())
                            lineTo(cx - 1.dp.toPx(), cy - 10.dp.toPx())
                            lineTo(cx + 12.dp.toPx(), cy - 13.dp.toPx())
                            lineTo(cx + 12.dp.toPx(), cy + 3.dp.toPx())
                        }
                        drawPath(notePath, color = ink, style = stroke)
                    }
                    3 -> {
                        // Cloud Silhouette
                        val cloud = Path().apply {
                            moveTo(cx - 12.dp.toPx(), cy + 6.dp.toPx())
                            lineTo(cx + 12.dp.toPx(), cy + 6.dp.toPx())
                            quadraticTo(cx + 17.dp.toPx(), cy + 6.dp.toPx(), cx + 16.dp.toPx(), cy)
                            quadraticTo(cx + 14.dp.toPx(), cy - 8.dp.toPx(), cx + 5.dp.toPx(), cy - 7.dp.toPx())
                            quadraticTo(cx - 2.dp.toPx(), cy - 15.dp.toPx(), cx - 9.dp.toPx(), cy - 6.dp.toPx())
                            quadraticTo(cx - 17.dp.toPx(), cy - 4.dp.toPx(), cx - 12.dp.toPx(), cy + 6.dp.toPx())
                        }
                        drawPath(cloud, color = ink, style = stroke)
                    }
                    4 -> {
                        // Lantern / Dome
                        drawArc(
                            color = ink,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(cx - 10.dp.toPx(), cy - 10.dp.toPx()),
                            size = Size(20.dp.toPx(), 16.dp.toPx()),
                            style = stroke,
                        )
                        drawRect(
                            color = ink,
                            topLeft = Offset(cx - 9.dp.toPx(), cy - 2.dp.toPx()),
                            size = Size(18.dp.toPx(), 13.dp.toPx()),
                            style = stroke,
                        )
                    }
                    else -> {
                        // 4-point Sparkle Star
                        val arm = 10.dp.toPx()
                        val star = Path().apply {
                            moveTo(cx, cy - arm)
                            lineTo(cx + 3.dp.toPx(), cy - 3.dp.toPx())
                            lineTo(cx + arm, cy)
                            lineTo(cx + 3.dp.toPx(), cy + 3.dp.toPx())
                            lineTo(cx, cy + arm)
                            lineTo(cx - 3.dp.toPx(), cy + 3.dp.toPx())
                            lineTo(cx - arm, cy)
                            lineTo(cx - 3.dp.toPx(), cy - 3.dp.toPx())
                            close()
                        }
                        drawPath(star, color = ink, style = stroke)
                        for (i in 0 until 4) {
                            val a = Math.toRadians(45.0 + i * 90.0)
                            drawCircle(
                                color = ink,
                                radius = 1.6.dp.toPx(),
                                center = Offset(cx + (13.dp.toPx() * cos(a)).toFloat(), cy + (13.dp.toPx() * sin(a)).toFloat()),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArenaMessageStatusTicks(
    state: ArenaMessageDeliveryState,
    tintDefault: Color,
    modifier: Modifier = Modifier,
) {
    val blueReadColor = Color(0xFF1D9BF0)
    when (state) {
        ArenaMessageDeliveryState.PENDING_OFFLINE -> Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = "Queued offline",
            tint = tintDefault,
            modifier = modifier.size(14.dp),
        )
        ArenaMessageDeliveryState.SENT -> Icon(
            imageVector = Icons.Rounded.Done,
            contentDescription = "Sent",
            tint = tintDefault,
            modifier = modifier.size(15.dp),
        )
        ArenaMessageDeliveryState.DELIVERED -> Icon(
            imageVector = Icons.Rounded.DoneAll,
            contentDescription = "Delivered",
            tint = tintDefault,
            modifier = modifier.size(16.dp),
        )
        ArenaMessageDeliveryState.READ -> Icon(
            imageVector = Icons.Rounded.DoneAll,
            contentDescription = "Seen",
            tint = blueReadColor,
            modifier = modifier.size(16.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArenaMessageActionSheet(
    message: ArenaMessage,
    isOwnMessage: Boolean,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = smile.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Emoji reaction bar (WhatsApp-style)
            Surface(
                shape = RoundedCornerShape(50),
                color = smile.mutedPill,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ARENA_REACTIONS.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onReact(emoji)
                                    onDismiss()
                                }
                                .testTag("arena_react_$emoji"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = emoji, fontSize = 22.sp)
                        }
                    }
                }
            }

            if (!message.deletedForEveryone) {
                ActionSheetRow(
                    icon = Icons.AutoMirrored.Rounded.Reply,
                    label = "Reply",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        onReply()
                        onDismiss()
                    },
                )
                ActionSheetRow(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy text",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        onCopy()
                        onDismiss()
                    },
                )
                if (isOwnMessage && message.messageType == "TEXT") {
                    ActionSheetRow(
                        icon = Icons.Rounded.Edit,
                        label = "Edit message",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onEdit()
                            onDismiss()
                        },
                    )
                }
            }

            HorizontalDivider(color = smile.divider)

            ActionSheetRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "Delete for me",
                tint = smile.coralIcon,
                onClick = {
                    onDeleteForMe()
                    onDismiss()
                },
            )

            if (isOwnMessage && !message.deletedForEveryone) {
                ActionSheetRow(
                    icon = Icons.Rounded.DeleteForever,
                    label = "Delete for everyone",
                    tint = smile.coralIcon,
                    onClick = {
                        onDeleteForEveryone()
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun ActionSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
        )
    }
}

@Composable
fun ArenaWallpaperPickerDialog(
    selectedWallpaperId: String,
    isProActive: Boolean,
    onSelectWallpaper: (ArenaWallpaperStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Chat Arena Wallpaper",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Choose a calm doodle background for your conversations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ArenaWallpaperStyle.entries.forEach { style ->
                    val selected = style.id == selectedWallpaperId
                    val locked = style.isProOnly && !isProActive
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) smile.blueSoft else smile.mutedPill,
                        border = BorderStroke(1.2.dp, if (selected) primary else smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectWallpaper(style)
                                onDismiss()
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(if (smile.isNight) style.darkBgHex else style.lightBgHex))
                                    .border(1.5.dp, primary.copy(alpha = 0.4f), CircleShape),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.weight(1f),
                            )
                            if (style.isProOnly) {
                                ArenaProBadgePill(compact = true)
                                Spacer(Modifier.width(6.dp))
                            }
                            if (locked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Pro wallpaper",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}
