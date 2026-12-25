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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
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
fun arenaWallpaperDrawableRes(style: ArenaWallpaperStyle): Int? = when (style) {
    ArenaWallpaperStyle.STARLIGHT_CLOUDS -> com.example.R.drawable.img_wall_starlight
    ArenaWallpaperStyle.FLOATING_LANTERNS -> com.example.R.drawable.img_wall_lanterns
    ArenaWallpaperStyle.AURORA_PINES -> com.example.R.drawable.img_wall_aurora
    else -> null
}

@Composable
fun ArenaDoodleWallpaperCanvas(
    wallpaper: ArenaWallpaperStyle,
    modifier: Modifier = Modifier,
) {
    val isNight = SmileTheme.colors.isNight
    val bgColor = Color(if (isNight) wallpaper.darkBgHex else wallpaper.lightBgHex)
    val ink = Color(if (isNight) wallpaper.darkPatternHex else wallpaper.lightPatternHex)
    val drawableRes = arenaWallpaperDrawableRes(wallpaper)

    if (drawableRes != null) {
        Box(modifier = modifier.fillMaxSize()) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = drawableRes),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft readability tint so chat bubbles always stay crisp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isNight) Color.Black.copy(alpha = 0.28f)
                        else Color.White.copy(alpha = if (wallpaper == ArenaWallpaperStyle.STARLIGHT_CLOUDS) 0.22f else 0.14f),
                    ),
            )
        }
        return
    }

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
    onDownloadMedia: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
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
                if (onDownloadMedia != null &&
                    (message.messageType == "IMAGE" || message.messageType == "FILE") &&
                    (!message.mediaBase64.isNullOrBlank() || !message.mediaUrl.isNullOrBlank())
                ) {
                    ActionSheetRow(
                        icon = Icons.Rounded.Download,
                        label = if (message.messageType == "IMAGE") "Save image" else "Save file",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onDownloadMedia()
                            onDismiss()
                        },
                    )
                }
                if (message.text.isNotBlank()) {
                    ActionSheetRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Copy text",
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onCopy()
                            onDismiss()
                        },
                    )
                }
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

            if (!isOwnMessage && onReport != null) {
                ActionSheetRow(
                    icon = Icons.Rounded.Flag,
                    label = "Report message",
                    tint = smile.coralIcon,
                    onClick = {
                        onReport()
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
                    text = "Pick an illustrated or calm doodle backdrop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                ) {
                    items(ArenaWallpaperStyle.entries.size) { idx ->
                        val style = ArenaWallpaperStyle.entries[idx]
                        val selected = style.id == selectedWallpaperId
                        val locked = style.isProOnly && !isProActive
                        val artRes = arenaWallpaperDrawableRes(style)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) smile.blueSoft else smile.mutedPill,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else smile.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectWallpaper(style)
                                    onDismiss()
                                }
                                .testTag("wallpaper_option_${style.id}"),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (artRes != null) {
                                    androidx.compose.foundation.Image(
                                        painter = androidx.compose.ui.res.painterResource(id = artRes),
                                        contentDescription = style.label,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(if (smile.isNight) style.darkBgHex else style.lightBgHex)),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                                listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.64f)),
                                            ),
                                        ),
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (style.isProOnly) primary else smile.successIcon,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        if (locked) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                        }
                                        Text(
                                            text = if (style.isProOnly) "PRO" else "FREE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                if (selected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = primary,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(7.dp)
                                            .size(22.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(9.dp),
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                    )
                                }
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
