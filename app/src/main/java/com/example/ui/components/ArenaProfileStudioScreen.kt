package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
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
 * Full-screen Profile Studio Marketplace.
 * Uses Sperx currency pricing (0 = Free, 1+ = Sperx cost) and shows a live
 * preview modal before equipping or purchasing any collectible.
 */
@Composable
fun ArenaProfileStudioDialog(
    displayName: String,
    handle: String,
    avatarBase64: String?,
    isProActive: Boolean,
    cosmetics: List<ArenaCosmeticItem>,
    cosmeticsLoaded: Boolean,
    ownedCosmeticIds: Set<String> = emptySet(),
    sperxBalance: Long = 0L,
    initialEquipped: ArenaEquippedCosmetics,
    onPurchaseCosmetic: (ArenaCosmeticItem, (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    onOpenSubscription: () -> Unit,
    onApply: (ArenaEquippedCosmetics, (Boolean, String) -> Unit) -> Unit,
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
    var previewItem by remember { mutableStateOf<ArenaCosmeticItem?>(null) }

    var isApplying by remember { mutableStateOf(false) }
    var applyError by remember { mutableStateOf<String?>(null) }
    var verifyPhase by remember { mutableStateOf(PaymentVerificationPhase.IDLE) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var verifySuccessTitle by remember { mutableStateOf("Collectible Unlocked!") }
    var verifySuccessSubtitle by remember { mutableStateOf("Equipped to your preview.") }
    var purchasingItem by remember { mutableStateOf<ArenaCosmeticItem?>(null) }

    val categoryItems = remember(cosmetics, selectedCategory) {
        cosmetics.filter { it.parsedCategory == selectedCategory }
    }
    val activeIdForCat = when (selectedCategory) {
        ArenaCosmeticCategory.NAMEPLATE -> draft.nameplateId
        ArenaCosmeticCategory.PROFILE_DESIGN -> draft.profileDesignId
        ArenaCosmeticCategory.AVATAR_DECORATION -> draft.avatarDecorationId
        ArenaCosmeticCategory.PROFILE_EFFECT -> draft.profileEffectId
    }

    fun equipItem(item: ArenaCosmeticItem) {
        draft = when (item.parsedCategory) {
            ArenaCosmeticCategory.NAMEPLATE -> draft.copy(nameplateId = item.id, nameplateUrl = item.imageUrl)
            ArenaCosmeticCategory.PROFILE_DESIGN -> draft.copy(profileDesignId = item.id, profileDesignUrl = item.imageUrl)
            ArenaCosmeticCategory.AVATAR_DECORATION -> draft.copy(avatarDecorationId = item.id, avatarDecorationUrl = item.imageUrl)
            ArenaCosmeticCategory.PROFILE_EFFECT -> draft.copy(profileEffectId = item.id, profileEffectUrl = item.imageUrl)
        }
    }

    fun unequipCategory(cat: ArenaCosmeticCategory) {
        draft = when (cat) {
            ArenaCosmeticCategory.NAMEPLATE -> draft.copy(nameplateId = null, nameplateUrl = null)
            ArenaCosmeticCategory.PROFILE_DESIGN -> draft.copy(profileDesignId = null, profileDesignUrl = null)
            ArenaCosmeticCategory.AVATAR_DECORATION -> draft.copy(avatarDecorationId = null, avatarDecorationUrl = null)
            ArenaCosmeticCategory.PROFILE_EFFECT -> draft.copy(profileEffectId = null, profileEffectUrl = null)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler {
            if (previewItem != null) {
                previewItem = null
            } else {
                onDismiss()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("arena_profile_studio_fullscreen"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar with live Sperx Balance Pill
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
                            text = "Tap any item to preview before buying",
                            style = MaterialTheme.typography.bodySmall,
                            color = inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = surfaceSubtle,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenSubscription() }
                            .testTag("studio_sperx_balance_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_sperx_coin),
                                contentDescription = "Sperx balance",
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = sperxBalance.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = inkPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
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
                                    .height(178.dp),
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
                                    .height(178.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { unequipCategory(selectedCategory) },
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
                            val isFree = item.sperxPrice <= 0
                            val isOwned = isFree || item.id in ownedCosmeticIds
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
                                    .height(178.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { previewItem = item }
                                    .testTag("studio_item_${item.id}"),
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(114.dp)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF141417), Color(0xFF1F1F24)),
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
                                        // Top-right Sperx Price / Owned / Free Badge
                                        when {
                                            isOwned && !isFree -> {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Color(0xFF0B0B0D).copy(alpha = 0.84f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Check,
                                                            contentDescription = "Owned",
                                                            tint = Color(0xFF4ADE80),
                                                            modifier = Modifier.size(11.dp),
                                                        )
                                                        Text(
                                                            text = "OWNED",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 9.5.sp,
                                                            ),
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                }
                                            }
                                            isFree -> {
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
                                            else -> {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Color(0xFF0B0B0D).copy(alpha = 0.88f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.ic_sperx_coin),
                                                            contentDescription = "Sperx",
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                        Text(
                                                            text = "${item.sperxPrice}",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontSize = 10.5.sp,
                                                            ),
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                        )
                                                    }
                                                }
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
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (!isOwned) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.ic_sperx_coin),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "${item.sperxPrice} Sperx • Preview",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = inkPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.Visibility,
                                                    contentDescription = null,
                                                    tint = if (isSelected) inkPrimary else inkSecondary,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                                Text(
                                                    text = if (isSelected) "Equipped" else "Tap to preview",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSelected) inkPrimary else inkSecondary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!applyError.isNullOrBlank()) {
                        Text(
                            text = applyError!!,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFDC2626),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Button(
                        onClick = {
                            if (isApplying) return@Button
                            applyError = null
                            isApplying = true
                            onApply(draft) { ok, msg ->
                                isApplying = false
                                if (ok) {
                                    onDismiss()
                                } else {
                                    applyError = msg.ifBlank { "Could not save your style. Please try again." }
                                }
                            }
                        },
                        enabled = !isApplying,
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
                        if (isApplying) {
                            CircularProgressIndicator(
                                color = accentFg,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Saving Style…",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        } else {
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

    // Preview-before-Buy Dialog
    previewItem?.let { item ->
        val isFree = item.sperxPrice <= 0
        val isOwned = isFree || item.id in ownedCosmeticIds
        val isEquipped = when (item.parsedCategory) {
            ArenaCosmeticCategory.NAMEPLATE -> draft.nameplateId == item.id
            ArenaCosmeticCategory.PROFILE_DESIGN -> draft.profileDesignId == item.id
            ArenaCosmeticCategory.AVATAR_DECORATION -> draft.avatarDecorationId == item.id
            ArenaCosmeticCategory.PROFILE_EFFECT -> draft.profileEffectId == item.id
        }
        val canAfford = sperxBalance >= item.sperxPrice.toLong()

        val previewNameplate = if (item.parsedCategory == ArenaCosmeticCategory.NAMEPLATE) {
            item.imageUrl
        } else {
            CosmeticMediaSupport.resolveCosmeticSource(draft.nameplateId, draft.nameplateUrl, cosmetics)
        }
        val previewDesign = if (item.parsedCategory == ArenaCosmeticCategory.PROFILE_DESIGN) {
            item.imageUrl
        } else {
            CosmeticMediaSupport.resolveCosmeticSource(draft.profileDesignId, draft.profileDesignUrl, cosmetics)
        }
        val previewDecor = if (item.parsedCategory == ArenaCosmeticCategory.AVATAR_DECORATION) {
            item.imageUrl
        } else {
            CosmeticMediaSupport.resolveCosmeticSource(draft.avatarDecorationId, draft.avatarDecorationUrl, cosmetics)
        }
        val previewEffect = if (item.parsedCategory == ArenaCosmeticCategory.PROFILE_EFFECT) {
            item.imageUrl
        } else {
            CosmeticMediaSupport.resolveCosmeticSource(draft.profileEffectId, draft.profileEffectUrl, cosmetics)
        }

        Dialog(
            onDismissRequest = { previewItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = smile.cardSurface,
                border = BorderStroke(1.dp, smile.divider),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .testTag("studio_preview_dialog"),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.parsedCategory.label} • Live Preview",
                                style = MaterialTheme.typography.bodySmall,
                                color = inkSecondary,
                            )
                        }
                        IconButton(onClick = { previewItem = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                        }
                    }

                    ArenaLayeredProfileHeader(
                        displayName = displayName.ifBlank { "Your Name" },
                        handle = handle.ifBlank { "sleeper" },
                        avatarBase64 = avatarBase64,
                        isPro = isProActive,
                        ringStyleId = "classic",
                        animStyleId = "none",
                        nameplateUrl = previewNameplate,
                        profileDesignUrl = previewDesign,
                        avatarDecorationUrl = previewDecor,
                        profileEffectUrl = previewEffect,
                        avatarSize = 84.dp,
                        badgeNote = "Live Profile Preview",
                    )

                    // Price & Balance Strip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = surfaceSubtle,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (!isFree) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_sperx_coin),
                                        contentDescription = "Sperx price",
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Text(
                                    text = when {
                                        isFree -> "Free Collectible"
                                        isOwned -> "Already Owned"
                                        else -> "${item.sperxPrice} Sperx"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isFree || isOwned) Color(0xFF16A34A) else inkPrimary,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Balance:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = inkSecondary,
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.ic_sperx_coin),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "$sperxBalance",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = inkPrimary,
                                )
                            }
                        }
                    }

                    if (!isOwned && !canAfford) {
                        Text(
                            text = "You need ${item.sperxPrice.toLong() - sperxBalance} more Sperx to unlock this item.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFDC2626),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { previewItem = null },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = {
                                when {
                                    isOwned && isEquipped -> {
                                        unequipCategory(item.parsedCategory)
                                        previewItem = null
                                    }
                                    isOwned -> {
                                        equipItem(item)
                                        previewItem = null
                                    }
                                    !canAfford -> {
                                        previewItem = null
                                        onOpenSubscription()
                                    }
                                    else -> {
                                        purchasingItem = item
                                        verifyError = null
                                        verifySuccessTitle = "Unlocked!"
                                        verifySuccessSubtitle = "${item.title} is now equipped."
                                        verifyPhase = PaymentVerificationPhase.VERIFYING
                                        previewItem = null
                                        onPurchaseCosmetic(item) { ok, msg ->
                                            if (ok) {
                                                equipItem(item)
                                                verifySuccessSubtitle = msg
                                                verifyPhase = PaymentVerificationPhase.SUCCESS
                                            } else {
                                                verifyError = msg
                                                verifyPhase = PaymentVerificationPhase.ERROR
                                            }
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentBg,
                                contentColor = accentFg,
                            ),
                            modifier = Modifier
                                .weight(1.6f)
                                .height(48.dp)
                                .testTag("studio_preview_action_button"),
                        ) {
                            when {
                                isOwned && isEquipped -> {
                                    Text("Unequip", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                isOwned -> {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Equip", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                !canAfford -> {
                                    Text("Top Up Sperx", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                else -> {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_sperx_coin),
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Buy for ${item.sperxPrice} Sperx",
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
        }
    }

    if (verifyPhase != PaymentVerificationPhase.IDLE) {
        PaymentVerificationModal(
            phase = verifyPhase,
            title = "Verifying Purchase",
            subtitle = "Checking Sperx balance and unlocking ${purchasingItem?.title ?: "collectible"}…",
            successTitle = verifySuccessTitle,
            successSubtitle = verifySuccessSubtitle,
            errorMessage = verifyError,
            primaryButtonText = "Awesome",
            onRetry = purchasingItem?.let { retryItem ->
                {
                    verifyError = null
                    verifyPhase = PaymentVerificationPhase.VERIFYING
                    onPurchaseCosmetic(retryItem) { ok, msg ->
                        if (ok) {
                            equipItem(retryItem)
                            verifySuccessSubtitle = msg
                            verifyPhase = PaymentVerificationPhase.SUCCESS
                        } else {
                            verifyError = msg
                            verifyPhase = PaymentVerificationPhase.ERROR
                        }
                    }
                }
            },
            onDismiss = {
                verifyPhase = PaymentVerificationPhase.IDLE
                verifyError = null
            },
        )
    }
}
