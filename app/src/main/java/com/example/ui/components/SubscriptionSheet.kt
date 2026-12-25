package com.example.ui.components

import android.app.Activity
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.RewardedAdManager
import com.example.data.ADS_REQUIRED_FOR_PRO_MONTH
import com.example.data.CREDIT_PACK_AMOUNT
import com.example.data.CreditTopUpOrder
import com.example.data.PRO_MONTHLY_AI_CREDITS
import com.example.data.UserEntitlement
import com.example.ui.theme.SmileTheme
import com.example.util.CountryPricing
import com.example.util.SubscriptionPricingHelper
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionSheet(
    entitlement: UserEntitlement,
    isSignedIn: Boolean,
    isSigningIn: Boolean = false,
    myCreditOrders: List<CreditTopUpOrder> = emptyList(),
    promptReason: String?,
    onSelectCountry: (String) -> Unit,
    onBeforeShowAd: () -> Unit = {},
    onWatchRewardedAdSuccess: () -> Unit,
    onSubmitCreditTopUp: (paymentMethod: String, amountLabel: String, countryCode: String, transactionRef: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onDowngradeToFree: () -> Unit,
    onOpenIssueReport: () -> Unit,
    onSignInClick: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val smile = SmileTheme.colors
    val primaryBlue = Color(0xFF1877F2)
    val coralRibbon = Color(0xFFE85D75)
    val surfaceBg = if (smile.isNight) smile.cardSurface else Color(0xFFF6F9FE)
    val highlightBoxBg = if (smile.isNight) Color(0xFF1B2738) else Color(0xFFEEF3FA)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
        delay(500L)
        isPriceLoading = false
    }

    val heroAmountText = if (selectedPlanIdx == 0) pricing.monthlyShort else pricing.lifetimeShort

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = surfaceBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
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
                                buyCreditsStep -> "Buy +$CREDIT_PACK_AMOUNT AI Credits"
                                isPro -> "Your Subscription"
                                else -> "Smilesleep Pro"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isPro) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = smile.successSoft,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = smile.successIcon,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = smile.successIcon,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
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
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close subscription sheet")
                }
            }

            if (!isSignedIn) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = smile.blueSoft,
                    border = BorderStroke(1.2.dp, primaryBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Sign in to link your Pro plan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Your Smilesleep Pro subscription, AI credits, and profile collectibles stay securely tied to your Google account. Local sleep sounds still work in Guest mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onSignInClick,
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sub_guest_sign_in_button"),
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Signing in…", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            } else {
                                Text("Sign In with Google", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                // Step 2 (Subscribed Users): Verified +100 AI Credits Order Form (50 Taka / country currency)
                CreditTopUpFormContent(
                    pricing = pricing,
                    isSignedIn = isSignedIn,
                    isSigningIn = isSigningIn,
                    selectedMethod = selectedPaymentMethod,
                    onSelectMethod = { selectedPaymentMethod = it },
                    onSignInClick = onSignInClick,
                    onSubmitOrder = { method, trxId, onDone ->
                        onSubmitCreditTopUp(method, pricing.creditPackShort, pricing.countryCode, trxId, onDone)
                    },
                    onBack = { buyCreditsStep = false },
                )
            } else if (isPro) {
                // Subscribed Active View (Does NOT show subscribe plans again!)
                SubscribedActiveView(
                    entitlement = entitlement,
                    pricing = pricing,
                    myCreditOrders = myCreditOrders,
                    primaryBlue = primaryBlue,
                    onOpenBuyCredits = { buyCreditsStep = true },
                    onOpenIssueReport = {
                        onDismiss()
                        onOpenIssueReport()
                    },
                    onRequestDowngrade = { showDowngradeWarning = true },
                )
            } else {
                // Free User View: Regional Pricing Showcase + Closed Direct Paid Checkout + Active Watch 5 Ads
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ProFeatureBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "$PRO_MONTHLY_AI_CREDITS AI/mo",
                        selected = true,
                        primaryBlue = primaryBlue,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.Alarm,
                        label = "More Alarms",
                        selected = false,
                        primaryBlue = primaryBlue,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.Palette,
                        label = "Themes",
                        selected = false,
                        primaryBlue = primaryBlue,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.Widgets,
                        label = "Widgets",
                        selected = false,
                        primaryBlue = primaryBlue,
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
                                color = if (selectedPlanIdx == 0) primaryBlue else smile.cardSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedPlanIdx = 0 },
                            ) {
                                Text(
                                    text = "${pricing.monthlyShort} / mo",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selectedPlanIdx == 0) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selectedPlanIdx == 1) primaryBlue else smile.cardSurface,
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
                                        color = if (selectedPlanIdx == 1) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "★",
                                        fontSize = 11.sp,
                                        color = if (selectedPlanIdx == 1) Color.White else coralRibbon,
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
                                color = primaryBlue,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Text(
                                text = "${pricing.countryName} pricing",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    primaryBlue = primaryBlue,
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
                    primaryBlue = primaryBlue,
                    ribbonColor = coralRibbon,
                    onClick = { selectedPlanIdx = 1 },
                    modifier = Modifier.testTag("sub_plan_lifetime"),
                )

                // Paid checkout is closed so users cannot activate Pro without paying; Ad-watch below stays active!
                Button(
                    onClick = {
                        onStatusMessage("Direct paid checkout is currently closed. Watch 5 short ads below to unlock 1 Month Pro free!")
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = smile.mutedPill,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sub_paid_closed_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Direct Checkout Closed • Use Watch Ads",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                HorizontalDivider(color = smile.divider)

                // Active Working Method: Watch 5 Rewarded Ads -> Unlock 1 Month Pro (30 Days)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = smile.cardSurface,
                    border = BorderStroke(1.5.dp, primaryBlue.copy(alpha = 0.4f)),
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
                                    .background(smile.amberSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OndemandVideo,
                                    contentDescription = null,
                                    tint = smile.amberIcon,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Subscribe Free via 5 Ads (1 Month Pro)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Valid for 30 days • Includes Pro themes, Home widgets, 100 AI credits & multi-alarms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            color = primaryBlue,
                            trackColor = smile.mutedPill,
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
                                color = if (noteIsError) smile.coralIcon else primaryBlue,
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
                                color = primaryBlue,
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
                                    containerColor = primaryBlue,
                                    disabledContainerColor = smile.mutedPill,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                            color = primaryBlue,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        Text(
                                            text = "Wait ${cooldownLeft}s",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    buttonBusy -> {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Loading...", color = Color.White, maxLines = 1, softWrap = false)
                                    }
                                    else -> {
                                        Text(
                                            text = "Watch Ad (${entitlement.adsWatched}/$ADS_REQUIRED_FOR_PRO_MONTH)",
                                            color = Color.White,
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
    primaryBlue: Color,
    onOpenBuyCredits: () -> Unit,
    onOpenIssueReport: () -> Unit,
    onRequestDowngrade: () -> Unit,
) {
    val smile = SmileTheme.colors

    // Active Subscription Badge Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = smile.blueSoft,
        border = BorderStroke(1.5.dp, primaryBlue.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(primaryBlue),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "You're Subscribed to Pro",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = entitlement.planDisplayLabel(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = primaryBlue,
                    )
                }
            }

            HorizontalDivider(color = primaryBlue.copy(alpha = 0.15f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "AI Credits Balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${entitlement.aiCredits} Credits",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = primaryBlue,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = smile.cardSurface,
                ) {
                    Text(
                        text = "Themes • Widgets • Multi-Alarm",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    // Buy Extra AI Credits (+100 Credits for ৳50 / local currency)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = smile.cardSurface,
        border = BorderStroke(1.dp, smile.divider),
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
                        .background(smile.amberSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = smile.amberIcon,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Need More AI Credits?",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Get +$CREDIT_PACK_AMOUNT AI Credits for ${pricing.creditPackShort} (${pricing.countryName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = smile.blueSoft,
                ) {
                    Text(
                        text = pricing.creditPackShort,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = primaryBlue,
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
                colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("buy_credits_button"),
            ) {
                Text(
                    text = "Buy +$CREDIT_PACK_AMOUNT Credits (${pricing.creditPackShort})",
                    color = Color.White,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreditTopUpFormContent(
    pricing: CountryPricing,
    isSignedIn: Boolean,
    isSigningIn: Boolean = false,
    selectedMethod: String,
    onSelectMethod: (String) -> Unit,
    onSignInClick: () -> Unit,
    onSubmitOrder: (paymentMethod: String, transactionRef: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onBack: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primaryBlue = Color(0xFF1877F2)
    var trxInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = smile.blueSoft,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "+$CREDIT_PACK_AMOUNT AI Credits Pack",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "${pricing.countryName} verified top-up",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = pricing.creditPackShort,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = primaryBlue,
            )
        }
    }

    if (!isSignedIn) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = smile.cardSurface,
            border = BorderStroke(1.dp, smile.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Sign in with Google to buy verified AI credits so they sync safely to your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onSignInClick,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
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
        text = "1. Select Payment Method",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        pricing.acceptedBadges.forEach { badge ->
            PaymentProviderLogoBadge(badge = badge)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pricing.checkoutMethods.forEach { method ->
            val selected = selectedMethod == method
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) smile.blueSoft else smile.cardSurface,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) primaryBlue else smile.divider),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMethod(method) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = { onSelectMethod(method) })
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = method,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = primaryBlue,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    Text(
        text = "2. Enter Payment Transaction ID (TrxID)",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
            onSubmitOrder(selectedMethod, trxInput.trim()) { ok, msg ->
                busy = false
                if (ok) {
                    onBack()
                } else {
                    feedback = msg
                }
            }
        },
        enabled = !busy,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("submit_credit_order_button"),
    ) {
        if (busy) {
            CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
        } else {
            Text(
                text = "Submit ${pricing.creditPackShort} Order for Verification",
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }

    Text(
        text = "For security, credits are added directly to your account as soon as your TrxID is verified.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ProFeatureBadge(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    primaryBlue: Color,
) {
    val smile = SmileTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(74.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (selected) primaryBlue else smile.mutedPill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
    primaryBlue: Color,
    ribbonColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = smile.cardSurface,
            border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) primaryBlue else smile.divider,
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
                                tint = primaryBlue,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = primaryBlue,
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
