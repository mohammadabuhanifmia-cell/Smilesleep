package com.example.knowledge

import android.graphics.BitmapFactory
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.claw.WISDOM_HUB_BG_TILE_URL
import com.example.claw.WISDOM_HUB_LIKE_BURST_GIF_URL
import com.example.data.ArenaDirectoryMember
import com.example.ui.components.ArenaAvatar
import com.example.ui.components.ArenaLayeredProfileHeader
import com.example.ui.components.CosmeticMediaSupport
import com.example.ui.components.OneShotGifPlayer
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Seamless repeating background pattern for WisdomHub with a theme-aware readability overlay.
 */
@Composable
fun WisdomHubTiledBackground(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    var tileDrawable by remember { mutableStateOf<BitmapDrawable?>(null) }

    LaunchedEffect(Unit) {
        val cached = CosmeticMediaSupport.fetchRawFile(context, WISDOM_HUB_BG_TILE_URL)
        if (cached != null) {
            val drawable = withContext(Dispatchers.IO) {
                runCatching {
                    val bmp = BitmapFactory.decodeFile(cached.absolutePath) ?: return@runCatching null
                    BitmapDrawable(context.resources, bmp).apply {
                        setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                        isFilterBitmap = true
                    }
                }.getOrNull()
            }
            tileDrawable = drawable
        }
    }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        if (tileDrawable != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    ImageView(ctx).apply {
                        isClickable = false
                        isFocusable = false
                        importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        scaleType = ImageView.ScaleType.FIT_XY
                    }
                },
                update = { view ->
                    if (view.background !== tileDrawable) {
                        view.background = tileDrawable
                    }
                },
            )
            // Soft readability scrim so cards & text pop cleanly in Light and Night themes
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (smile.isNight) {
                            Color(0xFF0A101D).copy(alpha = 0.86f)
                        } else {
                            Color(0xFFF6F9FC).copy(alpha = 0.78f)
                        },
                    ),
            )
        }
    }
}

/**
 * Pure black overlay with smoothly fading/pulsing white "Loading the video..." text.
 */
@Composable
fun WisdomHubVideoLoadingOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "video_loading_fade")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "video_loading_alpha",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(380)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Loading the video...",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp,
                ),
                color = Color.White,
                modifier = Modifier
                    .alpha(pulseAlpha)
                    .testTag("video_loading_overlay_text"),
            )
        }
    }
}

/**
 * Center one-shot Like animated GIF overlay. Plays once when user taps Like.
 */
@Composable
fun WisdomHubLikeBurstOverlay(
    burstKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (burstKey <= 0) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.key(burstKey) {
            OneShotGifPlayer(
                url = WISDOM_HUB_LIKE_BURST_GIF_URL,
                contentDescription = "Like animation",
                contentScale = ContentScale.Fit,
                onFinished = onFinished,
                modifier = Modifier
                    .size(190.dp)
                    .testTag("wisdom_hub_like_burst_gif"),
            )
        }
    }
}

/**
 * Bottom description/info sheet for Shorts (matches clean YouTube Shorts info sheet).
 * Video stays visible behind/above while this sheet slides up from the bottom.
 */
