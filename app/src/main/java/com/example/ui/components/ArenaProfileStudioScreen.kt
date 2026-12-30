package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ArenaCosmeticCategory
import com.example.data.ArenaCosmeticItem
import com.example.ui.theme.SmileTheme

data class ArenaEquippedCosmetics(
    val nameplateId: String? = null,
    val nameplateUrl: String? = null,
    val profileDesignId: String? = null,
    val profileDesignUrl: String? = null,
    val avatarDecorationId: String? = null,
    val avatarDecorationUrl: String? = null,
    val profileEffectId: String? = null,
    val profileEffectUrl: String? = null,
)

/**
 * Full-screen Discord-inspired Marketplace Profile Studio.
 * Smooth shimmer loading, live combined layered preview, 4 categories, FREE & PRO badges.
 */
@Composable
fun ArenaProfileStudioDialog(
    displayName: String,
    handle: String,
    avatarBase64: String?,
    isProActive: Boolean,
    cosmetics: List<ArenaCosmeticItem>,
    cosmeticsLoaded: Boolean,
    initialEquipped: ArenaEquippedCosmetics,
    onOpenSubscription: () -> Unit,
    onApply: (ArenaEquippedCosmetics) -> Unit,
    onDismiss: () -> Unit,
) {
    val smile = SmileTheme.colors
    val inkPrimary = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val inkSecondary = if (smile.isNight) Color(0xFFA3A3A3) else Color(0xFF606060)
    val surfaceSubtle = if (smile.isNight) Color(0xFF1F1F1F) else Color(0xFFF4F4F5)
    val accentBg = if (smile.isNight) Color.White else Color(0xFF0F0F0F)
    val accentFg = if (smile.isNight) Color(0xFF0F0F0F) else Color.White
    var selectedCategory by remember { mutableStateOf(ArenaCosmeticCategory.AVATAR_DECORATION) }
    var draft by remember(initialEquipped) { mutableStateOf(initialEquipped) }

    val categoryItems = remember(cosmetics, selectedCategory) {
        cosmetics.filter { it.parsedCategory == selectedCategory }
    }
    val activeIdForCat = when (selectedCategory) {
        ArenaCosmeticCategory.NAMEPLATE -> draft.nameplateId
        ArenaCosmeticCategory.PROFILE_DESIGN -> draft.profileDesignId
        ArenaCosmeticCategory.AVATAR_DECORATION -> draft.avatarDecorationId
        ArenaCosmeticCategory.PROFILE_EFFECT -> draft.profileEffectId
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler { onDismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("arena_profile_studio_fullscreen"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close Studio",
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Profile Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = surfaceSubtle,
                                border = BorderStroke(0.6.dp, smile.divider),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "Shop",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = inkPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Mix & match animated APNG, WebP & GIF collectibles",
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!isProActive) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentBg,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenSubscription() },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = "Get Pro",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accentFg,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Live Layered Preview Banner
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    ArenaLayeredProfileHeader(
                        displayName = displayName.ifBlank { "Your Name" },
                        handle = handle.ifBlank { "sleeper" },
                        avatarBase64 = avatarBase64,
                        isPro = isProActive,
                        ringStyleId = "classic",
                        animStyleId = "none",
                        nameplateUrl = CosmeticMediaSupport.resolveCosmeticSource(draft.nameplateId, draft.nameplateUrl, cosmetics),
                        profileDesignUrl = CosmeticMediaSupport.resolveCosmeticSource(draft.profileDesignId, draft.profileDesignUrl, cosmetics),
                        avatarDecorationUrl = CosmeticMediaSupport.resolveCosmeticSource(draft.avatarDecorationId, draft.avatarDecorationUrl, cosmetics),
                        profileEffectUrl = CosmeticMediaSupport.resolveCosmeticSource(draft.profileEffectId, draft.profileEffectUrl, cosmetics),
                        avatarSize = 78.dp,
                        badgeNote = "Previewing ${selectedCategory.label}",
                    )
                }

                // Category Chips Row
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ArenaCosmeticCategory.entries) { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) accentBg else surfaceSubtle,
                            border = BorderStroke(1.dp, if (selected) accentBg else smile.divider),
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedCategory = cat }
                                .testTag("studio_cat_${cat.id}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) accentFg else inkSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Marketplace Grid with Shimmer Skeleton Loading
                if (!cosmeticsLoaded) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(6) {
                            ShimmerSkeletonBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp),
                                shape = RoundedCornerShape(20.dp),
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Unequip / None card
                        item(key = "none_${selectedCategory.id}") {
                            val isSelected = activeIdForCat.isNullOrBlank()
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) surfaceSubtle else smile.cardSurface,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) inkPrimary else smile.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        draft = when (selectedCategory) {
                                            ArenaCosmeticCategory.NAMEPLATE -> draft.copy(nameplateId = null, nameplateUrl = null)
                                            ArenaCosmeticCategory.PROFILE_DESIGN -> draft.copy(profileDesignId = null, profileDesignUrl = null)
                                            ArenaCosmeticCategory.AVATAR_DECORATION -> draft.copy(avatarDecorationId = null, avatarDecorationUrl = null)
                                            ArenaCosmeticCategory.PROFILE_EFFECT -> draft.copy(profileEffectId = null, profileEffectUrl = null)
                                        }
                                    },
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) accentBg else surfaceSubtle),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.Close,
                                            contentDescription = "None",
                                            tint = if (isSelected) accentFg else inkSecondary,
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "None / Clear",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Default look",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        items(categoryItems, key = { it.id }) { item ->
                            val isSelected = activeIdForCat == item.id
                            val locked = item.isProOnly && !isProActive
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) surfaceSubtle else smile.cardSurface,
                                border = BorderStroke(
                                    width = if (isSelected) 2.2.dp else 1.dp,
                                    color = if (isSelected) inkPrimary else smile.divider,
                                ),
                                shadowElevation = if (isSelected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        if (locked) {
                                            onOpenSubscription()
                                        } else {
                                            draft = when (selectedCategory) {
                                                ArenaCosmeticCategory.NAMEPLATE -> draft.copy(nameplateId = item.id, nameplateUrl = item.imageUrl)
                                                ArenaCosmeticCategory.PROFILE_DESIGN -> draft.copy(profileDesignId = item.id, profileDesignUrl = item.imageUrl)
                                                ArenaCosmeticCategory.AVATAR_DECORATION -> draft.copy(avatarDecorationId = item.id, avatarDecorationUrl = item.imageUrl)
                                                ArenaCosmeticCategory.PROFILE_EFFECT -> draft.copy(profileEffectId = item.id, profileEffectUrl = item.imageUrl)
                                            }
                                        }
                                    }
                                    .testTag("studio_item_${item.id}"),
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(114.dp)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF0E1B33), Color(0xFF1A2B4C)),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AnimatedCosmeticImage(
                                            source = item.imageUrl,
                                            contentDescription = item.title,
                                            contentScale = if (selectedCategory == ArenaCosmeticCategory.AVATAR_DECORATION) {
                                                ContentScale.Fit
                                            } else {
                                                ContentScale.Crop
                                            },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(if (selectedCategory == ArenaCosmeticCategory.AVATAR_DECORATION) 10.dp else 0.dp),
                                        )
                                        // Badge top-right
                                        if (item.isProOnly) {
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp),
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
                                                                .size(10.dp),
                                                        )
                                                    }
                                                }
                                                ProSvgBadge(height = 17.dp)
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFF16A34A),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp),
                                            ) {
                                                Text(
                                                    text = "FREE",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 9.5.sp,
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Surface(
                                                shape = CircleShape,
                                                color = accentBg,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                                    .size(24.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Rounded.Check, contentDescription = "Equipped", tint = accentFg, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = when {
                                                isSelected -> "Equipped"
                                                locked -> "Requires Pro"
                                                else -> "Tap to equip"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isSelected -> inkPrimary
                                                locked -> inkPrimary
                                                else -> inkSecondary
                                            },
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Bottom Apply Bar
            Surface(
                color = smile.cardSurface,
                shadowElevation = 8.dp,
                border = BorderStroke(0.8.dp, smile.divider),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            onApply(draft)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBg,
                            contentColor = accentFg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("studio_apply_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Apply Selected Style",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
