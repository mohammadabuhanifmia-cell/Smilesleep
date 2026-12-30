package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.TravelCarSpec
import com.example.data.WalletCard
import com.example.ui.components.MonoPalette
import com.example.ui.components.PaymentMethodIconBadge
import com.example.ui.components.PaymentVerificationModal
import com.example.ui.components.PaymentVerificationPhase
import com.example.ui.components.ShimmerSkeletonBox
import com.example.ui.components.SmilesleepCardSvgIcon
import com.example.ui.components.SmilesleepCardVerifySection
import com.example.util.SperxPricingHelper
import com.example.util.SubscriptionPricingHelper

/**
 * Monochrome Car Checkout matching the Subscription > Top up > "Choose payment method" visual style.
 * Uses Sperx currency on the user's Smilesleep Card, blocks purchase if balance is low,
 * and prevents duplicate charges across rapid clicks.
 */
@Composable
fun CityTravelCarCheckoutContent(
    car: TravelCarSpec,
    countryCode: String,
    walletCard: WalletCard?,
    isSignedIn: Boolean,
    isBusy: Boolean,
    mono: MonoPalette,
    onSignInClick: () -> Unit,
    onOpenTopUp: () -> Unit,
    onConfirmPurchase: (
        payViaSmilesleepCard: Boolean,
        paidLabel: String,
        currencyCode: String,
        onDone: (Boolean, String) -> Unit,
    ) -> Unit,
    onBack: () -> Unit,
    onPurchased: () -> Unit,
) {
    val context = LocalContext.current
    val sperxRate = remember(countryCode) { SperxPricingHelper.rateForCountry(countryCode) }
    val localEquiv = remember(car.sperxPrice, sperxRate) {
        SperxPricingHelper.formatTotal(car.sperxPrice, sperxRate)
    }

    var walletVerified by remember { mutableStateOf(false) }
    var selectedMethod by remember(sperxRate.countryCode) {
        mutableStateOf(sperxRate.checkoutMethods.firstOrNull() ?: "Smilesleep Credit Card")
    }
    var verifyPhase by remember { mutableStateOf(PaymentVerificationPhase.IDLE) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var purchaseInFlight by remember { mutableStateOf(false) }

    val balance = walletCard?.sperxBalance ?: 0L
    val hasEnough = walletCard != null && balance >= car.sperxPrice
    val effectiveBusy = isBusy || purchaseInFlight

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Car hero preview (transparent PNG with zero border/box)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(car.imageUrl)
                        .crossfade(true)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    contentDescription = car.name,
                    contentScale = ContentScale.Fit,
                    loading = {
                        ShimmerSkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .aspectRatio(16f / 9f),
                            shape = RoundedCornerShape(16.dp),
                        )
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                text = car.name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = mono.ink,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = mono.muted, modifier = Modifier.size(15.dp))
                    Text(
                        text = "${car.cruisingSpeedKmh} km/h cruise",
                        style = MaterialTheme.typography.labelMedium,
                        color = mono.muted,
                    )
                }
                Text("•", color = mono.muted)
                Text(
                    text = "Includes 100% full tank",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = mono.ink,
                )
            }
        }

        // Order total card matching Subscription Top Up summary
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = mono.pill,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Vehicle price",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mono.muted,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sperx_coin),
                            contentDescription = "Sperx",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${SperxPricingHelper.formatSperx(car.sperxPrice)} Sperx",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Your Sperx balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                    Text(
                        text = "${SperxPricingHelper.formatSperx(balance)} Sperx",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasEnough) mono.ink else Color(0xFFDC2626),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Local value (${sperxRate.countryName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                    Text(
                        text = localEquiv,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.muted,
                    )
                }
            }
        }

        if (!isSignedIn) {
            Surface(
                shape = RoundedCornerShape(18.dp),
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
                        text = "Sign in with Google to use your Smilesleep Card and unlock this vehicle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.muted,
                    )
                    Button(
                        onClick = onSignInClick,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("city_travel_checkout_signin"),
                    ) {
                        Text("Sign In with Google", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Column
        }

        // Same "Choose payment method" card pattern as Subscription > Top up
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Choose payment method",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = "Pay directly with your Smilesleep Card Sperx balance (${sperxRate.flagEmoji} ${sperxRate.countryName}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )

                // Active selectable card row (Smilesleep Credit Card)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = mono.pill,
                    border = BorderStroke(2.dp, mono.ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedMethod = "Smilesleep Credit Card" },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SmilesleepCardSvgIcon(size = 30.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smilesleep Credit Card",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = mono.ink,
                            )
                            Text(
                                text = if (walletCard == null) {
                                    "Create your card in Wallet / Settings first"
                                } else {
                                    "Card •••• ${walletCard.last4} • ${SperxPricingHelper.formatSperx(walletCard.sperxBalance)} Sperx"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mono.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = mono.ink)
                    }
                }

                SmilesleepCardVerifySection(
                    walletCard = walletCard,
                    requiredSperx = car.sperxPrice,
                    onOpenWallet = onOpenTopUp,
                    onVerifiedChanged = { walletVerified = it },
                )

                if (walletCard != null && !hasEnough) {
                    val missing = (car.sperxPrice - balance).coerceAtLeast(1L)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "You need ${SperxPricingHelper.formatSperx(missing)} more Sperx to buy ${car.name}.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = mono.ink,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenTopUp,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, mono.ink),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("car_checkout_topup_button"),
                            ) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Top Up Sperx", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Country top-up channels preview matching "Choose the payment method"
                val topUpChannels = remember(sperxRate.countryCode) {
                    sperxRate.checkoutMethods.filterNot { it.contains("Smilesleep", ignoreCase = true) }
                }
                if (topUpChannels.isNotEmpty()) {
                    HorizontalDivider(color = mono.divider)
                    Text(
                        text = "Top up supported channels in ${sperxRate.countryName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = mono.muted,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        topUpChannels.forEach { method ->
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenTopUp() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PaymentMethodIconBadge(
                                    url = iconUrl,
                                    fallbackBadgeId = fallbackId,
                                    size = 26.dp,
                                    contentDescription = method,
                                )
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = mono.muted,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "Top up →",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                            }
                        }
                    }
                }
            }
        }

        val canConfirm = walletCard != null && walletVerified && hasEnough && !effectiveBusy
        Button(
            enabled = canConfirm,
            onClick = {
                if (purchaseInFlight || isBusy) return@Button
                purchaseInFlight = true
                verifyError = null
                verifyPhase = PaymentVerificationPhase.VERIFYING
                onConfirmPurchase(
                    true,
                    "${car.sperxPrice} Sperx",
                    "SPX",
                ) { ok, msg ->
                    purchaseInFlight = false
                    if (ok) {
                        successMessage = msg
                        verifyPhase = PaymentVerificationPhase.SUCCESS
                    } else {
                        verifyError = msg
                        verifyPhase = PaymentVerificationPhase.ERROR
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = mono.accentBg,
                contentColor = mono.accentFg,
                disabledContainerColor = mono.pill,
                disabledContentColor = mono.muted,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("car_confirm_pay_button"),
        ) {
            if (effectiveBusy) {
                CircularProgressIndicator(strokeWidth = 2.dp, color = mono.accentFg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Verifying payment...", fontWeight = FontWeight.Bold)
            } else if (!hasEnough) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Insufficient Sperx • Top Up Above", fontWeight = FontWeight.Bold)
            } else {
                Text(
                    text = "Pay ${SperxPricingHelper.formatSperx(car.sperxPrice)} Sperx Now",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                )
            }
        }

        OutlinedButton(
            enabled = !effectiveBusy,
            onClick = onBack,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, mono.divider),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = mono.ink),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("car_checkout_back_button"),
        ) {
            Text("Back to Car Garage", fontWeight = FontWeight.SemiBold)
        }
    }

    PaymentVerificationModal(
        phase = verifyPhase,
        title = "Verifying Car Purchase",
        subtitle = "Checking your Smilesleep Card balance and preparing ${car.name}...",
        successTitle = "Car Unlocked!",
        successSubtitle = successMessage ?: "${car.name} is ready in your garage with 100% fuel.",
        errorMessage = verifyError,
        primaryButtonText = "Continue to Destinations",
        onDismiss = {
            val ok = verifyPhase == PaymentVerificationPhase.SUCCESS
            verifyPhase = PaymentVerificationPhase.IDLE
            if (ok) onPurchased()
        },
    )
}
