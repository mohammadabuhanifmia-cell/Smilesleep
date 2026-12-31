package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SavedPaymentCard
import com.example.data.WalletCard
import com.example.util.SperxCurrencyRate
import com.example.util.SperxPricingHelper
import com.example.util.SubscriptionPricingHelper

sealed class GiftPaymentSelection {
    data object SmilesleepCard : GiftPaymentSelection()
    data class SavedExternalCard(val card: SavedPaymentCard) : GiftPaymentSelection()
    data class NewExternalCard(
        val holderName: String,
        val numberDigits: String,
        val expiry: String,
        val brand: String,
        val saveForLater: Boolean,
    ) : GiftPaymentSelection()
    data class LocalMethod(val methodLabel: String) : GiftPaymentSelection()
}

@Composable
fun GiftPaymentStepContent(
    mono: MonoPalette,
    planLabel: String,
    priceLabel: String,
    sperxCost: Long,
    rate: SperxCurrencyRate,
    walletCard: WalletCard?,
    savedCards: List<SavedPaymentCard>,
    paymentControls: com.example.data.PaymentControlFlags = com.example.data.PaymentControlFlags(),
    isProcessing: Boolean,
    externalError: String?,
    onOpenWalletSetup: () -> Unit,
    onDeleteSavedCard: (String) -> Unit,
    onPayWithSelection: (GiftPaymentSelection) -> Unit,
    giftTitleSubtitle: String = "Smilesleep Gift",
) {
    val externalEnabled = paymentControls.canUseAnyExternalPayment()
    var modeIdx by remember { mutableIntStateOf(0) } // 0 = Smilesleep Card, 1 = Online Payment
    var onlineTab by remember {
        mutableIntStateOf(if (paymentControls.onlinePaymentEnabled) 0 else 1)
    } // 0 = Card, 1 = Local methods
    var walletVerified by remember { mutableStateOf(false) }
    var selectedSavedCardId by remember(savedCards) { mutableStateOf(savedCards.firstOrNull()?.id) }
    var useNewCard by remember(savedCards) { mutableStateOf(savedCards.isEmpty()) }
    var selectedLocalMethod by remember(rate.countryCode) {
        mutableStateOf(rate.checkoutMethods.firstOrNull { !it.contains("Card", true) } ?: "Google Pay")
    }

    var holderName by remember { mutableStateOf("") }
    var cardNumberRaw by remember { mutableStateOf("") }
    var expiryRaw by remember { mutableStateOf("") }
    var cvvRaw by remember { mutableStateOf("") }
    var saveForLater by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val canPayWithWallet = walletCard != null && walletVerified && walletCard.sperxBalance >= sperxCost

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Order summary pill
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(planLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = mono.ink)
                    Spacer(Modifier.height(2.dp))
                    Text(giftTitleSubtitle, style = MaterialTheme.typography.bodySmall, color = mono.muted)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(priceLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = mono.ink)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Image(painter = painterResource(id = R.drawable.ic_sperx_coin), contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("${SperxPricingHelper.formatSperx(sperxCost)} Sperx", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = mono.muted)
                    }
                }
            }
        }

        // Two primary payment options
        Text("Payment method", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = mono.ink)

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (modeIdx == 0) mono.pill else mono.card,
            border = BorderStroke(if (modeIdx == 0) 2.dp else 1.dp, if (modeIdx == 0) mono.ink else mono.divider),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { modeIdx = 0; validationError = null }
                .testTag("gift_pay_smilesleep_card_option"),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = mono.pill,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        SmilesleepCardSvgIcon(size = 28.dp)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smilesleep Credit Card", fontWeight = FontWeight.ExtraBold, color = mono.ink)
                    Text(
                        text = when {
                            walletCard == null -> "Create your digital card in Settings"
                            walletVerified -> "Connected with ****${walletCard.last4} • ${SperxPricingHelper.formatSperx(walletCard.sperxBalance)} Sperx"
                            else -> "Verify card number, expiry & CVV to pay"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (walletCard != null && walletVerified && walletCard.sperxBalance < sperxCost) Color(0xFFDC2626) else mono.muted,
                    )
                }
                if (modeIdx == 0) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = mono.ink)
            }
        }

        if (modeIdx == 0) {
            SmilesleepCardVerifySection(
                walletCard = walletCard,
                requiredSperx = sperxCost,
                onOpenWallet = onOpenWalletSetup,
                onVerifiedChanged = { walletVerified = it },
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (modeIdx == 1 && externalEnabled) mono.pill else mono.card.copy(alpha = if (externalEnabled) 1f else 0.55f),
            border = BorderStroke(if (modeIdx == 1 && externalEnabled) 2.dp else 1.dp, if (modeIdx == 1 && externalEnabled) mono.ink else mono.divider),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = externalEnabled) { modeIdx = 1; validationError = null }
                .testTag("gift_pay_online_option"),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OnlinePaymentSvgIcon(size = 38.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Online Payment Method",
                        fontWeight = FontWeight.ExtraBold,
                        color = if (externalEnabled) mono.ink else mono.muted,
                    )
                    Text(
                        if (externalEnabled) "Credit/Debit card or ${rate.countryName} local pay" else "Currently unavailable",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (externalEnabled) mono.muted else Color(0xFFDC2626),
                    )
                }
                if (modeIdx == 1 && externalEnabled) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = mono.ink)
            }
        }

        if (modeIdx == 1 && externalEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Card", "Local Methods").forEachIndexed { idx, label ->
                    val tabEnabled = if (idx == 0) paymentControls.onlinePaymentEnabled else paymentControls.localPaymentEnabled
                    val active = onlineTab == idx && tabEnabled
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) mono.accentBg else mono.pill.copy(alpha = if (tabEnabled) 1f else 0.5f),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = tabEnabled) { onlineTab = idx; validationError = null },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (tabEnabled) label else "$label (Off)",
                                fontWeight = FontWeight.Bold,
                                color = if (active) mono.accentFg else mono.muted,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            if (onlineTab == 0) {
                if (savedCards.isNotEmpty()) {
                    savedCards.forEach { sc ->
                        val picked = !useNewCard && selectedSavedCardId == sc.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked) mono.pill else mono.card,
                            border = BorderStroke(if (picked) 2.dp else 1.dp, if (picked) mono.ink else mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    useNewCard = false
                                    selectedSavedCardId = sc.id
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = mono.ink)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sc.brand} •••• ${sc.last4}", fontWeight = FontWeight.Bold, color = mono.ink)
                                    Text("${sc.holderName} • Exp ${sc.expiry}", style = MaterialTheme.typography.labelSmall, color = mono.muted)
                                }
                                IconButton(onClick = { onDeleteSavedCard(sc.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove saved card", tint = mono.muted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (useNewCard) mono.pill else mono.card,
                        border = BorderStroke(1.dp, if (useNewCard) mono.ink else mono.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { useNewCard = true },
                    ) {
                        Text(
                            text = "+ Use a different card",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                if (useNewCard) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = holderName,
                            onValueChange = { holderName = it.take(40); validationError = null },
                            label = { Text("Name on Card") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("gift_card_name_input"),
                        )
                        OutlinedTextField(
                            value = SperxPricingHelper.formatExternalCardNumber(cardNumberRaw),
                            onValueChange = { cardNumberRaw = it.filter { c -> c.isDigit() }.take(16); validationError = null },
                            label = { Text("Card Number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("gift_card_number_input"),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = SperxPricingHelper.formatExpiry(expiryRaw),
                                onValueChange = { expiryRaw = it.filter { c -> c.isDigit() }.take(4); validationError = null },
                                label = { Text("Expiry (MM/YY)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("gift_card_expiry_input"),
                            )
                            OutlinedTextField(
                                value = cvvRaw,
                                onValueChange = { cvvRaw = it.filter { c -> c.isDigit() }.take(4); validationError = null },
                                label = { Text("CVV") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("gift_card_cvv_input"),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { saveForLater = !saveForLater }
                                .padding(vertical = 2.dp),
                        ) {
                            Checkbox(
                                checked = saveForLater,
                                onCheckedChange = { saveForLater = it },
                                colors = CheckboxDefaults.colors(checkedColor = mono.accentBg, checkmarkColor = mono.accentFg),
                                modifier = Modifier.testTag("gift_save_card_checkbox"),
                            )
                            Text(
                                text = "Save this card for faster payments next time",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = mono.ink,
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rate.checkoutMethods.filterNot { it.contains("Smilesleep", true) }.forEach { method ->
                        val picked = selectedLocalMethod == method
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
                            color = if (picked) mono.pill else mono.card,
                            border = BorderStroke(if (picked) 2.dp else 1.dp, if (picked) mono.ink else mono.divider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedLocalMethod = method },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                PaymentMethodIconBadge(
                                    url = iconUrl,
                                    fallbackBadgeId = fallbackId,
                                    size = 30.dp,
                                    contentDescription = method,
                                )
                                Text(method, fontWeight = FontWeight.Bold, color = mono.ink, modifier = Modifier.weight(1f))
                                if (picked) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = mono.ink)
                            }
                        }
                    }
                }
            }
        }

        val errToShow = validationError ?: externalError
        if (!errToShow.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = errToShow,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        val externalSelectionAllowed = modeIdx == 1 && externalEnabled && (
            (onlineTab == 0 && paymentControls.onlinePaymentEnabled) ||
                (onlineTab == 1 && paymentControls.localPaymentEnabled)
            )
        Button(
            enabled = !isProcessing && (canPayWithWallet && modeIdx == 0 || externalSelectionAllowed),
            onClick = {
                validationError = null
                if (modeIdx == 0) {
                    if (canPayWithWallet) {
                        onPayWithSelection(GiftPaymentSelection.SmilesleepCard)
                    }
                } else if (onlineTab == 0) {
                    if (!useNewCard) {
                        val sc = savedCards.firstOrNull { it.id == selectedSavedCardId }
                        if (sc == null) {
                            validationError = "Choose a saved card or add a new one."
                        } else {
                            onPayWithSelection(GiftPaymentSelection.SavedExternalCard(sc))
                        }
                    } else {
                        val digits = cardNumberRaw.filter { it.isDigit() }
                        val expDigits = expiryRaw.filter { it.isDigit() }
                        when {
                            holderName.trim().length < 2 -> validationError = "Enter the name on the card."
                            digits.length !in 12..16 -> validationError = "Enter a valid card number."
                            expDigits.length != 4 -> validationError = "Enter expiry as MM/YY."
                            cvvRaw.length !in 3..4 -> validationError = "Enter a valid 3 or 4 digit CVV."
                            else -> onPayWithSelection(
                                GiftPaymentSelection.NewExternalCard(
                                    holderName = holderName.trim(),
                                    numberDigits = digits,
                                    expiry = SperxPricingHelper.formatExpiry(expDigits),
                                    brand = SperxPricingHelper.detectCardBrand(digits),
                                    saveForLater = saveForLater,
                                ),
                            )
                        }
                    }
                } else {
                    onPayWithSelection(GiftPaymentSelection.LocalMethod(selectedLocalMethod))
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = mono.accentBg, contentColor = mono.accentFg),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("gift_confirm_pay_button"),
        ) {
            if (isProcessing) {
                CircularProgressIndicator(color = mono.accentFg, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Verifying payment...", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (modeIdx == 0) "Pay ${SperxPricingHelper.formatSperx(sperxCost)} Sperx" else "Pay $priceLabel",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
