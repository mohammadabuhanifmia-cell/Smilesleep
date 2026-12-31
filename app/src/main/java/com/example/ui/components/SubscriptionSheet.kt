package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.ads.RewardedAdManager
import com.example.data.ADS_REQUIRED_FOR_PRO_MONTH
import com.example.data.AI_CREDIT_CARD_100_URL
import com.example.data.AI_CREDIT_CARD_10_URL
import com.example.data.AI_CREDIT_CARD_50_URL
import com.example.data.ArenaUserProfile
import com.example.data.CREDIT_PACK_AMOUNT
import com.example.data.CreditTopUpOrder
import com.example.data.PRO_GIFT_CARD_IMAGE_URL
import com.example.data.PRO_MONTHLY_AI_CREDITS
import com.example.data.ProGift
import com.example.data.UserEntitlement
import com.example.data.WalletCard
import com.example.ui.theme.SmileTheme
import com.example.util.CountryPricing
import com.example.util.SperxPricingHelper
import com.example.util.SubscriptionPricingHelper
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionSheet(
    entitlement: UserEntitlement,
    isSignedIn: Boolean,
    isSigningIn: Boolean = false,
    myCreditOrders: List<CreditTopUpOrder> = emptyList(),
    receivedGifts: List<ProGift> = emptyList(),
    senderProfilesByUid: Map<String, ArenaUserProfile> = emptyMap(),
    walletCard: WalletCard? = null,
    paymentControls: com.example.data.PaymentControlFlags = com.example.data.PaymentControlFlags(),
    initialFocusCards: Boolean = false,
    promptReason: String?,
    onSelectCountry: (String) -> Unit,
    onBeforeShowAd: () -> Unit = {},
    onWatchRewardedAdSuccess: () -> Unit,
    onSubmitCreditTopUp: (paymentMethod: String, amountLabel: String, countryCode: String, transactionRef: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onPurchaseCreditsWithWallet: (credits: Long, sperxCost: Long, totalPaidLabel: String, currencyCode: String, onDone: (Boolean, String) -> Unit) -> Unit = { _, _, _, _, done -> done(false, "Unavailable") },
    onOpenWallet: () -> Unit = {},
    onRedeemGiftCard: (gift: ProGift, onDone: (Boolean, String) -> Unit) -> Unit = { _, done -> done(false, "Unavailable") },
    onOpenSendGiftFlow: () -> Unit = {},
    onDowngradeToFree: () -> Unit,
    onOpenIssueReport: () -> Unit,
    onSignInClick: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val smile = SmileTheme.colors
    val mono = rememberMonoPalette()
    val primaryInk = mono.accentBg
    val onPrimaryInk = mono.accentFg
    val coralRibbon = Color(0xFFE85D75)
    val surfaceBg = mono.bg
    val highlightBoxBg = mono.pill
    val scrollState = rememberScrollState()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    // Explicitly closeable ONLY via the Close button (user requirement).
    BackHandler { /* block back gesture dismissal */ }

    val detectedCountry = remember(entitlement.countryCode) {
        entitlement.countryCode.takeIf { it.isNotBlank() }
            ?: SubscriptionPricingHelper.detectCountryCode(context)
    }
    var countryCode by remember(detectedCountry) { mutableStateOf(detectedCountry) }
    val pricing = remember(countryCode) { SubscriptionPricingHelper.pricingFor(countryCode) }

    var isPriceLoading by remember { mutableStateOf(true) }
    var countryDropdownOpen by remember { mutableStateOf(false) }
    var selectedPlanIdx by remember { mutableIntStateOf(0) } // 0 = Monthly, 1 = One-Time
    var buyCreditsStep by remember { mutableStateOf(false) }
    var selectedPaymentMethod by remember(pricing.countryCode) {
        mutableStateOf(pricing.checkoutMethods.firstOrNull() ?: "Credit / Debit Card")
    }
    val redeemableGifts = remember(receivedGifts) { receivedGifts.filter { !it.isRedeemed } }
    var selectedGiftId by remember(redeemableGifts) { mutableStateOf(redeemableGifts.firstOrNull()?.id) }
    var isRedeemingGift by remember { mutableStateOf(false) }
    var cardsExpanded by remember(initialFocusCards) { mutableStateOf(initialFocusCards || redeemableGifts.isNotEmpty()) }
    var isLoadingAd by remember { mutableStateOf(false) }
    var adStatusMessage by remember { mutableStateOf<String?>(null) }
    var showDowngradeWarning by remember { mutableStateOf(false) }
    val rewardedAdState by RewardedAdManager.adState.collectAsStateWithLifecycle()

    val isPro = isSignedIn && entitlement.isProActive()

    // Preload Rewarded Ad ("Pro 1 Month Reward") when not yet subscribed so watching is instant
    LaunchedEffect(isPro) {
        if (!isPro) {
            RewardedAdManager.preloadRewardedAd(context)
        }
    }

    // Loading skeleton shimmer on open or country change
    LaunchedEffect(countryCode) {
        isPriceLoading = true
        delay(450L)
        isPriceLoading = false
    }

    val heroAmountText = if (selectedPlanIdx == 0) pricing.monthlyShort else pricing.lifetimeShort

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(enabled = false) { /* consume outside taps */ },
    ) {
        AnimatedVisibility(
            visible = entered,
            enter = slideInVertically(animationSpec = tween(280), initialOffsetY = { it }),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(surfaceBg)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (buyCreditsStep) {
                    IconButton(onClick = { buyCreditsStep = false }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Pro account",
                            tint = mono.ink,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = when {
                                buyCreditsStep -> "Top Up Your Credits"
                                isPro -> "Your Subscription"
                                else -> "Smilesleep Pro"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        if (isPro) {
                            ProSvgBadge(height = 18.dp)
                        }
                    }
                    Text(
                        text = when {
                            !isSignedIn -> "Guest mode • Sign in to link your plan & credits"
                            isPro -> "${entitlement.planDisplayLabel()} • ${entitlement.aiCredits} AI credits available"
                            else -> "${entitlement.aiCredits} AI credits left • Local currency pricing"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { countryDropdownOpen = true }
                            .testTag("sub_country_picker"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CountryIllustrationBadge(countryCode = pricing.countryCode, size = 20.dp)
                            Text(
                                text = pricing.countryCode,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = countryDropdownOpen,
                        onDismissRequest = { countryDropdownOpen = false },
                    ) {
                        SubscriptionPricingHelper.SUPPORTED_COUNTRIES.forEach { cp ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    CountryIllustrationBadge(countryCode = cp.countryCode, size = 22.dp)
                                },
                                text = { Text("${cp.countryName} (${cp.creditPackShort} / 100 cr)") },
                                onClick = {
                                    countryDropdownOpen = false
                                    countryCode = cp.countryCode
                                    onSelectCountry(cp.countryCode)
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sub_close_button"),
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Close subscription sheet",
                        tint = mono.ink,
                    )
                }
            }

            if (!isSignedIn) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = mono.pill,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Sign in to link your Pro plan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Your Smilesleep Pro subscription, AI credits, and gift cards stay securely tied to your Google account. Local sleep sounds still work in Guest mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryInk,
                                contentColor = onPrimaryInk,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sub_guest_sign_in_button"),
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = onPrimaryInk,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Signing in…", color = onPrimaryInk, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            } else {
                                Text("Sign In with Google", color = onPrimaryInk, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            if (!promptReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = smile.amberSoft,
                    border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = promptReason,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (isPriceLoading) {
                SubscriptionLoadingSkeleton()
            } else if (isPro && buyCreditsStep) {
                // Step 2 (Subscribed Users): Top Up Your Credits horizontal carousel + Smilesleep Card / Online Payment
                CreditTopUpFormContent(
                    pricing = pricing,
                    walletCard = walletCard,
                    paymentControls = paymentControls,
                    isSignedIn = isSignedIn,
                    isSigningIn = isSigningIn,
                    selectedMethod = selectedPaymentMethod,
                    onSelectMethod = { selectedPaymentMethod = it },
                    onSignInClick = onSignInClick,
                    onOpenWallet = onOpenWallet,
                    onPurchaseWithWallet = { credits, sperxCost, totalLabel, currencyCode, onDone ->
                        onPurchaseCreditsWithWallet(credits, sperxCost, totalLabel, currencyCode, onDone)
                    },
                    onSubmitOrder = { method, amountLabel, trxId, onDone ->
                        onSubmitCreditTopUp(method, amountLabel, pricing.countryCode, trxId, onDone)
                    },
                    onBack = { buyCreditsStep = false },
                )
            } else if (isPro) {
                // Subscribed Active View (Does NOT show subscribe plans again!)
                SubscribedActiveView(
                    entitlement = entitlement,
                    pricing = pricing,
                    myCreditOrders = myCreditOrders,
                    redeemableGifts = redeemableGifts,
                    senderProfilesByUid = senderProfilesByUid,
                    onRedeemGiftCard = onRedeemGiftCard,
                    onOpenSendGiftFlow = {
                        onDismiss()
                        onOpenSendGiftFlow()
                    },
                    onOpenBuyCredits = { buyCreditsStep = true },
                    onOpenIssueReport = {
                        onDismiss()
                        onOpenIssueReport()
                    },
                    onRequestDowngrade = { showDowngradeWarning = true },
                )
            } else {
                // Free User View: Regional Pricing Showcase + Cards Gift Redemption + Watch 5 Ads
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ProFeatureBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "$PRO_MONTHLY_AI_CREDITS AI/mo",
                        selected = true,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.Alarm,
                        label = "More Alarms",
                        selected = false,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.Palette,
                        label = "Themes",
                        selected = false,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.Widgets,
                        label = "Widgets",
                        selected = false,
                    )
                }

                // Soft Highlight Price Box
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = highlightBoxBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selectedPlanIdx == 0) primaryInk else mono.card,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedPlanIdx = 0 },
                            ) {
                                Text(
                                    text = "${pricing.monthlyShort} / mo",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selectedPlanIdx == 0) onPrimaryInk else mono.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selectedPlanIdx == 1) primaryInk else mono.card,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedPlanIdx = 1 },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = "${pricing.lifetimeShort} Once",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selectedPlanIdx == 1) onPrimaryInk else mono.ink,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "★",
                                        fontSize = 11.sp,
                                        color = if (selectedPlanIdx == 1) onPrimaryInk else coralRibbon,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = heroAmountText,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = mono.ink,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = "${pricing.countryName} pricing",
                                style = MaterialTheme.typography.labelSmall,
                                color = mono.muted,
                            )
                        }
                    }
                }

                SubscriptionPlanCard(
                    title = "Monthly Pro",
                    subtitle = "100 AI credits/mo (renews every 30 days) • Pro themes, widgets & expanded alarms",
                    priceText = pricing.monthlyShort,
                    ribbonText = pricing.monthlyPromoTag,
                    selected = selectedPlanIdx == 0,
                    ribbonColor = coralRibbon,
                    onClick = { selectedPlanIdx = 0 },
                    modifier = Modifier.testTag("sub_plan_monthly"),
                )

                SubscriptionPlanCard(
                    title = "One-Time Pro",
                    subtitle = "Single pass • 100 fresh AI credits monthly + custom themes & Home widgets",
                    priceText = pricing.lifetimeShort,
                    ribbonText = pricing.lifetimePromoTag,
                    selected = selectedPlanIdx == 1,
                    ribbonColor = coralRibbon,
                    onClick = { selectedPlanIdx = 1 },
                    modifier = Modifier.testTag("sub_plan_lifetime"),
                )

                // Gift Cards Payment Method ("Cards")
                GiftCardsPaymentSection(
                    redeemableGifts = redeemableGifts,
                    senderProfilesByUid = senderProfilesByUid,
                    expanded = cardsExpanded,
                    onToggleExpanded = { cardsExpanded = !cardsExpanded },
                    selectedGiftId = selectedGiftId,
                    onSelectGift = { selectedGiftId = it },
                    isRedeeming = isRedeemingGift,
                    isSignedIn = isSignedIn,
                    onRedeemClick = { gift ->
                        isRedeemingGift = true
                        onRedeemGiftCard(gift) { ok, msg ->
                            isRedeemingGift = false
                            if (!ok) {
                                onStatusMessage(msg)
                            }
                        }
                    },
                )

                // Send Pro to a Friend Entry Point
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenSendGiftFlow()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, mono.divider),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sub_send_pro_gift_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Send Pro to a Friend",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                // Paid checkout is closed so users cannot activate Pro without paying; Cards & Ad-watch stay active!
                Button(
                    onClick = {
                        onStatusMessage("Direct paid checkout is currently closed. Redeem a Gift Card above or watch 5 short ads below!")
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.pill,
                        contentColor = mono.muted,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sub_paid_closed_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Direct Checkout Closed • Use Cards or Ads",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Illustrated Vector Brand Logos ("We Accept")
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Supported Payment Logos (${pricing.countryName})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.muted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        pricing.acceptedBadges.forEach { badge ->
                            PaymentProviderLogoBadge(badge = badge)
                        }
                    }
                }

                HorizontalDivider(color = mono.divider)

                // Active Working Method: Watch 5 Rewarded Ads -> Unlock 1 Month Pro (30 Days)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(mono.pill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OndemandVideo,
                                    contentDescription = null,
                                    tint = mono.ink,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Subscribe Free via 5 Ads (1 Month Pro)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                                Text(
                                    text = "Valid for 30 days • Includes Pro themes, Home widgets, 100 AI credits & multi-alarms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mono.muted,
                                )
                            }
                        }

                        val progress = (entitlement.adsWatched.toFloat() / ADS_REQUIRED_FOR_PRO_MONTH.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = primaryInk,
                            trackColor = mono.pill,
                        )

                        val cooldownLeft = rewardedAdState.cooldownSecondsRemaining
                        val activeNote = when {
                            cooldownLeft > 0 -> "Preparing next ad… ready in ${cooldownLeft}s"
                            adStatusMessage != null -> adStatusMessage
                            rewardedAdState.statusNote != null -> rewardedAdState.statusNote
                            else -> null
                        }
                        val noteIsError = cooldownLeft == 0 && (adStatusMessage != null || rewardedAdState.statusIsError)

                        activeNote?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = if (noteIsError) smile.coralIcon else mono.ink,
                            )
                        }

                        val buttonBusy = isLoadingAd || (rewardedAdState.isLoading && !rewardedAdState.isAdReady && cooldownLeft == 0)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${entitlement.adsWatched} / $ADS_REQUIRED_FOR_PRO_MONTH ads watched",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Button(
                                onClick = {
                                    if (!isSignedIn) {
                                        adStatusMessage = "Please sign in with Google first to save your ad progress and unlock Pro."
                                        return@Button
                                    }
                                    if (activity == null) {
                                        adStatusMessage = "Open from main app screen to watch rewarded video."
                                        return@Button
                                    }
                                    adStatusMessage = null
                                    RewardedAdManager.loadAndShowRewardedAd(
                                        activity = activity,
                                        onLoadingChanged = { isLoadingAd = it },
                                        onBeforeAdShow = onBeforeShowAd,
                                        onRewardEarned = {
                                            adStatusMessage = null
                                            onWatchRewardedAdSuccess()
                                        },
                                        onMessage = { err ->
                                            adStatusMessage = err
                                        },
                                    )
                                },
                                enabled = !buttonBusy && cooldownLeft <= 0 && isSignedIn,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryInk,
                                    contentColor = onPrimaryInk,
                                    disabledContainerColor = mono.pill,
                                    disabledContentColor = mono.muted,
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sub_watch_ad_button"),
                            ) {
                                when {
                                    cooldownLeft > 0 -> {
                                        CircularProgressIndicator(
                                            progress = {
                                                1f - (cooldownLeft.toFloat() / RewardedAdManager.POST_AD_COOLDOWN_SECONDS.toFloat())
                                            },
                                            strokeWidth = 2.dp,
                                            color = mono.ink,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = "Wait ${cooldownLeft}s",
                                            color = mono.muted,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    buttonBusy -> {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = onPrimaryInk,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Loading...", color = onPrimaryInk, maxLines = 1, softWrap = false)
                                    }
                                    else -> {
                                        Text(
                                            text = "Watch Ad (${entitlement.adsWatched}/$ADS_REQUIRED_FOR_PRO_MONTH)",
                                            color = onPrimaryInk,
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
            }
        }
    }

    if (showDowngradeWarning) {
        AlertDialog(
            onDismissRequest = { showDowngradeWarning = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = smile.coralIcon,
                    modifier = Modifier.size(34.dp),
                )
            },
            title = {
                Text(
                    text = "Downgrade to Free Plan?",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "If you downgrade now:\n\n" +
                        "• Your active Smilesleep Pro status ends immediately.\n" +
                        "• Custom Pro color themes revert to Ocean Blue.\n" +
                        "• New alarm creation will be capped at 2 wake-up alarms.\n" +
                        "• Remaining Pro days will be cleared and cannot be restored unless you re-subscribe.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDowngradeWarning = false
                        onDowngradeToFree()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = smile.coralIcon),
                    modifier = Modifier.testTag("confirm_downgrade_button"),
                ) {
                    Text("Yes, Downgrade", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDowngradeWarning = false }) {
                    Text("Keep Pro", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscribedActiveView(
    entitlement: UserEntitlement,
    pricing: CountryPricing,
    myCreditOrders: List<CreditTopUpOrder>,
    redeemableGifts: List<ProGift>,
    senderProfilesByUid: Map<String, ArenaUserProfile> = emptyMap(),
    onRedeemGiftCard: (gift: ProGift, onDone: (Boolean, String) -> Unit) -> Unit,
    onOpenSendGiftFlow: () -> Unit,
    onOpenBuyCredits: () -> Unit,
    onOpenIssueReport: () -> Unit,
    onRequestDowngrade: () -> Unit,
) {
    val smile = SmileTheme.colors
    val mono = rememberMonoPalette()
    var giftsExpanded by remember { mutableStateOf(redeemableGifts.isNotEmpty()) }
    var selectedGiftId by remember(redeemableGifts) { mutableStateOf(redeemableGifts.firstOrNull()?.id) }
    var redeeming by remember { mutableStateOf(false) }

    // Active Subscription Badge Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = mono.pill,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProSubscribedSvgIcon(size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "You're Subscribed to Pro",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = entitlement.planDisplayLabel(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.muted,
                    )
                }
            }

            HorizontalDivider(color = mono.divider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "AI Credits Balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = mono.muted,
                    )
                    Text(
                        text = "${entitlement.aiCredits} Credits",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                ) {
                    Text(
                        text = "Themes • Widgets • Multi-Alarm",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.ink,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    // Gift Cards section for Pro users too (extend plan or open received gift cards)
    if (redeemableGifts.isNotEmpty()) {
        GiftCardsPaymentSection(
            redeemableGifts = redeemableGifts,
            senderProfilesByUid = senderProfilesByUid,
            expanded = giftsExpanded,
            onToggleExpanded = { giftsExpanded = !giftsExpanded },
            selectedGiftId = selectedGiftId,
            onSelectGift = { selectedGiftId = it },
            isRedeeming = redeeming,
            isSignedIn = true,
            onRedeemClick = { gift ->
                redeeming = true
                onRedeemGiftCard(gift) { _, _ -> redeeming = false }
            },
        )
    }

    // Send Pro to a Friend button
    OutlinedButton(
        onClick = onOpenSendGiftFlow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, mono.divider),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("sub_send_pro_gift_button"),
    ) {
        Icon(
            imageVector = Icons.Rounded.CardGiftcard,
            contentDescription = null,
            tint = mono.ink,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text("Send Pro to a Friend", fontWeight = FontWeight.Bold, color = mono.ink)
    }

    // Buy Extra AI Credits (+100 Credits for ৳50 / local currency)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = mono.card,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(mono.pill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = mono.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Need More AI Credits?",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = "Get +$CREDIT_PACK_AMOUNT AI Credits for ${pricing.creditPackShort} (${pricing.countryName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = mono.pill,
                ) {
                    Text(
                        text = pricing.creditPackShort,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = mono.ink,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pricing.acceptedBadges.forEach { badge ->
                    PaymentProviderLogoBadge(badge = badge)
                }
            }

            Button(
                onClick = onOpenBuyCredits,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mono.accentBg,
                    contentColor = mono.accentFg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("buy_credits_button"),
            ) {
                Text(
                    text = "Top Up Your Credits",
                    color = mono.accentFg,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (myCreditOrders.isNotEmpty()) {
                HorizontalDivider(color = smile.divider)
                Text(
                    text = "Your Recent Credit Orders",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                myCreditOrders.take(3).forEach { order ->
                    val statusColors = when (order.status) {
                        "approved" -> smile.successSoft to smile.successIcon
                        "declined" -> smile.coralSoft to smile.coralIcon
                        else -> smile.amberSoft to smile.amberIcon
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = smile.mutedPill.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "+${order.creditsRequested} Credits • ${order.amountLabel} (${order.paymentMethod})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = "TrxID: ${order.transactionRef}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(shape = RoundedCornerShape(50), color = statusColors.first) {
                                Text(
                                    text = order.status.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = statusColors.second,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Small "Have an issue?" Notice Card
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = smile.amberSoft.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, smile.amberIcon.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpenIssueReport() }
            .testTag("sub_have_issue_card"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.ReportProblem,
                contentDescription = null,
                tint = smile.amberIcon,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Have an issue with Pro or credits?",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Tap to send a quick report to our support team.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "Report",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = smile.amberIcon,
            )
        }
    }

    HorizontalDivider(color = smile.divider)

    // Bottom: Downgrade to Free Plan (with extra warning dialog)
    OutlinedButton(
        onClick = onRequestDowngrade,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, smile.coralIcon.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = smile.coralIcon,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("sub_downgrade_button"),
    ) {
        Text(
            text = "Downgrade to Free Plan",
            fontWeight = FontWeight.Bold,
            color = smile.coralIcon,
        )
    }
}

private data class CreditPackOption(
    val credits: Long,
    val title: String,
    val badge: String,
    val imageUrl: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreditTopUpFormContent(
    pricing: CountryPricing,
    walletCard: WalletCard?,
    paymentControls: com.example.data.PaymentControlFlags = com.example.data.PaymentControlFlags(),
    isSignedIn: Boolean,
    isSigningIn: Boolean = false,
    selectedMethod: String,
    onSelectMethod: (String) -> Unit,
    onSignInClick: () -> Unit,
    onOpenWallet: () -> Unit,
    onPurchaseWithWallet: (credits: Long, sperxCost: Long, totalPaidLabel: String, currencyCode: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onSubmitOrder: (paymentMethod: String, amountLabel: String, transactionRef: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val smile = SmileTheme.colors
    val mono = rememberMonoPalette()
    val sperxRate = remember(pricing.countryCode) { SperxPricingHelper.rateForCountry(pricing.countryCode) }
    var verifyPhase by remember { mutableStateOf(PaymentVerificationPhase.IDLE) }
    var verifyError by remember { mutableStateOf<String?>(null) }

    val packs = remember {
        listOf(
            CreditPackOption(10L, "10 AI Credits", "Starter", AI_CREDIT_CARD_10_URL),
            CreditPackOption(50L, "50 AI Credits", "Popular", AI_CREDIT_CARD_50_URL),
            CreditPackOption(100L, "100 AI Credits", "Best Value", AI_CREDIT_CARD_100_URL),
        )
    }

    var selectedPresetCredits by remember { mutableStateOf<Long?>(50L) }
    var customAmountText by remember { mutableStateOf("") }
    var quantity by remember { mutableIntStateOf(1) }
    // 0 = Smilesleep Credit Card, 1 = Online Payment (local methods / cards)
    var checkoutChannel by remember { mutableIntStateOf(0) }
    var walletVerified by remember { mutableStateOf(false) }
    var trxInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val baseCredits = remember(selectedPresetCredits, customAmountText) {
        val custom = customAmountText.filter { it.isDigit() }.toLongOrNull()
        if (custom != null && custom > 0L) custom.coerceAtMost(10_000L) else (selectedPresetCredits ?: 10L)
    }
    val effectiveCredits = (baseCredits * quantity).coerceAtMost(100_000L)
    // 1 AI Credit = 1 Sperx
    val sperxCost = effectiveCredits
    val localTotalLabel = SperxPricingHelper.formatTotal(sperxCost, sperxRate)

    Text(
        text = "Choose an AI Credit Pack",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = mono.ink,
    )

    // Horizontal side-scrollable credit pack cards with skeleton shimmer loading
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(packs, key = { it.credits }) { pack ->
            val isSelected = customAmountText.isBlank() && selectedPresetCredits == pack.credits
            val packPrice = SperxPricingHelper.formatTotal(pack.credits, sperxRate)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = mono.card,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) mono.ink else mono.divider,
                ),
                modifier = Modifier
                    .width(174.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        customAmountText = ""
                        selectedPresetCredits = pack.credits
                        feedback = null
                    }
                    .testTag("credit_pack_${pack.credits}"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .background(mono.pill),
                    ) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(pack.imageUrl)
                                .crossfade(true)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .build(),
                            contentDescription = pack.title,
                            contentScale = ContentScale.Crop,
                            loading = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
                            error = { ShimmerSkeletonBox(modifier = Modifier.fillMaxSize()) },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(mono.ink),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = mono.accentFg,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                        ) {
                            Text(
                                text = pack.badge.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp,
                                ),
                                color = mono.ink,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = pack.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                            maxLines = 1,
                        )
                        Text(
                            text = "${pack.credits} Sperx • $packPrice",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = mono.muted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    OutlinedTextField(
        value = customAmountText,
        onValueChange = { raw ->
            customAmountText = raw.filter { it.isDigit() }.take(5)
            feedback = null
        },
        label = { Text("Or enter custom AI Credits") },
        placeholder = { Text("e.g. 25, 200, 500") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("credit_custom_amount_input"),
    )

    QuantityStepperRow(
        quantity = quantity,
        onQuantityChange = { quantity = it },
        unitSummary = "${SperxPricingHelper.formatSperx(baseCredits)} Credits",
        totalSummary = "${SperxPricingHelper.formatSperx(effectiveCredits)} Credits",
        testTagPrefix = "credit_qty",
        modifier = Modifier.fillMaxWidth(),
    )

    // Summary row: 1 AI Credit = 1 Sperx
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = mono.pill,
        border = BorderStroke(1.dp, mono.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "+${SperxPricingHelper.formatSperx(effectiveCredits)} AI Credits",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = "1 AI Credit = 1 Sperx • ${sperxRate.countryName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${SperxPricingHelper.formatSperx(sperxCost)} Sperx",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = localTotalLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = mono.muted,
                )
            }
        }
    }

    if (!isSignedIn) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Sign in with Google to buy AI credits so they sync safely to your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
                Button(
                    onClick = onSignInClick,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = mono.accentFg,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Signing in…", fontWeight = FontWeight.Bold)
                    } else {
                        Text("Sign In with Google", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    Text(
        text = "Choose Payment Option",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = mono.ink,
    )

    // Two checkout tabs: Smilesleep Credit Card (always on) vs Online Payment (controlled by Admin)
    val externalEnabled = paymentControls.canUseAnyExternalPayment()
    LaunchedEffect(externalEnabled) {
        if (!externalEnabled && checkoutChannel == 1) checkoutChannel = 0
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(0 to "Smilesleep Card", 1 to if (externalEnabled) "Online Payment" else "Online (Off)").forEach { (idx, label) ->
            val enabled = idx == 0 || externalEnabled
            val active = checkoutChannel == idx && enabled
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (active) mono.accentBg else mono.card.copy(alpha = if (enabled) 1f else 0.55f),
                border = BorderStroke(1.dp, if (active) mono.ink else mono.divider),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) {
                        checkoutChannel = idx
                        feedback = null
                    }
                    .testTag(if (idx == 0) "credit_pay_wallet_tab" else "credit_pay_online_tab"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            active -> mono.accentFg
                            enabled -> mono.ink
                            else -> mono.muted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    if (!externalEnabled) {
        Text(
            text = "Online & local payment methods are currently unavailable. Use your Smilesleep Credit Card to complete purchases.",
            style = MaterialTheme.typography.labelSmall,
            color = mono.muted,
        )
    }

    successMessage?.let { okMsg ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF16A34A).copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Success", tint = Color(0xFF16A34A), modifier = Modifier.size(20.dp))
                Text(okMsg, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = mono.ink)
            }
        }
    }

    if (checkoutChannel == 0) {
        SmilesleepCardVerifySection(
            walletCard = walletCard,
            requiredSperx = sperxCost,
            onOpenWallet = onOpenWallet,
            onVerifiedChanged = { walletVerified = it },
        )

        feedback?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = smile.coralIcon,
            )
        }

        val canBuy = walletCard != null && walletVerified && walletCard.sperxBalance >= sperxCost && !busy
        Button(
            onClick = {
                busy = true
                feedback = null
                verifyError = null
                verifyPhase = PaymentVerificationPhase.VERIFYING
                onPurchaseWithWallet(
                    effectiveCredits,
                    sperxCost,
                    "${SperxPricingHelper.formatSperx(sperxCost)} Sperx ($localTotalLabel)",
                    sperxRate.currencyCode,
                ) { ok, msg ->
                    busy = false
                    if (ok) {
                        successMessage = msg
                        verifyPhase = PaymentVerificationPhase.SUCCESS
                    } else {
                        feedback = msg
                        verifyError = msg
                        verifyPhase = PaymentVerificationPhase.ERROR
                    }
                }
            },
            enabled = canBuy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = mono.accentBg,
                contentColor = mono.accentFg,
                disabledContainerColor = mono.pill,
                disabledContentColor = mono.muted,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("credit_confirm_purchase_button"),
        ) {
            if (busy) {
                CircularProgressIndicator(strokeWidth = 2.dp, color = mono.accentFg, modifier = Modifier.size(18.dp))
            } else {
                Text(
                    text = "Confirm Purchase",
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    } else {
        // Strictly country-scoped online/local methods with real icons beside each name INSIDE the row
        val localMethods = remember(sperxRate.countryCode) {
            sperxRate.checkoutMethods.filterNot { it.equals("Smilesleep Credit Card", ignoreCase = true) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            localMethods.forEach { method ->
                val allowed = paymentControls.isMethodAllowed(method)
                val selected = selectedMethod == method && allowed
                val iconUrl = SubscriptionPricingHelper.iconUrlForMethod(method)
                val fallbackId = when {
                    method.contains("bKash", ignoreCase = true) -> "bkash"
                    method.contains("Nagad", ignoreCase = true) -> "nagad"
                    method.contains("Rocket", ignoreCase = true) -> "rocket"
                    method.contains("Google Pay", ignoreCase = true) -> "gpay"
                    method.contains("UPI", ignoreCase = true) -> "upi"
                    method.contains("Easypaisa", ignoreCase = true) -> "easypaisa"
                    method.contains("mada", ignoreCase = true) -> "mada"
                    method.contains("GoPay", ignoreCase = true) -> "gopay"
                    else -> "visa"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) mono.pill else mono.card.copy(alpha = if (allowed) 1f else 0.55f),
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) mono.ink else mono.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = allowed) { onSelectMethod(method) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = { if (allowed) onSelectMethod(method) }, enabled = allowed)
                        Spacer(Modifier.width(4.dp))
                        PaymentMethodIconBadge(
                            url = iconUrl,
                            fallbackBadgeId = fallbackId,
                            size = 28.dp,
                            contentDescription = method,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = method,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (allowed) mono.ink else mono.muted,
                            )
                            if (!allowed) {
                                Text(
                                    text = "Currently unavailable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDC2626),
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = mono.ink,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Enter Payment Transaction ID (TrxID)",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = mono.ink,
        )

        OutlinedTextField(
            value = trxInput,
            onValueChange = { trxInput = it.take(80) },
            label = { Text("Transaction ID / Reference") },
            placeholder = { Text("e.g. BKS8X92A1 or Card Ref") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("credit_trx_input"),
        )

        feedback?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = smile.coralIcon,
            )
        }

        Button(
            onClick = {
                if (trxInput.trim().length < 4) {
                    feedback = "Please enter a valid Transaction ID (at least 4 characters)."
                    return@Button
                }
                busy = true
                feedback = null
                verifyError = null
                verifyPhase = PaymentVerificationPhase.VERIFYING
                onSubmitOrder(selectedMethod, "$effectiveCredits cr • $localTotalLabel", trxInput.trim()) { ok, msg ->
                    busy = false
                    if (ok) {
                        successMessage = msg.ifBlank { "Your order has been submitted for verification!" }
                        verifyPhase = PaymentVerificationPhase.SUCCESS
                    } else {
                        feedback = msg
                        verifyError = msg
                        verifyPhase = PaymentVerificationPhase.ERROR
                    }
                }
            },
            enabled = !busy && paymentControls.isMethodAllowed(selectedMethod),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = mono.accentBg,
                contentColor = mono.accentFg,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("submit_credit_order_button"),
        ) {
            if (busy) {
                CircularProgressIndicator(strokeWidth = 2.dp, color = mono.accentFg, modifier = Modifier.size(18.dp))
            } else {
                Text(
                    text = "Confirm Purchase ($localTotalLabel)",
                    color = mono.accentFg,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Text(
            text = "For security, credits are added directly to your account as soon as your TrxID is verified.",
            style = MaterialTheme.typography.labelSmall,
            color = mono.muted,
        )
    }

    PaymentVerificationModal(
        phase = verifyPhase,
        title = "Verifying Purchase",
        subtitle = "Confirming your payment details and updating your balance...",
        successTitle = "Purchase Successful!",
        successSubtitle = successMessage ?: "Your purchase is complete.",
        errorMessage = verifyError,
        primaryButtonText = "Done",
        onDismiss = {
            val wasOk = verifyPhase == PaymentVerificationPhase.SUCCESS
            verifyPhase = PaymentVerificationPhase.IDLE
            if (wasOk) onBack()
        },
    )
}

@Composable
private fun ProFeatureBadge(
    icon: ImageVector,
    label: String,
    selected: Boolean,
) {
    val mono = rememberMonoPalette()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(74.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (selected) mono.accentBg else mono.pill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) mono.accentFg else mono.muted,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) mono.ink else mono.muted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SubscriptionPlanCard(
    title: String,
    subtitle: String,
    priceText: String,
    ribbonText: String,
    selected: Boolean,
    ribbonColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = rememberMonoPalette()
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = mono.card,
            border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) mono.ink else mono.divider,
            ),
            shadowElevation = if (selected) 2.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected plan",
                                tint = mono.ink,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = mono.ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // Top-right coral promo ribbon
        Surface(
            shape = RoundedCornerShape(topEnd = 14.dp, bottomStart = 12.dp),
            color = ribbonColor,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 0.dp, y = 0.dp),
        ) {
            Text(
                text = ribbonText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun GiftCardsPaymentSection(
    redeemableGifts: List<ProGift>,
    senderProfilesByUid: Map<String, ArenaUserProfile> = emptyMap(),
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    selectedGiftId: String?,
    onSelectGift: (String) -> Unit,
    isRedeeming: Boolean,
    isSignedIn: Boolean,
    onRedeemClick: (ProGift) -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    val selectedGift = redeemableGifts.firstOrNull { it.id == selectedGiftId } ?: redeemableGifts.firstOrNull()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = mono.card,
        border = BorderStroke(
            width = if (redeemableGifts.isNotEmpty()) 1.5.dp else 1.dp,
            color = if (redeemableGifts.isNotEmpty()) mono.ink else mono.divider,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sub_cards_payment_section"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleExpanded)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (redeemableGifts.isNotEmpty()) mono.accentBg else mono.pill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = if (redeemableGifts.isNotEmpty()) mono.accentFg else mono.ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Payment Method • Cards",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Text(
                        text = if (redeemableGifts.isEmpty()) {
                            "Gift cards from friends will appear here"
                        } else {
                            "${redeemableGifts.size} gift card${if (redeemableGifts.size == 1) "" else "s"} ready to redeem"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = mono.muted,
                    )
                }
                if (redeemableGifts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF16A34A),
                    ) {
                        Text(
                            text = "${redeemableGifts.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (expanded) {
                if (redeemableGifts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = mono.pill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No gift cards yet. Gifts from friends appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    redeemableGifts.forEach { gift ->
                        val isSelected = selectedGift?.id == gift.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) mono.pill else mono.card,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) mono.ink else mono.divider,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectGift(gift.id) }
                                .testTag("sub_gift_card_item_${gift.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(gift.giftImageUrl.ifBlank { PRO_GIFT_CARD_IMAGE_URL })
                                        .crossfade(true)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .build(),
                                    contentDescription = "${gift.planLabel} gift card",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 62.dp, height = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = gift.planLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = mono.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val senderProf = senderProfilesByUid[gift.senderUid]
                                    val senderAvatar = gift.senderAvatarBase64?.takeIf { it.isNotBlank() } ?: senderProf?.avatarBase64
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ArenaAvatar(
                                            displayName = gift.senderName,
                                            avatarBase64 = senderAvatar,
                                            isPro = senderProf?.isPro == true,
                                            ringStyleId = senderProf?.proRingStyle ?: "classic",
                                            animStyleId = senderProf?.proAnimStyle ?: "none",
                                            decorationUrl = senderProf?.avatarDecorationUrl,
                                            size = 20.dp,
                                        )
                                        Text(
                                            text = "From ${gift.senderName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mono.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected gift card",
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (selectedGift != null) {
                        Button(
                            onClick = { onRedeemClick(selectedGift) },
                            enabled = !isRedeeming && isSignedIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF16A34A),
                                contentColor = Color.White,
                                disabledContainerColor = mono.pill,
                                disabledContentColor = mono.muted,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sub_redeem_gift_card_button"),
                        ) {
                            if (isRedeeming) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Activating Pro…", fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    text = "Redeem & Subscribe",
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

@Composable
private fun SubscriptionLoadingSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(18.dp))
                .shimmerEffect(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(16.dp))
                .shimmerEffect(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(16.dp))
                .shimmerEffect(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .shimmerEffect(),
        )
    }
}
