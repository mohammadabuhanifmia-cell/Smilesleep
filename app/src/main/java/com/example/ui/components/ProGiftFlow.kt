package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.ArenaContact
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.data.PRO_GIFT_CARD_IMAGE_URL
import com.example.data.PRO_GIFT_RECEIVE_ANIM_URL
import com.example.data.PRO_GIFT_SENT_ANIM_URL
import com.example.data.ProGift
import com.example.util.SubscriptionPricingHelper
import kotlinx.coroutines.delay

enum class GiftFlowStep {
    CATALOG,
    PICK_FRIEND,
    CONFIGURE_SEND,
    SENDING_ANIM,
    SENT_SUCCESS,
}

/**
 * Full-page Gift Store & Sender Flow launched from Chat Arena (+) -> Send Gift
 * or from the Subscription Sheet "Send Pro to a Friend" button.
 */
@Composable
fun ProGiftFlowOverlay(
    initialRecipient: ArenaUserProfile?,
    myUid: String,
    countryCode: String,
    contacts: List<ArenaContact>,
    arenaDirectory: List<ArenaDirectoryMember>,
    isSending: Boolean = false,
    onFindMember: (String, (Result<ArenaUserProfile?>) -> Unit) -> Unit,
    onSendGift: (
        recipient: ArenaUserProfile,
        planType: String,
        message: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    val resolvedCountry = remember(countryCode) {
        countryCode.ifBlank { SubscriptionPricingHelper.detectCountryCode(context) }
    }
    val pricing = remember(resolvedCountry) { SubscriptionPricingHelper.pricingFor(resolvedCountry) }

    var step by remember { mutableStateOf(GiftFlowStep.CATALOG) }
    var isCatalogLoading by remember { mutableStateOf(true) }
    var selectedRecipient by remember(initialRecipient?.userId) { mutableStateOf(initialRecipient) }
    var selectedPlanIdx by remember { mutableIntStateOf(0) } // 0 = monthly, 1 = lifetime
    var giftMessage by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var sentAnimDone by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(550L)
        isCatalogLoading = false
    }

    BackHandler {
        when (step) {
            GiftFlowStep.CATALOG -> onDismiss()
            GiftFlowStep.PICK_FRIEND -> step = if (selectedRecipient != null) GiftFlowStep.CONFIGURE_SEND else GiftFlowStep.CATALOG
            GiftFlowStep.CONFIGURE_SEND -> step = GiftFlowStep.CATALOG
            GiftFlowStep.SENDING_ANIM -> Unit
            GiftFlowStep.SENT_SUCCESS -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("pro_gift_flow_overlay"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            if (step != GiftFlowStep.SENDING_ANIM && step != GiftFlowStep.SENT_SUCCESS) {
                Surface(
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                when (step) {
                                    GiftFlowStep.CATALOG -> onDismiss()
                                    GiftFlowStep.PICK_FRIEND -> step = if (selectedRecipient != null) GiftFlowStep.CONFIGURE_SEND else GiftFlowStep.CATALOG
                                    GiftFlowStep.CONFIGURE_SEND -> step = GiftFlowStep.CATALOG
                                    else -> onDismiss()
                                }
                            },
                            modifier = Modifier.testTag("gift_flow_back_button"),
                        ) {
                            Icon(
                                imageVector = if (step == GiftFlowStep.CATALOG) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = mono.ink,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (step) {
                                    GiftFlowStep.CATALOG -> "Send a Gift"
                                    GiftFlowStep.PICK_FRIEND -> "Find & Choose Friend"
                                    GiftFlowStep.CONFIGURE_SEND -> "Gift Smilesleep Pro"
                                    else -> "Gift"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Text(
                                text = when (step) {
                                    GiftFlowStep.CATALOG -> "Surprise someone with calm nights"
                                    GiftFlowStep.PICK_FRIEND -> "Search by name, @handle, or phone number"
                                    GiftFlowStep.CONFIGURE_SEND -> "Select plan and write a personal note"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "gift_flow_step",
                modifier = Modifier.weight(1f),
            ) { currentStep ->
                when (currentStep) {
                    GiftFlowStep.CATALOG -> {
                        if (isCatalogLoading) {
                            GiftCatalogSkeleton(mono = mono)
                        } else {
                            GiftCatalogContent(
                                mono = mono,
                                monthlyPriceLabel = pricing.monthlyShort,
                                lifetimePriceLabel = pricing.lifetimeShort,
                                recipientName = selectedRecipient?.displayName,
                                onSelectGiftPro = {
                                    sendError = null
                                    step = if (selectedRecipient == null) {
                                        GiftFlowStep.PICK_FRIEND
                                    } else {
                                        GiftFlowStep.CONFIGURE_SEND
                                    }
                                },
                            )
                        }
                    }

                    GiftFlowStep.PICK_FRIEND -> {
                        GiftFriendPickerContent(
                            mono = mono,
                            myUid = myUid,
                            contacts = contacts,
                            arenaDirectory = arenaDirectory,
                            onFindMember = onFindMember,
                            onSelectFriend = { profile ->
                                selectedRecipient = profile
                                step = GiftFlowStep.CONFIGURE_SEND
                            },
                        )
                    }

                    GiftFlowStep.CONFIGURE_SEND -> {
                        val recipient = selectedRecipient
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            // Gift hero preview
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = mono.card,
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    SubcomposeAsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(PRO_GIFT_CARD_IMAGE_URL)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Pro Subscription Gift Card",
                                        contentScale = ContentScale.Crop,
                                        loading = {
                                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize())
                                        },
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(mono.pill),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = mono.pill,
                                        ) {
                                            Text(
                                                text = "PRO GIFT CARD",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.6.sp,
                                                ),
                                                color = mono.ink,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Smilesleep Pro",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = mono.ink,
                                        )
                                        Text(
                                            text = "100 AI credits, custom themes, widgets & multi-alarms.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mono.muted,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }

                            // Friend recipient selector
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Send to friend",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = mono.card,
                                    border = BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { step = GiftFlowStep.PICK_FRIEND }
                                        .testTag("gift_change_recipient_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(mono.pill),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PersonSearch,
                                                contentDescription = null,
                                                tint = mono.ink,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = recipient?.displayName ?: "Choose a friend",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = mono.ink,
                                            )
                                            Text(
                                                text = if (recipient != null) "@${recipient.handle.ifBlank { "member" }}" else "Tap to find by name or phone number",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = mono.muted,
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = mono.pill,
                                        ) {
                                            Text(
                                                text = if (recipient != null) "Change" else "Select",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = mono.ink,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Plan selection
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Choose Pro plan",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                GiftPlanOptionCard(
                                    mono = mono,
                                    title = "Monthly Pro (30 Days)",
                                    subtitle = "100 AI credits + full Pro benefits for 1 month",
                                    priceLabel = pricing.monthlyShort,
                                    selected = selectedPlanIdx == 0,
                                    onClick = { selectedPlanIdx = 0 },
                                    testTag = "gift_plan_monthly",
                                )
                                GiftPlanOptionCard(
                                    mono = mono,
                                    title = "One-Time Pro (Lifetime)",
                                    subtitle = "Permanent Pro unlock + recurring monthly perks",
                                    priceLabel = pricing.lifetimeShort,
                                    selected = selectedPlanIdx == 1,
                                    onClick = { selectedPlanIdx = 1 },
                                    testTag = "gift_plan_lifetime",
                                )
                            }

                            // Personal gift note
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Personal message",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                OutlinedTextField(
                                    value = giftMessage,
                                    onValueChange = { giftMessage = it.take(500) },
                                    placeholder = { Text("Write a warm note shown when they open your gift...") },
                                    minLines = 3,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("gift_message_input"),
                                )
                                Text(
                                    text = "${giftMessage.length}/500",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                    modifier = Modifier.align(Alignment.End),
                                )
                            }

                            if (!sendError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = sendError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            Button(
                                enabled = recipient != null && !isSending,
                                onClick = {
                                    sendError = null
                                    showConfirmDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = mono.accentBg,
                                    contentColor = mono.accentFg,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("gift_send_primary_button"),
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        color = mono.accentFg,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = if (recipient != null) {
                                        "Send Gift to ${recipient.displayName.substringBefore(" ")}"
                                    } else {
                                        "Choose a Friend First"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    GiftFlowStep.SENDING_ANIM -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(mono.bg)
                                .padding(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                // Non-transparent white-bg GIF inside a crisp white rounded box
                                Surface(
                                    shape = RoundedCornerShape(28.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, mono.divider),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(240.dp)
                                        .testTag("gift_sent_anim_box"),
                                ) {
                                    OneShotGifPlayer(
                                        url = PRO_GIFT_SENT_ANIM_URL,
                                        onFinished = {
                                            sentAnimDone = true
                                            step = GiftFlowStep.SENT_SUCCESS
                                        },
                                        contentDescription = "Sending your gift",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(16.dp),
                                    )
                                }
                                Text(
                                    text = "Sending your gift...",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                            }
                        }
                    }

                    GiftFlowStep.SENT_SUCCESS -> {
                        val recName = selectedRecipient?.displayName ?: "your friend"
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(mono.bg)
                                .padding(28.dp)
                                .testTag("gift_sent_success_screen"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                    modifier = Modifier.size(84.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Gift sent",
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(48.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "Your gift was successfully sent to $recName",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 30.sp,
                                    ),
                                    color = mono.ink,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "They'll get a notification to open your Pro gift card right away.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mono.muted,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mono.accentBg,
                                        contentColor = mono.accentFg,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("gift_sent_done_button"),
                                ) {
                                    Text("Done", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDialog && selectedRecipient != null) {
        val target = selectedRecipient!!
        val planType = if (selectedPlanIdx == 1) "lifetime" else "monthly"
        val planLabel = if (selectedPlanIdx == 1) "One-Time Pro (Lifetime)" else "Monthly Pro (30 Days)"
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = mono.card,
            title = {
                Text("Send Pro Gift?", fontWeight = FontWeight.ExtraBold, color = mono.ink)
            },
            text = {
                Text(
                    text = "Are you sure you want to send $planLabel to ${target.displayName} (@${target.handle})?",
                    color = mono.muted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onSendGift(target, planType, giftMessage) { ok, msg ->
                            if (ok) {
                                sentAnimDone = false
                                step = GiftFlowStep.SENDING_ANIM
                            } else {
                                sendError = msg
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                    ),
                    modifier = Modifier.testTag("gift_confirm_send_button"),
                ) {
                    Text("Confirm & Send", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel", color = mono.muted)
                }
            },
        )
    }
}

@Composable
private fun GiftCatalogSkeleton(mono: MonoPalette) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ShimmerSkeletonBox(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp),
        )
        ShimmerSkeletonBox(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShimmerSkeletonBox(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp),
            )
            ShimmerSkeletonBox(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp),
            )
        }
    }
}

@Composable
private fun GiftCatalogContent(
    mono: MonoPalette,
    monthlyPriceLabel: String,
    lifetimePriceLabel: String,
    recipientName: String?,
    onSelectGiftPro: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!recipientName.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = mono.pill,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Gifting to $recipientName",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                }
            }
        }

        // Featured Pro Subscription Gift Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onSelectGiftPro)
                .testTag("gift_catalog_pro_card"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.45f)
                        .background(mono.pill),
                    contentAlignment = Alignment.Center,
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(PRO_GIFT_CARD_IMAGE_URL)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Pro Subscription Gift",
                        contentScale = ContentScale.Crop,
                        loading = {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize())
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = mono.ink,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "FEATURED GIFT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = mono.ink,
                                )
                            }
                        }
                        Text(
                            text = "From $monthlyPriceLabel",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                    }

                    Text(
                        text = "Pro Subscription",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                    Text(
                        text = "Gift Monthly ($monthlyPriceLabel) or Lifetime ($lifetimePriceLabel) Smilesleep Pro with 100 AI credits, themes, widgets, and multi-alarms.",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                        color = mono.muted,
                    )
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = onSelectGiftPro,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = mono.accentBg,
                            contentColor = mono.accentFg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("gift_catalog_gift_pro_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Gift Pro", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = mono.pill,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "More gifts and bundles are coming soon.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = mono.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(14.dp),
            )
        }
    }
}

@Composable
private fun GiftPlanOptionCard(
    mono: MonoPalette,
    title: String,
    subtitle: String,
    priceLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) mono.pill else mono.card,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) mono.ink else mono.divider,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            Text(
                text = priceLabel,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = mono.ink,
            )
        }
    }
}

