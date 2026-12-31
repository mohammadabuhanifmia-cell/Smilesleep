package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SperxReceiptData
import com.example.data.WalletCard
import com.example.data.WalletTransaction
import com.example.util.SperxPricingHelper
import com.example.util.SubscriptionPricingHelper

/**
 * Monochrome "Top Up Your Balance" screen for purchasing Sperx coins.
 * Shows real local currency rates anchored at 1 Sperx = 2 BDT and 1 Sperx = 4 EGP,
 * quick pills (10, 20, 50, 100, 1000) + custom input, local payment methods first,
 * and opens the ticket Receipt upon completion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SperxTopUpScreen(
    walletCard: WalletCard,
    initialCountryCode: String,
    paymentControls: com.example.data.PaymentControlFlags = com.example.data.PaymentControlFlags(),
    isProcessing: Boolean,
    onPerformTopUp: (
        sperxAmount: Long,
        paymentMethodLabel: String,
        totalPaidLabel: String,
        currencyCode: String,
        onDone: (Result<WalletTransaction>) -> Unit,
    ) -> Unit,
    onReceiptReady: (SperxReceiptData) -> Unit,
    onDismiss: () -> Unit,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current
    var countryCode by remember(initialCountryCode) {
        mutableStateOf(
            initialCountryCode.ifBlank { SubscriptionPricingHelper.detectCountryCode(context) },
        )
    }
    val rate = remember(countryCode) { SperxPricingHelper.rateForCountry(countryCode) }
    var showCountryMenu by remember { mutableStateOf(false) }

    var selectedAmount by remember { mutableLongStateOf(50L) }
    var customInput by remember { mutableStateOf("50") }
    var quantity by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    var showMethodSheet by remember { mutableStateOf(false) }
    var selectedMethod by remember(rate.countryCode) {
        mutableStateOf(rate.checkoutMethods.firstOrNull() ?: "Credit / Debit Card")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val baseAmount = customInput.toLongOrNull()?.coerceIn(0L, 100_000L) ?: 0L
    val activeAmount = (baseAmount * quantity).coerceIn(0L, 500_000L)
    val totalFormatted = remember(activeAmount, rate) {
        SperxPricingHelper.formatTotal(activeAmount, rate)
    }

    BackHandler(enabled = !isProcessing) { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(mono.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("sperx_topup_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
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
                        enabled = !isProcessing,
                        onClick = onDismiss,
                        modifier = Modifier.testTag("topup_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = mono.ink)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Top Up Your Balance",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Add Sperx to your Smilesleep Card",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                    Box {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { showCountryMenu = true }
                                .testTag("topup_currency_picker"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(rate.flagEmoji, fontSize = 15.sp)
                                Text(
                                    text = rate.currencyCode,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showCountryMenu,
                            onDismissRequest = { showCountryMenu = false },
                        ) {
                            SperxPricingHelper.SUPPORTED_RATES.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text("${opt.flagEmoji}  ${opt.countryName} (${opt.currencyCode})") },
                                    onClick = {
                                        countryCode = opt.countryCode
                                        showCountryMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Current balance summary card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = mono.card,
                    border = BorderStroke(1.dp, mono.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sperx_coin),
                            contentDescription = "Sperx coin",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(44.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = mono.muted,
                            )
                            Text(
                                text = "${SperxPricingHelper.formatSperx(walletCard.sperxBalance)} Sperx",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = mono.ink,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mono.pill,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = mono.ink, modifier = Modifier.size(14.dp))
                                Text(
                                    text = SperxPricingHelper.formatUnitRate(rate),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = mono.ink,
                                )
                            }
                        }
                    }
                }

                // Quick amount pills
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Select Sperx amount",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SperxPricingHelper.QUICK_TOPUP_AMOUNTS.forEach { amt ->
                            val active = activeAmount == amt
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) mono.accentBg else mono.card,
                                border = BorderStroke(1.dp, if (active) mono.accentBg else mono.divider),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        selectedAmount = amt
                                        customInput = amt.toString()
                                        errorMsg = null
                                    }
                                    .testTag("topup_pill_$amt"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = SperxPricingHelper.formatSperx(amt),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (active) mono.accentFg else mono.ink,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(6)
                            customInput = digits
                            selectedAmount = digits.toLongOrNull() ?: 0L
                            errorMsg = null
                        },
                        label = { Text("Custom Sperx amount") },
                        leadingIcon = {
                            Image(
                                painter = painterResource(id = R.drawable.ic_sperx_coin),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topup_custom_input"),
                    )

                    if (baseAmount > 0L) {
                        QuantityStepperRow(
                            quantity = quantity,
                            onQuantityChange = { quantity = it },
                            unitSummary = "${SperxPricingHelper.formatSperx(baseAmount)} Sperx",
                            totalSummary = "${SperxPricingHelper.formatSperx(activeAmount)} Sperx",
                            testTagPrefix = "topup_qty",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Live summary
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = mono.pill,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Exchange rate", color = mono.muted, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = SperxPricingHelper.formatUnitRate(rate),
                                color = mono.ink,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Sperx added", color = mono.muted, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "+ ${SperxPricingHelper.formatSperx(activeAmount)} Sperx",
                                color = mono.ink,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Total to pay", color = mono.ink, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = totalFormatted,
                                color = mono.ink,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            )
                        }
                    }
                }

                Text(
                    text = "Test mode: Top-up completes instantly and updates your real wallet balance and receipt history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Button(
                    enabled = activeAmount > 0L && !isProcessing,
                    onClick = {
                        errorMsg = null
                        showMethodSheet = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("topup_pay_button"),
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = mono.accentFg,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Processing payment...", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = if (activeAmount > 0L) "Pay $totalFormatted" else "Enter Amount",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }

    if (showMethodSheet) {
        ModalBottomSheet(
            onDismissRequest = { if (!isProcessing) showMethodSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = mono.card,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Choose payment method",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = mono.ink,
                )
                Text(
                    text = "Local methods for ${rate.flagEmoji} ${rate.countryName} are listed first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )
                rate.checkoutMethods.forEach { method ->
                    val allowed = paymentControls.isMethodAllowed(method)
                    val chosen = selectedMethod == method && allowed
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) mono.pill else mono.card.copy(alpha = if (allowed) 1f else 0.55f),
                        border = BorderStroke(if (chosen) 2.dp else 1.dp, if (chosen) mono.ink else mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = allowed) { selectedMethod = method }
                            .testTag("topup_method_${method.lowercase().replace(Regex("[^a-z0-9]"), "_")}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (method.contains("Smilesleep", ignoreCase = true)) {
                                SmilesleepCardSvgIcon(size = 30.dp)
                            } else {
                                val iconUrl = com.example.util.SubscriptionPricingHelper.iconUrlForMethod(method)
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
                                PaymentMethodIconBadge(
                                    url = iconUrl,
                                    fallbackBadgeId = fallbackId,
                                    size = 30.dp,
                                    contentDescription = method,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                            if (chosen) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = mono.ink)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    enabled = !isProcessing && paymentControls.isMethodAllowed(selectedMethod),
                    onClick = {
                        val methodLabel = if (selectedMethod.contains("Smilesleep", ignoreCase = true)) {
                            "Card •••• ${walletCard.last4}"
                        } else {
                            selectedMethod
                        }
                        showMethodSheet = false
                        onPerformTopUp(
                            activeAmount,
                            methodLabel,
                            totalFormatted,
                            rate.currencyCode,
                        ) { res ->
                            res.onSuccess { tx ->
                                onReceiptReady(
                                    SperxReceiptData(
                                        txCode = tx.txCode,
                                        holderName = walletCard.holderName,
                                        paymentMethodLabel = tx.paymentMethodLabel,
                                        timestampMs = tx.createdAt,
                                        previousBalance = tx.previousBalance,
                                        sperxBought = tx.amountDelta,
                                        newBalance = tx.newBalance,
                                        totalPaidLabel = tx.totalPaidLabel,
                                    ),
                                )
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Payment failed. Please try again."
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
                        .height(52.dp)
                        .testTag("topup_confirm_pay_button"),
                ) {
                    Text(
                        text = "Pay $totalFormatted Now",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                    )
                }

                Spacer(Modifier.height(18.dp))
            }
        }
    }
}