@Composable
fun WisdomHubInfoBottomSheet(
    visible: Boolean,
    item: SharedKnowledgeItem,
    sharerName: String,
    sharerHandle: String,
    sharerAvatar: String?,
    onOpenProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle scrim tap-to-dismiss keeping top video clearly visible
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(260)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)) + fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = smile.cardSurface,
                tonalElevation = 0.dp,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .testTag("wisdom_hub_info_sheet"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(smile.divider),
                    )

                    // Title + Close X
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("wisdom_hub_info_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close info sheet",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    // Clean sharer avatar ONLY (no effects) + name
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenProfile)
                            .padding(end = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ArenaAvatar(
                            displayName = sharerName,
                            avatarBase64 = sharerAvatar,
                            isPro = false,
                            ringStyleId = "classic",
                            animStyleId = "none",
                            decorationUrl = null,
                            size = 34.dp,
                        )
                        Column {
                            Text(
                                text = sharerName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (sharerHandle.isNotBlank()) {
                                Text(
                                    text = "@$sharerHandle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // 3-column Stats Row (Likes | Views | Date)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WisdomStatColumn(
                            value = formatCompactCount(item.loveCount.toLong()),
                            label = "Likes",
                            modifier = Modifier.weight(1f),
                        )
                        WisdomStatColumn(
                            value = formatCompactCount(item.uniqueViewCount),
                            label = "Views",
                            modifier = Modifier.weight(1f),
                        )
                        WisdomStatColumn(
                            value = formatMonthDayLabel(item.createdAtMs),
                            label = formatYearLabel(item.createdAtMs),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    HorizontalDivider(color = smile.divider.copy(alpha = 0.7f))

                    // Clean Description / Valuable Note section (no harsh blue box)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = smile.mutedPill.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "What I found valuable",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = primary.copy(alpha = 0.12f),
                                ) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp,
                                        ),
                                        color = primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = item.valuableNote,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Text(
                        text = "Embedded from YouTube • Original creator retains full ownership.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WisdomStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * Full customized Arena Profile Bottom Sheet shown when tapping a sharer's avatar/profile.
 * Displays ALL effects: Profile Design, Profile Effect, Avatar Decoration, Pro Ring/Anim, Nameplate.
 */
@Composable
fun WisdomHubProfileBottomSheet(
    visible: Boolean,
    item: SharedKnowledgeItem,
    liveMember: ArenaDirectoryMember?,
    currentUid: String?,
    isFollowing: Boolean,
    followCounts: Pair<Int, Int>?,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val isSelf = currentUid != null && currentUid == item.authorUid

    val sharerName = liveMember?.displayName?.ifBlank { item.authorName } ?: item.authorName
    val sharerHandle = liveMember?.handle?.ifBlank { item.authorHandle } ?: item.authorHandle
    val sharerAvatar = liveMember?.avatarBase64 ?: item.authorAvatarBase64
    val sharerIsPro = liveMember?.isPro ?: item.authorIsPro
    val sharerDecoration = liveMember?.avatarDecorationUrl ?: item.authorAvatarDecorationUrl
    val sharerNameplate = liveMember?.nameplateUrl ?: item.authorNameplateUrl
    val sharerDesign = liveMember?.profileDesignUrl
    val sharerEffect = liveMember?.profileEffectUrl
    val sharerBio = liveMember?.bio.orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(260)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)) + fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = smile.cardSurface,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .testTag("wisdom_hub_profile_sheet"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(smile.divider),
                    )

                    // Full Discord-style layered customized Arena Profile Header WITH ALL EFFECTS
                    Box(modifier = Modifier.fillMaxWidth()) {
                        ArenaLayeredProfileHeader(
                            displayName = sharerName,
                            handle = sharerHandle.ifBlank { "member" },
                            avatarBase64 = sharerAvatar,
                            isPro = sharerIsPro,
                            ringStyleId = item.authorProRingStyle,
                            animStyleId = item.authorProAnimStyle,
                            nameplateUrl = sharerNameplate,
                            profileDesignUrl = sharerDesign,
                            avatarDecorationUrl = sharerDecoration,
                            profileEffectUrl = sharerEffect,
                            avatarSize = 78.dp,
                            badgeNote = if (liveMember != null && liveMember.level > 0) {
                                "Level ${liveMember.level} • ${liveMember.streakDays}d streak"
                            } else {
                                null
                            },
                        )

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.48f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("wisdom_hub_profile_close"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close profile",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    if (sharerBio.isNotBlank()) {
                        Text(
                            text = sharerBio,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                        )
                    }

                    // Follow stats strip
                    if (followCounts != null || liveMember != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = smile.mutedPill.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                WisdomStatColumn(
                                    value = formatCompactCount((followCounts?.first ?: 0).toLong()),
                                    label = "Followers",
                                    modifier = Modifier.weight(1f),
                                )
                                WisdomStatColumn(
                                    value = formatCompactCount((followCounts?.second ?: 0).toLong()),
                                    label = "Following",
                                    modifier = Modifier.weight(1f),
                                )
                                if (liveMember != null) {
                                    WisdomStatColumn(
                                        value = "Lv ${liveMember.level}",
                                        label = "${liveMember.streakDays}d streak",
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // Follow / Following CTA Button (syncs with Chat Arena follows!)
                    if (!isSelf) {
                        if (isFollowing) {
                            OutlinedButton(
                                onClick = onToggleFollow,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.2.dp, primary),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("wisdom_hub_profile_follow_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Following", color = primary, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onToggleFollow,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = primary),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("wisdom_hub_profile_follow_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Follow $sharerName", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}
