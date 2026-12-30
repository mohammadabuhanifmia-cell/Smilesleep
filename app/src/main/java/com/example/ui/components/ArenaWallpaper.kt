package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.AddPhotoAlternate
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
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.data.ARENA_REACTIONS
import com.example.data.ArenaCloudWallpaper
import com.example.data.ArenaMessage
import com.example.data.ArenaMessageDeliveryState
import com.example.data.ArenaWallpaperStyle
import com.example.data.CLOUD_WALLPAPER_PREFIX
import com.example.data.CUSTOM_GALLERY_WALLPAPER_ID
import com.example.ui.theme.SmileTheme
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

fun arenaWallpaperDrawableRes(style: ArenaWallpaperStyle): Int? = when (style) {
    ArenaWallpaperStyle.STARLIGHT_CLOUDS -> com.example.R.drawable.img_wall_starlight
    ArenaWallpaperStyle.FLOATING_LANTERNS -> com.example.R.drawable.img_wall_lanterns
    ArenaWallpaperStyle.AURORA_PINES -> com.example.R.drawable.img_wall_aurora
    else -> null
}

/**
 * Renders the active Chat Arena wallpaper: supports local custom gallery photos,
 * Admin-published cloud portrait wallpapers, built-in illustrated backdrops, and calm doodle tiles.
 */