@Composable
private fun GiftFriendPickerContent(
    mono: MonoPalette,
    myUid: String,
    contacts: List<ArenaContact>,
    arenaDirectory: List<ArenaDirectoryMember>,
    onFindMember: (String, (Result<ArenaUserProfile?>) -> Unit) -> Unit,
    onSelectFriend: (ArenaUserProfile) -> Unit,
) {
    var searchMode by remember { mutableIntStateOf(0) } // 0 = Live Search, 1 = Phone / @Tag
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var foundProfile by remember { mutableStateOf<ArenaUserProfile?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val contactProfiles = remember(contacts, myUid) {
        contacts.filter { it.contactUid != myUid }.map { c ->
            ArenaUserProfile(
                userId = c.contactUid,
                handle = c.handle,
                displayName = c.nickname.ifBlank { c.displayName.ifBlank { "@${c.handle}" } },
                phoneNumber = c.phoneNumber,
                phoneNormalized = c.phoneNumber.filter { it.isDigit() },
                birthDate = "",
                avatarBase64 = c.avatarBase64,
                isPro = c.isPro,
            )
        }
    }

    val filteredDirectory = remember(arenaDirectory, contacts, query, myUid) {
        val q = query.trim().lowercase()
        val combined = buildList {
            addAll(contactProfiles)
            val seen = contactProfiles.map { it.userId }.toSet()
            arenaDirectory
                .filter { it.userId != myUid && it.userId !in seen }
                .forEach { add(it.toArenaProfile()) }
        }
        if (q.isEmpty()) combined else combined.filter {
            it.displayName.lowercase().contains(q) || it.handle.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Friends & List", "Phone / @Tag").forEachIndexed { idx, label ->
                val active = searchMode == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) mono.accentBg else mono.pill,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            searchMode = idx
                            statusMessage = null
                            foundProfile = null
                        }
                        .testTag("gift_picker_mode_$idx"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (active) mono.accentFg else mono.muted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(if (searchMode == 0) "Search name or @username" else "Enter phone number or @handle")
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = mono.muted) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gift_friend_search_input"),
        )

        if (searchMode == 0) {
            if (filteredDirectory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No matching friends found. Try searching by phone number in the next tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredDirectory, key = { it.userId }) { member ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectFriend(member) }
                                .testTag("gift_friend_item_${member.userId}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(mono.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = member.displayName.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = mono.ink,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "@${member.handle.ifBlank { "member" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                        maxLines = 1,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Choose ${member.displayName}",
                                    tint = mono.muted,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Button(
                enabled = query.trim().length >= 3 && !searching,
                onClick = {
                    searching = true
                    statusMessage = null
                    foundProfile = null
                    onFindMember(query.trim()) { res ->
                        searching = false
                        res.onSuccess { prof ->
                            when {
                                prof == null -> statusMessage = "No member found for \"${query.trim()}\"."
                                prof.userId == myUid -> statusMessage = "You cannot send a gift to yourself."
                                else -> foundProfile = prof
                            }
                        }.onFailure { err ->
                            statusMessage = err.message ?: "Lookup failed."
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("gift_lookup_phone_button"),
            ) {
                if (searching) {
                    CircularProgressIndicator(
                        color = mono.accentFg,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text("Find Member", fontWeight = FontWeight.Bold)
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = mono.muted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            foundProfile?.let { match ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mono.card,
                    border = BorderStroke(1.5.dp, mono.ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelectFriend(match) }
                        .testTag("gift_found_member_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(mono.pill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = match.displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = match.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                            Text(
                                text = "@${match.handle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.accentBg,
                        ) {
                            Text(
                                text = "Select",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.accentFg,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

/**
 * Full-screen Recipient Gift Reveal Flow launched when tapping a "A gift from {sender}" notification.
 * 1) Plays receive/open animation inside a crisp white rounded box.
 * 2) Reveals gift image, "You got Pro Subscription", sender name, personal message, and Open Cards button.
 */
@Composable
fun ProGiftRevealOverlay(
    gift: ProGift,
    onOpenCardsInSubscription: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    var showReveal by remember(gift.id) { mutableStateOf(gift.isOpened) }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("pro_gift_reveal_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        if (!showReveal) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.widthIn(max = 420.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(250.dp)
                        .testTag("gift_receive_anim_box"),
                ) {
                    OneShotGifPlayer(
                        url = PRO_GIFT_RECEIVE_ANIM_URL,
                        onFinished = { showReveal = true },
                        contentDescription = "Opening gift from ${gift.senderName}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    )
                }
                Text(
                    text = "A gift from ${gift.senderName}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("gift_reveal_content"),
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(gift.giftImageUrl.ifBlank { PRO_GIFT_CARD_IMAGE_URL })
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(true)
                            .build(),
                        contentDescription = gift.giftName,
                        contentScale = ContentScale.Crop,
                        loading = {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.45f)
                            .clip(RoundedCornerShape(26.dp)),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = mono.pill,
                ) {
                    Text(
                        text = gift.planLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = mono.ink,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Text(
                    text = "You got ${gift.giftName}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "From ${gift.senderName}" + if (gift.senderHandle.isNotBlank()) " (@${gift.senderHandle})" else "",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = mono.muted,
                    textAlign = TextAlign.Center,
                )

                if (gift.message.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = mono.pill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "“${gift.message}”",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                lineHeight = 22.sp,
                            ),
                            color = mono.ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onOpenCardsInSubscription,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("gift_reveal_redeem_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (gift.isRedeemed) "View Subscription" else "Claim in Subscribe Pro",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gift_reveal_close_button"),
                ) {
                    Text("Close", color = mono.ink, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
