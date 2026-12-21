package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ArenaProAnimStyle
import com.example.data.ArenaProRingStyle
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ArenaProBadgePill(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 1.5.dp else 2.5.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(if (compact) 9.dp else 11.dp),
            )
            Text(
                text = "PRO",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 9.sp else 10.sp,
                    letterSpacing = 0.5.sp,
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun ArenaAvatar(
    displayName: String,
    avatarBase64: String?,
    isPro: Boolean,
    ringStyleId: String,
    animStyleId: String,
    size: Dp = 48.dp,
    decorationUrl: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ringStyle = remember(ringStyleId) { ArenaProRingStyle.byId(ringStyleId) }
    val animStyle = remember(animStyleId, isPro) {
        if (isPro) ArenaProAnimStyle.byId(animStyleId) else ArenaProAnimStyle.NONE
    }
    val ringColors = remember(ringStyle, isPro) {
        if (isPro) ringStyle.colors.map { Color(it) } else listOf(Color(0xFFBBD7F5), Color(0xFF93C5FD))
    }

    val decodedBitmap = remember(avatarBase64) {
        if (avatarBase64.isNullOrBlank()) null else decodeBase64Image(avatarBase64)
    }

    val infinite = rememberInfiniteTransition(label = "arena_avatar_anim")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (animStyle == ArenaProAnimStyle.ORBIT) 3600 else 2200,
                easing = if (animStyle == ArenaProAnimStyle.ORBIT) LinearEasing else FastOutSlowInEasing,
            ),
            repeatMode = if (animStyle == ArenaProAnimStyle.PULSE) RepeatMode.Reverse else RepeatMode.Restart,
        ),
        label = "arena_phase",
    )

    val outerPadding = if (isPro) 4.dp else 2.5.dp
    val ringStroke = if (isPro) 2.8.dp else 1.5.dp
    val scalePulse = if (isPro && animStyle == ArenaProAnimStyle.PULSE) {
        0.97f + (0.06f * animPhase)
    } else {
        1f
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scalePulse
                scaleY = scalePulse
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (this.size.minDimension / 2f) - (ringStroke.toPx() / 2f)
            val sweepColors = if (ringColors.size >= 2) ringColors + ringColors.first() else ringColors
            val brush = Brush.sweepGradient(colors = sweepColors, center = center)

            if (isPro && (animStyle == ArenaProAnimStyle.FLOAT || animStyle == ArenaProAnimStyle.ORBIT)) {
                rotate(degrees = animPhase * 360f, pivot = center) {
                    drawCircle(
                        brush = brush,
                        radius = radius,
                        style = Stroke(width = ringStroke.toPx()),
                    )
                }
            } else {
                drawCircle(
                    brush = brush,
                    radius = radius,
                    style = Stroke(width = ringStroke.toPx()),
                )
            }

            if (isPro && animStyle == ArenaProAnimStyle.ORBIT) {
                val angleRad = Math.toRadians((animPhase * 360.0))
                val cx = center.x + (radius * cos(angleRad)).toFloat()
                val cy = center.y + (radius * sin(angleRad)).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = (ringStroke.toPx() * 1.15f),
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = ringColors.first(),
                    radius = (ringStroke.toPx() * 0.72f),
                    center = Offset(cx, cy),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            ringColors.last().copy(alpha = 0.82f),
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "$displayName avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.36f).sp,
                    ),
                    color = Color.White,
                )
            }
        }

        // Discord-style animated Avatar Decoration overlay (APNG / WebP / GIF / PNG)
        if (!decorationUrl.isNullOrBlank() && decorationUrl.startsWith("https://")) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(decorationUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.24f
                        scaleY = 1.24f
                    },
            )
        }
    }
}

/**
 * Discord-style Nameplate container that layers an animated or static nameplate
 * image behind a user's display name, optional @handle, and PRO badge.
 */
@Composable
fun ArenaNameplateBanner(
    displayName: String,
    nameplateUrl: String?,
    isPro: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    compact: Boolean = false,
) {
    val context = LocalContext.current
    val hasPlate = !nameplateUrl.isNullOrBlank() && nameplateUrl.startsWith("https://")
    if (!hasPlate && compact) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            if (isPro) ArenaProBadgePill(compact = true)
        }
        return
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 10.dp else 14.dp))
            .background(
                if (hasPlate) Color(0xFF101B2E) else Color.Transparent,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (hasPlate) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(nameplateUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.56f),
                                Color.Black.copy(alpha = 0.24f),
                            ),
                        ),
                    ),
            )
        }
        Row(
            modifier = Modifier.padding(
                horizontal = if (hasPlate) (if (compact) 8.dp else 12.dp) else 0.dp,
                vertical = if (hasPlate) (if (compact) 3.dp else 6.dp) else 0.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = displayName,
                    style = if (compact) {
                        MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    },
                    color = if (hasPlate) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasPlate) Color.White.copy(alpha = 0.86f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (isPro) {
                ArenaProBadgePill(compact = compact)
            }
        }
    }
}

