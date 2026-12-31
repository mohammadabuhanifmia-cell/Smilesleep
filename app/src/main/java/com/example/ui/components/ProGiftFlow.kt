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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.data.AI_CREDIT_CARD_100_URL
import com.example.data.AI_CREDIT_CARD_10_URL
import com.example.data.AI_CREDIT_CARD_50_URL
import com.example.data.ArenaContact
import com.example.data.ArenaDirectoryMember
import com.example.data.ArenaUserProfile
import com.example.data.PRO_GIFT_CARD_IMAGE_URL
import com.example.data.PRO_GIFT_RECEIVE_ANIM_URL
import com.example.data.PRO_GIFT_SENT_ANIM_URL
import com.example.data.ProGift
import com.example.data.SPERX_GIFT_CARD_100_URL
import com.example.data.SPERX_GIFT_CARD_10_URL
import com.example.data.SPERX_GIFT_CARD_50_URL
import com.example.data.SavedPaymentCard
import com.example.data.WalletCard
import com.example.data.aiCreditImageForAmount
import com.example.data.sperxGiftImageForAmount
import com.example.util.SperxPricingHelper
import com.example.util.SubscriptionPricingHelper
import kotlinx.coroutines.delay

enum class GiftFlowStep {
    CATALOG,
    PICK_FRIEND,
    CONFIGURE_SEND,
    PAYMENT,
    PAY_SUCCESS,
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
    sentGifts: List<ProGift> = emptyList(),
    walletCard: WalletCard? = null,
    savedCards: List<SavedPaymentCard> = emptyList(),
    paymentControls: com.example.data.PaymentControlFlags = com.example.data.PaymentControlFlags(),
    isSending: Boolean = false,
    onFindMember: (String, (Result<ArenaUserProfile?>) -> Unit) -> Unit,
    onOpenWallet: () -> Unit = {},
    onDeleteSavedCard: (String) -> Unit = {},
    onPayAndSendGift: (
        recipient: ArenaUserProfile,
        planType: String,
        giftCategory: String,
        giftAmount: Long,
        message: String,
        paymentSelection: GiftPaymentSelection,
        sperxCost: Long,
        paidLabel: String,
        currencyCode: String,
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
    val sperxRate = remember(resolvedCountry) { SperxPricingHelper.rateForCountry(resolvedCountry) }

    var step by remember { mutableStateOf(GiftFlowStep.CATALOG) }
    var isCatalogLoading by remember { mutableStateOf(true) }
    var selectedRecipient by remember(initialRecipient?.userId) { mutableStateOf(initialRecipient) }
    var selectedCategory by remember { mutableStateOf("pro") } // "pro", "ai_credits", "sperx"
    var selectedBundleAmount by remember { mutableStateOf(50L) }
    var selectedQuantity by remember { mutableIntStateOf(1) }
    var selectedPlanIdx by remember { mutableIntStateOf(0) } // 0 = monthly, 1 = lifetime
    var giftMessage by remember { mutableStateOf("") }
    var sentAnimDone by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var showWalletUnlock by remember { mutableStateOf(false) }
    var verifyPhase by remember { mutableStateOf(PaymentVerificationPhase.IDLE) }
    var verifyError by remember { mutableStateOf<String?>(null) }

    val proGiftedUids = remember(sentGifts) {
        sentGifts.filter { it.giftCategory == "pro" }.map { it.recipientUid }.toSet()
    }

    LaunchedEffect(Unit) {
        delay(550L)
        isCatalogLoading = false
    }

    BackHandler {
        when (step) {
            GiftFlowStep.CATALOG -> onDismiss()
            GiftFlowStep.PICK_FRIEND -> step = if (selectedRecipient != null) GiftFlowStep.CONFIGURE_SEND else GiftFlowStep.CATALOG
            GiftFlowStep.CONFIGURE_SEND -> step = GiftFlowStep.CATALOG
            GiftFlowStep.PAYMENT -> step = GiftFlowStep.CONFIGURE_SEND
            GiftFlowStep.PAY_SUCCESS, GiftFlowStep.SENDING_ANIM -> Unit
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
            if (step != GiftFlowStep.PAY_SUCCESS && step != GiftFlowStep.SENDING_ANIM && step != GiftFlowStep.SENT_SUCCESS) {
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
                                    GiftFlowStep.PAYMENT -> step = GiftFlowStep.CONFIGURE_SEND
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
                                    GiftFlowStep.CONFIGURE_SEND -> when (selectedCategory) {
                                        "ai_credits" -> "Gift AI Credits"
                                        "sperx" -> "Gift Sperx"
                                        else -> "Gift Smilesleep Pro"
                                    }
                                    GiftFlowStep.PAYMENT -> "Complete Payment"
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
                                    GiftFlowStep.PAYMENT -> "Choose Smilesleep Card or online payment"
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
                                sperxRate = sperxRate,
                                recipient = selectedRecipient,
                                onSelectGiftPro = {
                                    selectedCategory = "pro"
                                    sendError = null
                                    val blocked = selectedRecipient != null && (selectedRecipient!!.isPro || selectedRecipient!!.userId in proGiftedUids)
                                    step = if (selectedRecipient == null || blocked) {
                                        if (blocked) selectedRecipient = null
                                        GiftFlowStep.PICK_FRIEND
                                    } else {
                                        GiftFlowStep.CONFIGURE_SEND
                                    }
                                },
                                onSelectBundle = { category, amount ->
                                    selectedCategory = category
                                    selectedBundleAmount = amount.coerceIn(1L, 10_000L)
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
                            giftCategory = selectedCategory,
                            proGiftedUids = proGiftedUids,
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
                                    // Unboxed transparent gift card image (no background or clip box)
                                    val heroUrl = when (selectedCategory) {
                                        "ai_credits" -> aiCreditImageForAmount(selectedBundleAmount)
                                        "sperx" -> sperxGiftImageForAmount(selectedBundleAmount)
                                        else -> PRO_GIFT_CARD_IMAGE_URL
                                    }
                                    SubcomposeAsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(heroUrl)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Gift Card Preview",
                                        contentScale = ContentScale.Fit,
                                        loading = {
                                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize())
                                        },
                                        modifier = Modifier.size(92.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = mono.pill,
                                        ) {
                                            Text(
                                                text = when (selectedCategory) {
                                                    "ai_credits" -> "AI CREDITS GIFT"
                                                    "sperx" -> "SPERX GIFT"
                                                    else -> "PRO GIFT CARD"
                                                },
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
                                            text = when (selectedCategory) {
                                                "ai_credits" -> "${SperxPricingHelper.formatSperx(selectedBundleAmount)} AI Credits"
                                                "sperx" -> "${SperxPricingHelper.formatSperx(selectedBundleAmount)} Sperx"
                                                else -> "Smilesleep Pro"
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = mono.ink,
                                        )
                                        Text(
                                            text = when (selectedCategory) {
                                                "ai_credits" -> "Credits are added directly to their account when opened."
                                                "sperx" -> "Added directly to their Smilesleep Card balance when opened."
                                                else -> "100 AI credits, custom themes, widgets & multi-alarms."
                                            },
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
                                        if (recipient != null) {
                                            ArenaAvatar(
                                                displayName = recipient.displayName,
                                                avatarBase64 = recipient.avatarBase64,
                                                isPro = recipient.isPro,
                                                size = 44.dp,
                                            )
                                        } else {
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

                            // Plan or bundle summary selection
                            if (selectedCategory == "pro") {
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
                            } else {
                                val totalGiftAmount = (selectedBundleAmount * selectedQuantity).coerceAtMost(100_000L)
                                val priceStr = SperxPricingHelper.formatTotal(totalGiftAmount, sperxRate)
                                val unitWord = if (selectedCategory == "ai_credits") "AI Credits" else "Sperx"
                                QuantityStepperRow(
                                    quantity = selectedQuantity,
                                    onQuantityChange = { selectedQuantity = it },
                                    unitSummary = "${SperxPricingHelper.formatSperx(selectedBundleAmount)} $unitWord",
                                    totalSummary = "${SperxPricingHelper.formatSperx(totalGiftAmount)} $unitWord",
                                    testTagPrefix = "gift_qty",
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = mono.pill,
                                    border = BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = if (selectedQuantity > 1) {
                                                    "${selectedQuantity}x ${SperxPricingHelper.formatSperx(selectedBundleAmount)} $unitWord"
                                                } else {
                                                    "${SperxPricingHelper.formatSperx(totalGiftAmount)} $unitWord"
                                                },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = mono.ink,
                                            )
                                            Text(
                                                text = "Total: ${SperxPricingHelper.formatSperx(totalGiftAmount)} $unitWord • Cost: ${SperxPricingHelper.formatSperx(totalGiftAmount)} Sperx",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = mono.muted,
                                            )
                                        }
                                        Text(
                                            text = priceStr,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = mono.ink,
                                        )
                                    }
                                }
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

                            val recipientAlreadyPro = selectedCategory == "pro" &&
                                recipient != null &&
                                (recipient.isPro || recipient.userId in proGiftedUids)
                            if (recipientAlreadyPro) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = mono.pill,
                                    border = BorderStroke(1.dp, mono.divider),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ProSvgBadge(height = 16.dp)
                                        Text(
                                            text = "${recipient?.displayName ?: "This user"} is already Pro. Choose AI Credits or Sperx gift instead.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = mono.ink,
                                        )
                                    }
                                }
                            }

                            Button(
                                enabled = recipient != null && !recipientAlreadyPro && !isSending,
                                onClick = {
                                    sendError = null
                                    step = GiftFlowStep.PAYMENT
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
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (recipient != null) "Send Gift" else "Choose a Friend First",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                        }
                    }

                    GiftFlowStep.PAYMENT -> {
                        val target = selectedRecipient
                        val totalGiftAmount = if (selectedCategory == "pro") 0L else (selectedBundleAmount * selectedQuantity).coerceAtMost(100_000L)
                        val planType = when (selectedCategory) {
                            "ai_credits" -> "credits"
                            "sperx" -> "sperx"
                            else -> if (selectedPlanIdx == 1) "lifetime" else "monthly"
                        }
                        val planLabel = when (selectedCategory) {
                            "ai_credits" -> if (selectedQuantity > 1) "${selectedQuantity}x ${SperxPricingHelper.formatSperx(selectedBundleAmount)} AI Credits (${SperxPricingHelper.formatSperx(totalGiftAmount)})" else "${SperxPricingHelper.formatSperx(totalGiftAmount)} AI Credits"
                            "sperx" -> if (selectedQuantity > 1) "${selectedQuantity}x ${SperxPricingHelper.formatSperx(selectedBundleAmount)} Sperx (${SperxPricingHelper.formatSperx(totalGiftAmount)})" else "${SperxPricingHelper.formatSperx(totalGiftAmount)} Sperx"
                            else -> if (selectedPlanIdx == 1) "One-Time Pro (Lifetime)" else "Monthly Pro (30 Days)"
                        }
                        val priceLabel = when (selectedCategory) {
                            "ai_credits", "sperx" -> SperxPricingHelper.formatTotal(totalGiftAmount, sperxRate)
                            else -> if (selectedPlanIdx == 1) pricing.lifetimeShort else pricing.monthlyShort
                        }
                        val sperxCost = when (selectedCategory) {
                            "ai_credits", "sperx" -> totalGiftAmount
                            else -> SperxPricingHelper.giftSperxCost(planType)
                        }
                        val giftAmt = totalGiftAmount
                        val subtitle = when (selectedCategory) {
                            "ai_credits" -> "Smilesleep AI Credits Gift"
                            "sperx" -> "Smilesleep Sperx Gift"
                            else -> "Smilesleep Pro Gift"
                        }
                        if (target != null) {
                            GiftPaymentStepContent(
                                mono = mono,
                                planLabel = planLabel,
                                priceLabel = priceLabel,
                                sperxCost = sperxCost,
                                rate = sperxRate,
                                walletCard = walletCard,
                                savedCards = savedCards,
                                paymentControls = paymentControls,
                                isProcessing = isSending,
                                externalError = sendError,
                                giftTitleSubtitle = subtitle,
                                onOpenWalletSetup = onOpenWallet,
                                onDeleteSavedCard = onDeleteSavedCard,
                                onPayWithSelection = { selection ->
                                    sendError = null
                                    if (selection is GiftPaymentSelection.SmilesleepCard && walletCard != null) {
                                        showWalletUnlock = true
                                    } else {
                                        verifyError = null
                                        verifyPhase = PaymentVerificationPhase.VERIFYING
                                        onPayAndSendGift(
                                            target, planType, selectedCategory, giftAmt, giftMessage, selection,
                                            sperxCost, priceLabel, sperxRate.currencyCode,
                                        ) { ok, msg ->
                                            if (ok) {
                                                verifyPhase = PaymentVerificationPhase.SUCCESS
                                            } else {
                                                verifyError = msg
                                                sendError = msg
                                                verifyPhase = PaymentVerificationPhase.ERROR
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }

                    GiftFlowStep.PAY_SUCCESS -> {
                        LaunchedEffect(Unit) {
                            delay(1300L)
                            sentAnimDone = false
                            step = GiftFlowStep.SENDING_ANIM
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(mono.bg)
                                .padding(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                    modifier = Modifier.size(84.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Payment successful", tint = Color(0xFF16A34A), modifier = Modifier.size(48.dp))
                                    }
                                }
                                Text(
                                    text = "Payment successful",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = "Preparing your gift...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mono.muted,
                                )
                            }
                        }
                    }

                    GiftFlowStep.SENDING_ANIM -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White)
                                .padding(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp),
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
                                        .size(260.dp)
                                        .testTag("gift_sent_anim_box"),
                                )
                                Text(
                                    text = "Sending your gift",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF111111),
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

    if (showWalletUnlock && walletCard != null && selectedRecipient != null) {
        val target = selectedRecipient!!
        val planType = when (selectedCategory) {
            "ai_credits" -> "credits"
            "sperx" -> "sperx"
            else -> if (selectedPlanIdx == 1) "lifetime" else "monthly"
        }
        val totalGiftAmount = if (selectedCategory == "pro") 0L else (selectedBundleAmount * selectedQuantity).coerceAtMost(100_000L)
        val priceLabel = when (selectedCategory) {
            "ai_credits", "sperx" -> SperxPricingHelper.formatTotal(totalGiftAmount, sperxRate)
            else -> if (selectedPlanIdx == 1) pricing.lifetimeShort else pricing.monthlyShort
        }
        val sperxCost = when (selectedCategory) {
            "ai_credits", "sperx" -> totalGiftAmount
            else -> SperxPricingHelper.giftSperxCost(planType)
        }
        val giftAmt = totalGiftAmount
        CardUnlockOverlay(
            walletCard = walletCard,
            title = "Confirm Gift Payment",
            subtitle = "Pay ${SperxPricingHelper.formatSperx(sperxCost)} Sperx from your Smilesleep Card",
            onUnlocked = {
                showWalletUnlock = false
                verifyError = null
                verifyPhase = PaymentVerificationPhase.VERIFYING
                onPayAndSendGift(
                    target, planType, selectedCategory, giftAmt, giftMessage, GiftPaymentSelection.SmilesleepCard,
                    sperxCost, priceLabel, sperxRate.currencyCode,
                ) { ok, msg ->
                    if (ok) {
                        verifyPhase = PaymentVerificationPhase.SUCCESS
                    } else {
                        verifyError = msg
                        sendError = msg
                        verifyPhase = PaymentVerificationPhase.ERROR
                    }
                }
            },
            onCancel = { showWalletUnlock = false },
        )
    }

    PaymentVerificationModal(
        phase = verifyPhase,
        title = "Verifying Payment",
        subtitle = "Checking your payment and preparing your gift...",
        successTitle = "Payment Successful!",
        successSubtitle = "Your gift has been verified and is on its way.",
        errorMessage = verifyError,
        primaryButtonText = "Send Gift Now",
        onDismiss = {
            val wasSuccess = verifyPhase == PaymentVerificationPhase.SUCCESS
            verifyPhase = PaymentVerificationPhase.IDLE
            if (wasSuccess) {
                sentAnimDone = false
                step = GiftFlowStep.SENDING_ANIM
            }
        },
    )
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

private data class GiftBundleCardSpec(
    val amount: Long,
    val title: String,
    val badge: String,
    val imageUrl: String,
)

@Composable
private fun GiftCatalogContent(
    mono: MonoPalette,
    monthlyPriceLabel: String,
    lifetimePriceLabel: String,
    sperxRate: com.example.util.SperxCurrencyRate,
    recipient: ArenaUserProfile?,
    onSelectGiftPro: () -> Unit,
    onSelectBundle: (category: String, amount: Long) -> Unit,
) {
    val context = LocalContext.current
    var customCreditInput by remember { mutableStateOf("") }
    var customSperxInput by remember { mutableStateOf("") }
    val creditBundles = remember {
        listOf(
            GiftBundleCardSpec(10L, "10 AI Credits", "Starter", AI_CREDIT_CARD_10_URL),
            GiftBundleCardSpec(50L, "50 AI Credits", "Popular", AI_CREDIT_CARD_50_URL),
            GiftBundleCardSpec(100L, "100 AI Credits", "Best Value", AI_CREDIT_CARD_100_URL),
        )
    }
    val sperxBundles = remember {
        listOf(
            GiftBundleCardSpec(10L, "10 Sperx", "Starter", SPERX_GIFT_CARD_10_URL),
            GiftBundleCardSpec(50L, "50 Sperx", "Popular", SPERX_GIFT_CARD_50_URL),
            GiftBundleCardSpec(100L, "100 Sperx", "Best Value", SPERX_GIFT_CARD_100_URL),
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (recipient != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = mono.pill,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArenaAvatar(
                        displayName = recipient.displayName,
                        avatarBase64 = recipient.avatarBase64,
                        isPro = recipient.isPro,
                        size = 34.dp,
                    )
                    Column {
                        Text(
                            text = "Gifting to ${recipient.displayName}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        if (recipient.handle.isNotBlank()) {
                            Text(
                                text = "@${recipient.handle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = mono.muted,
                            )
                        }
                    }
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

        // AI Credits Gift Bundle Section
        GiftBundleSectionCard(
            mono = mono,
            title = "AI Credits Gift",
            subtitle = "Send 10, 50, 100, or a custom amount of AI Credits (1 Credit = 1 Sperx).",
            badgeText = "AI BUNDLE",
            bundles = creditBundles,
            sperxRate = sperxRate,
            customValue = customCreditInput,
            onCustomChange = { customCreditInput = it.filter { c -> c.isDigit() }.take(5) },
            customPlaceholder = "Custom credits (e.g. 25)",
            onPickPreset = { amt -> onSelectBundle("ai_credits", amt) },
            onSendCustom = { amt -> onSelectBundle("ai_credits", amt) },
            testTagPrefix = "gift_credits",
        )

        // Sperx Gift Bundle Section
        GiftBundleSectionCard(
            mono = mono,
            title = "Sperx Gift",
            subtitle = "Top up a friend's Smilesleep Credit Card with 10, 50, 100, or custom Sperx.",
            badgeText = "WALLET GIFT",
            bundles = sperxBundles,
            sperxRate = sperxRate,
            customValue = customSperxInput,
            onCustomChange = { customSperxInput = it.filter { c -> c.isDigit() }.take(5) },
            customPlaceholder = "Custom Sperx (e.g. 250)",
            onPickPreset = { amt -> onSelectBundle("sperx", amt) },
            onSendCustom = { amt -> onSelectBundle("sperx", amt) },
            testTagPrefix = "gift_sperx",
        )
    }
}

@Composable
private fun GiftBundleSectionCard(
    mono: MonoPalette,
    title: String,
    subtitle: String,
    badgeText: String,
    bundles: List<GiftBundleCardSpec>,
    sperxRate: com.example.util.SperxCurrencyRate,
    customValue: String,
    onCustomChange: (String) -> Unit,
    customPlaceholder: String,
    onPickPreset: (Long) -> Unit,
    onSendCustom: (Long) -> Unit,
    testTagPrefix: String,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(50), color = mono.pill) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = mono.ink,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "Can gift to Pro too",
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.muted,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(bundles, key = { "${testTagPrefix}_${it.amount}" }) { item ->
                    val priceLabel = SperxPricingHelper.formatTotal(item.amount, sperxRate)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = mono.card,
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPickPreset(item.amount) }
                            .testTag("${testTagPrefix}_card_${item.amount}"),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 10f)
                                    .background(mono.pill),
                            ) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(item.imageUrl)
                                        .crossfade(true)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .build(),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
                                    error = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = mono.ink,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${item.amount} Sperx • $priceLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = customValue,
                    onValueChange = onCustomChange,
                    placeholder = { Text(customPlaceholder, fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_custom_input"),
                )
                val parsed = customValue.toLongOrNull() ?: 0L
                Button(
                    enabled = parsed > 0L,
                    onClick = { onSendCustom(parsed) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                        disabledContainerColor = mono.pill,
                        disabledContentColor = mono.muted,
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("${testTagPrefix}_custom_send_button"),
                ) {
                    Text("Gift", fontWeight = FontWeight.Bold)
                }
            }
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
    giftCategory: String,
    proGiftedUids: Set<String>,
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
                        val hasPro = member.isPro || member.userId in proGiftedUids
                        val blockedForGift = giftCategory == "pro" && hasPro
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (blockedForGift) mono.pill.copy(alpha = 0.7f) else mono.card,
                            border = BorderStroke(1.dp, mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = !blockedForGift) { onSelectFriend(member) }
                                .testTag("gift_friend_item_${member.userId}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ArenaAvatar(
                                    displayName = member.displayName,
                                    avatarBase64 = member.avatarBase64,
                                    isPro = hasPro,
                                    size = 44.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = member.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (blockedForGift) mono.muted else mono.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (hasPro) {
                                            ProSvgBadge(height = 16.dp)
                                        }
                                    }
                                    Text(
                                        text = if (blockedForGift) {
                                            "@${member.handle.ifBlank { "member" }} • Already Pro"
                                        } else {
                                            "@${member.handle.ifBlank { "member" }}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                        maxLines = 1,
                                    )
                                }
                                if (!blockedForGift) {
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
                val hasPro = match.isPro || match.userId in proGiftedUids
                val blockedForGift = giftCategory == "pro" && hasPro
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (blockedForGift) mono.pill else mono.card,
                    border = BorderStroke(1.5.dp, if (blockedForGift) mono.divider else mono.ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(enabled = !blockedForGift) { onSelectFriend(match) }
                        .testTag("gift_found_member_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ArenaAvatar(
                            displayName = match.displayName,
                            avatarBase64 = match.avatarBase64,
                            isPro = hasPro,
                            size = 48.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = match.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (blockedForGift) mono.muted else mono.ink,
                                )
                                if (hasPro) {
                                    ProSvgBadge(height = 16.dp)
                                }
                            }
                            Text(
                                text = if (blockedForGift) "@${match.handle} • Already Pro" else "@${match.handle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                            )
                        }
                        if (!blockedForGift) {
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
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

/**
 * Full-screen Recipient Gift Reveal Flow launched when tapping a "A gift from {sender}" notification.
 * 1) Shows prompt window: "A gift from {senderName}", sender's message, and "Open" button.
 * 2) Plays receive/open animation GIF.
 * 3) Instantly reveals the transparent gift card image (NO surrounding box!),
 *    "You got Pro Plan!", confetti celebration, and automatically activates Pro.
 */
@Composable
fun ProGiftRevealOverlay(
    gift: ProGift,
    senderProfile: ArenaUserProfile? = null,
    onAutoActivatePro: (ProGift) -> Unit = {},
    onOpenCardsInSubscription: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    val resolvedSenderAvatar = gift.senderAvatarBase64?.takeIf { it.isNotBlank() } ?: senderProfile?.avatarBase64
    // 0 = Prompt window, 1 = Playing Open GIF, 2 = Revealed (confetti + auto-activate)
    var stage by remember(gift.id) { mutableIntStateOf(if (gift.isOpened) 2 else 0) }
    var autoActivated by remember(gift.id) { mutableStateOf(gift.isRedeemed) }

    LaunchedEffect(stage, gift.id) {
        if (stage == 2 && !autoActivated && !gift.isRedeemed) {
            autoActivated = true
            onAutoActivatePro(gift)
        }
    }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (stage == 1) Color.White else mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("pro_gift_reveal_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        when (stage) {
            0 -> {
                // Recipient prompt window with sender avatar, message, and "Open" button
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 420.dp)
                        .testTag("gift_prompt_window"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        ArenaAvatar(
                            displayName = gift.senderName,
                            avatarBase64 = resolvedSenderAvatar,
                            isPro = senderProfile?.isPro == true,
                            ringStyleId = senderProfile?.proRingStyle ?: "classic",
                            animStyleId = senderProfile?.proAnimStyle ?: "none",
                            decorationUrl = senderProfile?.avatarDecorationUrl,
                            size = 64.dp,
                        )
                        Text(
                            text = "A gift from ${gift.senderName}",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                            textAlign = TextAlign.Center,
                        )
                        if (gift.message.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = mono.pill,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "“${gift.message}”",
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                    color = mono.ink,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            Text(
                                text = "You received a ${gift.planLabel} gift card!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mono.muted,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Button(
                            onClick = { stage = 1 },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("gift_prompt_open_button"),
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Later", color = mono.muted)
                        }
                    }
                }
            }

            1 -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    OneShotGifPlayer(
                        url = PRO_GIFT_RECEIVE_ANIM_URL,
                        onFinished = { stage = 2 },
                        contentDescription = "Opening gift from ${gift.senderName}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(280.dp)
                            .testTag("gift_receive_anim_box"),
                    )
                    Text(
                        text = "Opening your gift...",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF111111),
                    )
                }
            }

            else -> {
                // Instant transparent unboxed reveal + confetti + auto-activated Pro Plan!
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                        .testTag("gift_reveal_content"),
                ) {
                    // Unboxed transparent gift card right in the middle (NO box/border/clip!)
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(gift.giftImageUrl.ifBlank { PRO_GIFT_CARD_IMAGE_URL })
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(false)
                            .build(),
                        contentDescription = "Smilesleep Pro Gift Card",
                        contentScale = ContentScale.Fit,
                        loading = {
                            ShimmerSkeletonBox(modifier = Modifier.fillMaxSize())
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .aspectRatio(1.35f),
                    )

                    Text(
                        text = when (gift.giftCategory) {
                            "ai_credits" -> "You got ${gift.planLabel}!"
                            "sperx" -> "You got ${gift.planLabel}!"
                            else -> "You got Pro Plan!"
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                        textAlign = TextAlign.Center,
                    )

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF16A34A).copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(16.dp))
                            Text(
                                text = when (gift.giftCategory) {
                                    "ai_credits" -> "${gift.planLabel} added to your account"
                                    "sperx" -> "${gift.planLabel} added to your card balance"
                                    else -> "${gift.planLabel} is now active"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF16A34A),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ArenaAvatar(
                            displayName = gift.senderName,
                            avatarBase64 = resolvedSenderAvatar,
                            isPro = senderProfile?.isPro == true,
                            ringStyleId = senderProfile?.proRingStyle ?: "classic",
                            animStyleId = senderProfile?.proAnimStyle ?: "none",
                            decorationUrl = senderProfile?.avatarDecorationUrl,
                            size = 26.dp,
                        )
                        Text(
                            text = "From ${gift.senderName}" + if (gift.senderHandle.isNotBlank()) " (@${gift.senderHandle})" else "",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = mono.muted,
                        )
                    }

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
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = mono.accentBg,
                            contentColor = mono.accentFg,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("gift_reveal_done_button"),
                    ) {
                        Text(
                            text = when (gift.giftCategory) {
                                "sperx" -> "Collect Sperx"
                                "ai_credits" -> "Collect Credits"
                                else -> "Enjoy Pro!"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (gift.giftCategory == "sperx" || gift.giftCategory == "ai_credits") {
                                onDismiss()
                            } else {
                                onOpenCardsInSubscription()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("gift_reveal_redeem_button"),
                    ) {
                        Text(
                            text = when (gift.giftCategory) {
                                "sperx" -> "Done"
                                "ai_credits" -> "Done"
                                else -> "View Subscription"
                            },
                            color = mono.ink,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                ConfettiOverlay(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
