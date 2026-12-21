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
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ads.RewardedAdManager
import com.example.data.ADS_REQUIRED_FOR_PRO_MONTH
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
    promptReason: String?,
    onSelectCountry: (String) -> Unit,
    onBeforeShowAd: () -> Unit = {},
    onWatchRewardedAdSuccess: () -> Unit,
    onActivatePaidPlan: (planType: String, paymentMethod: String, countryCode: String) -> Unit,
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
    var selectedPlanIdx by remember { mutableIntStateOf(1) } // 0 = Monthly, 1 = One-Time Lifetime
    var checkoutStep by remember { mutableStateOf(false) }
    var selectedPaymentMethod by remember(pricing.countryCode) {
        mutableStateOf(pricing.checkoutMethods.firstOrNull() ?: "Credit / Debit Card")
    }
    var isLoadingAd by remember { mutableStateOf(false) }
    var adStatusMessage by remember { mutableStateOf<String?>(null) }

    // Preload Rewarded Ad ("Pro 1 Month Reward") so watching is instant when user taps Watch Ad
    LaunchedEffect(Unit) {
        RewardedAdManager.preloadRewardedAd(context)
    }

    // Trigger clean price-resolution loading shimmer whenever sheet opens or country changes
    LaunchedEffect(countryCode) {
        isPriceLoading = true
        delay(550L)
        isPriceLoading = false
    }

    val isPro = entitlement.isProActive()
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
            // Top bar: Back / Title + Country Switcher + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (checkoutStep) {
                    IconButton(onClick = { checkoutStep = false }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to plans",
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (checkoutStep) "Complete Upgrade" else "Smilesleep Pro",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isPro) entitlement.planDisplayLabel() else "${entitlement.aiCredits} AI credits left • Local currency ready",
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
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(text = pricing.flagEmoji, fontSize = 15.sp)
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
                                text = { Text("${cp.flagEmoji} ${cp.countryName} (${cp.monthlyShort})") },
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

            if (checkoutStep) {
                // Step 2: Regional Payment Selection (bKash / Nagad / Credit Card / etc.)
                CheckoutStepContent(
                    pricing = pricing,
                    selectedPlanIdx = selectedPlanIdx,
                    selectedMethod = selectedPaymentMethod,
                    onSelectMethod = { selectedPaymentMethod = it },
                    onConfirm = {
                        val planKey = if (selectedPlanIdx == 0) "monthly" else "lifetime"
                        onActivatePaidPlan(planKey, selectedPaymentMethod, pricing.countryCode)
                        onDismiss()
                    },
                )
            } else {
                // Circular Feature Badges Row (mirroring top circular icons in reference image)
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
                        label = "Unlimited",
                        selected = false,
                        primaryBlue = primaryBlue,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.Mosque,
                        label = "Adhan Pro",
                        selected = false,
                        primaryBlue = primaryBlue,
                    )
                    ProFeatureBadge(
                        icon = Icons.Rounded.WorkspacePremium,
                        label = "Pro Crown",
                        selected = false,
                        primaryBlue = primaryBlue,
                    )
                }

                if (isPriceLoading) {
                    // Loading Shimmer Skeleton while detecting currency & plans
                    SubscriptionLoadingSkeleton()
                } else {
                    // Soft Highlight Box with quick price pills + bold blue localized price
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
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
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

                    // Plan Card 1: Monthly Renewable
                    SubscriptionPlanCard(
                        title = "Monthly Pro",
                        subtitle = "100 AI credits/mo (renews every 30 days) • Unlimited wake-up alarms",
                        priceText = pricing.monthlyShort,
                        ribbonText = pricing.monthlyPromoTag,
                        selected = selectedPlanIdx == 0,
                        primaryBlue = primaryBlue,
                        ribbonColor = coralRibbon,
                        onClick = { selectedPlanIdx = 0 },
                        modifier = Modifier.testTag("sub_plan_monthly"),
                    )

                    // Plan Card 2: One-Time Best Value
                    SubscriptionPlanCard(
                        title = "One-Time Lifetime Pro",
                        subtitle = "Pay once forever • 100 fresh AI credits auto-renewed every month + Unlimited alarms",
                        priceText = pricing.lifetimeShort,
                        ribbonText = pricing.lifetimePromoTag,
                        selected = selectedPlanIdx == 1,
                        primaryBlue = primaryBlue,
                        ribbonColor = coralRibbon,
                        onClick = { selectedPlanIdx = 1 },
                        modifier = Modifier.testTag("sub_plan_lifetime"),
                    )

                    // Primary Bright Blue Pill CTA ("Continue")
                    Button(
                        onClick = {
                            if (entitlement.isLifetime()) {
                                onStatusMessage("You already have Smilesleep Pro Lifetime active!")
                            } else {
                                checkoutStep = true
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sub_continue_button"),
                    ) {
                        Text(
                            text = if (entitlement.isLifetime()) "Lifetime Pro Active" else "Continue",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }

                    // "We Accept" Payment Methods Badges Strip (matching screenshot bottom strip)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "We Accept",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            pricing.acceptedBadges.forEach { badge ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(badge.bgHex),
                                ) {
                                    Text(
                                        text = badge.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                        color = Color(badge.fgHex),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = smile.divider)

                    // Option 3: Watch 5 Ads -> Unlock 1 Month Pro (Strictly 30 Days — NOT Lifetime)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = smile.cardSurface,
                        border = BorderStroke(1.dp, smile.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(smile.amberSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OndemandVideo,
                                        contentDescription = null,
                                        tint = smile.amberIcon,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Unlock 1 Month Pro Free (Watch 5 Ads)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Valid for 30 days only (not lifetime — renews by re-subscribing or watching 5 ads again)",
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

                            adStatusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = smile.coralIcon,
                                )
                            }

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
                                OutlinedButton(
                                    onClick = {
                                        if (activity == null) {
                                            adStatusMessage = "Open from main app screen to watch rewarded video."
                                            return@OutlinedButton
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
                                    enabled = !isLoadingAd && !entitlement.isLifetime(),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(42.dp)
                                        .testTag("sub_watch_ad_button"),
                                ) {
                                    if (isLoadingAd) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Loading Ad...", maxLines = 1, softWrap = false)
                                    } else {
                                        Text(
                                            text = "Watch Ad (${entitlement.adsWatched}/$ADS_REQUIRED_FOR_PRO_MONTH)",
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
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = smile.cardSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) primaryBlue else smile.divider,
        ),
        shadowElevation = if (selected) 3.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top row: ribbon anchored at top-right matching screenshot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 8.dp).weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected plan",
                            tint = primaryBlue,
                            modifier = Modifier.size(18.dp),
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

                Surface(
                    shape = RoundedCornerShape(bottomStart = 12.dp, topEnd = 14.dp),
                    color = ribbonColor,
                ) {
                    Text(
                        text = ribbonText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                )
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
    }
}

@Composable
private fun SubscriptionLoadingSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(18.dp))
                .shimmerEffect(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(16.dp))
                .shimmerEffect(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(RoundedCornerShape(16.dp))
                .shimmerEffect(),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .shimmerEffect(),
        )
    }
}

@Composable
private fun CheckoutStepContent(
    pricing: CountryPricing,
    selectedPlanIdx: Int,
    selectedMethod: String,
    onSelectMethod: (String) -> Unit,
    onConfirm: () -> Unit,
) {
    val smile = SmileTheme.colors
    val primaryBlue = Color(0xFF1877F2)
    val planTitle = if (selectedPlanIdx == 0) "Monthly Pro (${pricing.monthlyFullLabel})" else "One-Time Lifetime Pro (${pricing.lifetimeFullLabel})"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = smile.blueSoft,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Verified, contentDescription = null, tint = primaryBlue)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = planTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Includes 100 AI credits/mo (renewed every 30 days), unlimited wake-up alarms & Pro badge",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    Text(
        text = "Select Payment Method (${pricing.countryName})",
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pricing.checkoutMethods.forEach { method ->
            val selected = selectedMethod == method
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = smile.cardSurface,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) primaryBlue else smile.divider,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMethod(method) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (method.contains("Card", ignoreCase = true)) Icons.Rounded.Payment else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = if (selected) primaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = method,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    Button(
        onClick = onConfirm,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = primaryBlue),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("sub_confirm_activate_button"),
    ) {
        Text(
            text = "Activate Pro (${if (selectedPlanIdx == 0) pricing.monthlyShort else pricing.lifetimeShort}) • $selectedMethod",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