/**
 * Full Discord-style layered profile banner card used in Peer Profile Dialog,
 * Profile Setup Live Preview, and Admin Cosmetics Preview.
 * Layer order: Profile Design -> Legibility Scrim -> Animated Profile Effect ->
 * Avatar (Pro Ring + Pro Anim + Avatar Decoration) -> Nameplate -> PRO Badge.
 */
@Composable
fun ArenaLayeredProfileHeader(
    displayName: String,
    handle: String,
    avatarBase64: String?,
    isPro: Boolean,
    ringStyleId: String,
    animStyleId: String,
    nameplateUrl: String?,
    profileDesignUrl: String?,
    avatarDecorationUrl: String?,
    profileEffectUrl: String?,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 76.dp,
    badgeNote: String? = null,
) {
    val context = LocalContext.current
    val hasDesign = !profileDesignUrl.isNullOrBlank() && profileDesignUrl.startsWith("https://")
    val hasEffect = !profileEffectUrl.isNullOrBlank() && profileEffectUrl.startsWith("https://")
    val ringStyle = remember(ringStyleId) { ArenaProRingStyle.byId(ringStyleId) }
    val baseGradient = remember(ringStyle, isPro) {
        if (isPro) {
            Brush.linearGradient(ringStyle.colors.map { Color(it).copy(alpha = 0.82f) } + listOf(Color(0xFF0E1B33)))
        } else {
            Brush.linearGradient(listOf(Color(0xFF147CE5), Color(0xFF1E3A8A), Color(0xFF0F172A)))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(baseGradient),
    ) {
        // Layer 1: Profile Design (banner / animated backdrop)
        if (hasDesign) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(profileDesignUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }

        // Layer 2: Calm contrast scrim so text stays sharp over bright designs
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (hasDesign) 0.30f else 0.14f),
                            Color.Black.copy(alpha = if (hasDesign) 0.68f else 0.42f),
                        ),
                    ),
                ),
        )

        // Layer 3: Profile Effect (animated translucent overlay)
        if (hasEffect) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(profileEffectUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.72f,
                modifier = Modifier.matchParentSize(),
            )
        }

        // Layer 4 & 5: Foreground Avatar + Decoration + Nameplate + Badge
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                ArenaAvatar(
                    displayName = displayName,
                    avatarBase64 = avatarBase64,
                    isPro = isPro,
                    ringStyleId = ringStyleId,
                    animStyleId = animStyleId,
                    size = avatarSize,
                    decorationUrl = avatarDecorationUrl,
                )
            }

            if (!nameplateUrl.isNullOrBlank() && nameplateUrl.startsWith("https://")) {
                ArenaNameplateBanner(
                    displayName = displayName,
                    subtitle = "@$handle",
                    nameplateUrl = nameplateUrl,
                    isPro = isPro,
                    compact = false,
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                        )
                        if (isPro) ArenaProBadgePill()
                    }
                    Text(
                        text = "@$handle",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                    )
                }
            }

            if (!badgeNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.18f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                ) {
                    Text(
                        text = badgeNote,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Interactive zoom/pan/rotate 1:1 Circle Photo Cropper Dialog.
 * Zero-permission when fed by ActivityResultContracts.PickVisualMedia.
 */
@Composable
fun ImageCropperDialog(
    imageUri: Uri,
    onCroppedBase64: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(imageUri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(imageUri) { mutableStateOf<String?>(null) }
    var rotationDeg by remember(imageUri) { mutableIntStateOf(0) }
    var zoom by remember(imageUri) { mutableFloatStateOf(1f) }
    var offsetX by remember(imageUri) { mutableFloatStateOf(0f) }
    var offsetY by remember(imageUri) { mutableFloatStateOf(0f) }
    var boxSizePx by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        loadError = null
        sourceBitmap = withContext(Dispatchers.IO) {
            decodeSampledBitmap(context, imageUri, 1024)
        }
        if (sourceBitmap == null) {
            loadError = "Unable to open selected image."
        }
    }

    val rotatedBitmap = remember(sourceBitmap, rotationDeg) {
        val bmp = sourceBitmap ?: return@remember null
        if (rotationDeg == 0) bmp else rotateBitmap(bmp, rotationDeg.toFloat())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = smile.cardSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("arena_image_cropper_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Crop,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Crop Profile Photo",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close cropper")
                    }
                }

                Text(
                    text = "Drag to center your face inside the circle and use the zoom slider.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0A1220))
                        .onSizeChanged { sz -> boxSizePx = min(sz.width, sz.height) }
                        .pointerInput(rotatedBitmap, zoom) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val limit = (boxSizePx.coerceAtLeast(200) * 0.48f * zoom)
                                offsetX = (offsetX + dragAmount.x).coerceIn(-limit, limit)
                                offsetY = (offsetY + dragAmount.y).coerceIn(-limit, limit)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        loadError != null -> Text(
                            text = loadError!!,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        rotatedBitmap == null -> CircularProgressIndicator(color = Color.White)
                        else -> {
                            Image(
                                bitmap = rotatedBitmap.asImageBitmap(),
                                contentDescription = "Crop preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = offsetX
                                        translationY = offsetY
                                    },
                            )
                            // Dark scrim with clear circular viewport
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
                            ) {
                                drawRect(Color(0x9A000000))
                                val r = (size.minDimension * 0.42f)
                                drawCircle(
                                    color = Color.Transparent,
                                    radius = r,
                                    center = center,
                                    blendMode = BlendMode.Clear,
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = r,
                                    center = center,
                                    style = Stroke(width = 2.5.dp.toPx()),
                                )
                            }
                        }
                    }
                }

                // Zoom + Rotate Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = "Zoom",
                        tint = primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..3f,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { rotationDeg = (rotationDeg + 90) % 360 },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RotateRight,
                            contentDescription = "Rotate photo",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            val bmp = rotatedBitmap ?: return@Button
                            if (saving) return@Button
                            saving = true
                            scope.launch {
                                val encoded = withContext(Dispatchers.Default) {
                                    cropSquareAndEncodeBase64(
                                        bitmap = bmp,
                                        viewPortSidePx = boxSizePx.coerceAtLeast(280),
                                        zoom = zoom,
                                        offsetX = offsetX,
                                        offsetY = offsetY,
                                    )
                                }
                                saving = false
                                onCroppedBase64(encoded)
                            }
                        },
                        enabled = rotatedBitmap != null && !saving,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("arena_crop_apply_button"),
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Use Photo", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

private fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()
}

private fun rotateBitmap(source: Bitmap, angle: Float): Bitmap {
    val matrix = Matrix().apply { postRotate(angle) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun cropSquareAndEncodeBase64(
    bitmap: Bitmap,
    viewPortSidePx: Int,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
): String {
    val bw = bitmap.width.toFloat()
    val bh = bitmap.height.toFloat()
    val side = viewPortSidePx.toFloat().coerceAtLeast(240f)
    // Match ContentScale.Crop scale into a square viewport
    val baseScale = maxOf(side / bw, side / bh) * zoom
    val visibleCircleSizeOnView = side * 0.84f
    val cropWidthOnBitmap = (visibleCircleSizeOnView / baseScale).coerceIn(32f, min(bw, bh))
    val centerX = (bw / 2f) - (offsetX / baseScale)
    val centerY = (bh / 2f) - (offsetY / baseScale)

    val left = (centerX - cropWidthOnBitmap / 2f).coerceIn(0f, (bw - cropWidthOnBitmap).coerceAtLeast(0f))
    val top = (centerY - cropWidthOnBitmap / 2f).coerceIn(0f, (bh - cropWidthOnBitmap).coerceAtLeast(0f))
    val sizeInt = cropWidthOnBitmap.roundToInt().coerceIn(32, min(bitmap.width, bitmap.height))

    val cropped = Bitmap.createBitmap(
        bitmap,
        left.roundToInt().coerceIn(0, bitmap.width - sizeInt),
        top.roundToInt().coerceIn(0, bitmap.height - sizeInt),
        sizeInt,
        sizeInt,
    )
    val scaled = Bitmap.createScaledBitmap(cropped, 280, 280, true)
    val out = ByteArrayOutputStream()
    var quality = 82
    do {
        out.reset()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        quality -= 10
    } while (out.size() > 120_000 && quality >= 35)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