@Composable
fun ArenaDoodleWallpaperCanvas(
    wallpaper: ArenaWallpaperStyle,
    modifier: Modifier = Modifier,
    wallpaperId: String? = null,
    customWallpaperPath: String = "",
    cloudWallpapers: List<ArenaCloudWallpaper> = emptyList(),
) {
    val isNight = SmileTheme.colors.isNight
    val effectiveId = wallpaperId?.takeIf { it.isNotBlank() } ?: wallpaper.id

    // 1. Custom photo uploaded from user gallery
    if (effectiveId == CUSTOM_GALLERY_WALLPAPER_ID && customWallpaperPath.isNotBlank()) {
        val file = remember(customWallpaperPath) { File(customWallpaperPath) }
        if (file.exists()) {
            Box(modifier = modifier.fillMaxSize()) {
                SubcomposeAsyncImage(
                    model = file,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isNight) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.14f)),
                )
            }
            return
        }
    }

    // 2. Cloud Admin-published wallpaper
    if (effectiveId.startsWith(CLOUD_WALLPAPER_PREFIX)) {
        val cloudId = effectiveId.removePrefix(CLOUD_WALLPAPER_PREFIX)
        val cloud = remember(cloudId, cloudWallpapers) { cloudWallpapers.firstOrNull { it.id == cloudId } }
        if (cloud != null && cloud.imageUrl.isNotBlank()) {
            Box(modifier = modifier.fillMaxSize()) {
                SubcomposeAsyncImage(
                    model = cloud.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) },
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isNight) Color.Black.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.14f)),
                )
            }
            return
        }
    }

    // 3. Built-in illustrated or vector doodle wallpaper
    val bgColor = Color(if (isNight) wallpaper.darkBgHex else wallpaper.lightBgHex)
    val ink = Color(if (isNight) wallpaper.darkPatternHex else wallpaper.lightPatternHex)
    val drawableRes = arenaWallpaperDrawableRes(wallpaper)

    if (drawableRes != null) {
        Box(modifier = modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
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
                        val radius = 14.dp.toPx()
                        drawCircle(color = ink, radius = radius, center = Offset(cx, cy), style = stroke)
                        drawCircle(color = bgColor, radius = radius * 0.8f, center = Offset(cx + radius * 0.45f, cy - radius * 0.25f))
                        drawCircle(color = ink, radius = 2.dp.toPx(), center = Offset(cx + radius * 1.15f, cy - radius * 0.55f))
                    }
                    1 -> {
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
    val blueReadColor = Color(0xFF53BDEB)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaMessageActionSheet(
    message: ArenaMessage,
    isOwnMessage: Boolean,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onForward: (() -> Unit)? = null,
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
                    onClick = { onReply(); onDismiss() },
                )
                if (onForward != null) {
                    ActionSheetRow(
                        icon = Icons.AutoMirrored.Rounded.Forward,
                        label = "Forward",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onForward(); onDismiss() },
                    )
                }
                if (onDownloadMedia != null &&
                    (message.messageType == "IMAGE" || message.messageType == "FILE") &&
                    (!message.mediaBase64.isNullOrBlank() || !message.mediaUrl.isNullOrBlank())
                ) {
                    ActionSheetRow(
                        icon = Icons.Rounded.Download,
                        label = if (message.messageType == "IMAGE") "Save image" else "Save file",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onDownloadMedia(); onDismiss() },
                    )
                }
                if (message.text.isNotBlank()) {
                    ActionSheetRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Copy text",
                        tint = MaterialTheme.colorScheme.onSurface,
                        onClick = { onCopy(); onDismiss() },
                    )
                }
                if (isOwnMessage && (message.messageType == "TEXT" || message.messageType == "IMAGE")) {
                    ActionSheetRow(
                        icon = Icons.Rounded.Edit,
                        label = if (message.messageType == "IMAGE") "Edit caption" else "Edit message",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onEdit(); onDismiss() },
                    )
                }
            }

            HorizontalDivider(color = smile.divider)

            ActionSheetRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "Delete for me",
                tint = smile.coralIcon,
                onClick = { onDeleteForMe(); onDismiss() },
            )

            if (isOwnMessage && !message.deletedForEveryone) {
                ActionSheetRow(
                    icon = Icons.Rounded.DeleteForever,
                    label = "Delete for everyone",
                    tint = smile.coralIcon,
                    onClick = { onDeleteForEveryone(); onDismiss() },
                )
            }

            if (!isOwnMessage && onReport != null) {
                ActionSheetRow(
                    icon = Icons.Rounded.Flag,
                    label = "Report message",
                    tint = smile.coralIcon,
                    onClick = { onReport(); onDismiss() },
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

/**
 * Full-screen store-style Wallpaper Studio with live chat preview, Free/Pro filters,
 * zero-permission Gallery Upload, Admin-published cloud wallpapers, and built-in presets.
 */
@Composable
fun ArenaWallpaperStoreModal(
    selectedWallpaperId: String,
    customWallpaperPath: String,
    cloudWallpapers: List<ArenaCloudWallpaper>,
    isProActive: Boolean,
    onSelectWallpaperId: (String) -> Unit,
    onPickCustomGalleryUri: (Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    var activeFilter by remember { mutableStateOf("All") } // All, Free, Pro

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPickCustomGalleryUri(uri)
        }
    }

    val filteredCloud = remember(cloudWallpapers, activeFilter) {
        when (activeFilter) {
            "Free" -> cloudWallpapers.filter { !it.isProOnly }
            "Pro" -> cloudWallpapers.filter { it.isProOnly }
            else -> cloudWallpapers
        }
    }
    val filteredBuiltIn = remember(activeFilter) {
        when (activeFilter) {
            "Free" -> ArenaWallpaperStyle.entries.filter { !it.isProOnly }
            "Pro" -> ArenaWallpaperStyle.entries.filter { it.isProOnly }
            else -> ArenaWallpaperStyle.entries.toList()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            topBar = {
                Surface(color = smile.cardSurface, tonalElevation = 0.dp, shadowElevation = 1.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close wallpaper store",
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wallpaper Store",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Text(
                                text = "Live preview • Gallery, Cloud & Calm presets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(shape = CircleShape, color = smile.blueSoft, modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            },
        ) { innerPad ->
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPad.calculateTopPadding() + 14.dp,
                    bottom = innerPad.calculateBottomPadding() + 28.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Live Mini Chat Preview Card
                item(span = { GridItemSpan(2) }) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ArenaDoodleWallpaperCanvas(
                                wallpaper = ArenaWallpaperStyle.byId(selectedWallpaperId),
                                wallpaperId = selectedWallpaperId,
                                customWallpaperPath = customWallpaperPath,
                                cloudWallpapers = cloudWallpapers,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.45f),
                                ) {
                                    Text(
                                        text = "Live Chat Preview",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp, 14.dp, 14.dp, 4.dp),
                                        color = if (smile.isNight) Color(0xFF1F2A3E).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.94f),
                                    ) {
                                        Text(
                                            text = "Salam! Sleep peacefully tonight",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = if (smile.isNight) Color.White else Color(0xFF0F172A),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp),
                                            color = primary,
                                        ) {
                                            Text(
                                                text = "Looks so calm!",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Upload From Gallery Card
                item(span = { GridItemSpan(2) }) {
                    val hasCustom = customWallpaperPath.isNotBlank() && File(customWallpaperPath).exists()
                    val customSelected = selectedWallpaperId == CUSTOM_GALLERY_WALLPAPER_ID && hasCustom
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (customSelected) smile.blueSoft else smile.cardSurface,
                        border = BorderStroke(
                            if (customSelected) 2.dp else 1.dp,
                            if (customSelected) primary else smile.divider,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .testTag("wallpaper_upload_gallery_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(smile.blueSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (hasCustom) {
                                    SubcomposeAsyncImage(
                                        model = File(customWallpaperPath),
                                        contentDescription = "Your gallery wallpaper",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = "Upload photo",
                                        tint = primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Upload From Gallery",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = if (hasCustom) "Tap to choose a new photo from your phone" else "Set any favorite photo as your chat background",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (customSelected) primary else smile.mutedPill,
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        if (hasCustom) {
                                            onSelectWallpaperId(CUSTOM_GALLERY_WALLPAPER_ID)
                                        } else {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (customSelected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = when {
                                            customSelected -> "Active"
                                            hasCustom -> "Use"
                                            else -> "Pick"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (customSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter Chips
                item(span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("All", "Free", "Pro").forEach { filter ->
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = {
                                    Text(
                                        text = filter,
                                        fontWeight = if (activeFilter == filter) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                            )
                        }
                    }
                }

                // Admin-Published Featured Wallpapers
                if (filteredCloud.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "Featured Collection",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(filteredCloud, key = { "cloud_${it.id}" }) { wp ->
                        val fullId = "$CLOUD_WALLPAPER_PREFIX${wp.id}"
                        val selected = selectedWallpaperId == fullId
                        val locked = wp.isProOnly && !isProActive
                        WallpaperStoreTile(
                            title = wp.title.ifBlank { "Featured Backdrop" },
                            subtitle = if (wp.isProOnly) "Pro Exclusive" else "Free Cloud",
                            isProOnly = wp.isProOnly,
                            locked = locked,
                            selected = selected,
                            onClick = { onSelectWallpaperId(fullId) },
                            backgroundContent = {
                                SubcomposeAsyncImage(
                                    model = wp.imageUrl,
                                    contentDescription = wp.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    loading = {
                                        ShimmerSkeletonBox(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp))
                                    },
                                )
                            },
                        )
                    }
                }

                // Built-in Calm Presets
                item(span = { GridItemSpan(2) }) {
                    Text(
                        text = "Calm Presets",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                items(filteredBuiltIn, key = { "builtin_${it.id}" }) { style ->
                    val selected = style.id == selectedWallpaperId
                    val locked = style.isProOnly && !isProActive
                    val artRes = arenaWallpaperDrawableRes(style)
                    WallpaperStoreTile(
                        title = style.label,
                        subtitle = style.subtitle,
                        isProOnly = style.isProOnly,
                        locked = locked,
                        selected = selected,
                        onClick = { onSelectWallpaperId(style.id) },
                        backgroundContent = {
                            if (artRes != null) {
                                Image(
                                    painter = painterResource(id = artRes),
                                    contentDescription = style.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(if (smile.isNight) style.darkBgHex else style.lightBgHex)),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperStoreTile(
    title: String,
    subtitle: String,
    isProOnly: Boolean,
    locked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    backgroundContent: @Composable () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) smile.blueSoft else smile.mutedPill,
        border = BorderStroke(if (selected) 2.2.dp else 1.dp, if (selected) primary else smile.divider),
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            backgroundContent()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )
            if (isProOnly) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (locked) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(11.dp),
                            )
                        }
                    }
                    ProSvgBadge(height = 17.dp)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.successIcon,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp),
                ) {
                    Text(
                        text = "FREE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            if (selected) {
                Surface(
                    shape = CircleShape,
                    color = primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(9.dp)
                        .size(26.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Legacy wrapper forwarding straight to the full-screen Wallpaper Store.
 */
@Composable
fun ArenaWallpaperPickerDialog(
    selectedWallpaperId: String,
    isProActive: Boolean,
    onSelectWallpaper: (ArenaWallpaperStyle) -> Unit,
    onDismiss: () -> Unit,
    customWallpaperPath: String = "",
    cloudWallpapers: List<ArenaCloudWallpaper> = emptyList(),
    onSelectWallpaperId: ((String) -> Unit)? = null,
    onPickCustomGalleryUri: ((Uri) -> Unit)? = null,
) {
    ArenaWallpaperStoreModal(
        selectedWallpaperId = selectedWallpaperId,
        customWallpaperPath = customWallpaperPath,
        cloudWallpapers = cloudWallpapers,
        isProActive = isProActive,
        onSelectWallpaperId = { id ->
            if (onSelectWallpaperId != null) {
                onSelectWallpaperId(id)
            } else {
                onSelectWallpaper(ArenaWallpaperStyle.byId(id))
            }
        },
        onPickCustomGalleryUri = { uri -> onPickCustomGalleryUri?.invoke(uri) },
        onDismiss = onDismiss,
    )
}
