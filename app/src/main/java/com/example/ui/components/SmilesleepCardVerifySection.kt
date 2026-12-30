package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WalletCard
import com.example.util.SperxPricingHelper

private const val WALLET_LINK_PREFS = "smilesleep_wallet_link_prefs"
private const val KEY_LINKED_UID = "linked_uid"
private const val KEY_LINKED_LAST4 = "linked_last4"

object SmilesleepWalletLinkStore {
    fun getSavedLast4(context: Context, userId: String): String? {
        if (userId.isBlank()) return null
        val prefs = context.getSharedPreferences(WALLET_LINK_PREFS, Context.MODE_PRIVATE)
        val savedUid = prefs.getString(KEY_LINKED_UID, null)
        val savedLast4 = prefs.getString(KEY_LINKED_LAST4, null)
        return if (savedUid == userId && !savedLast4.isNullOrBlank()) savedLast4 else null
    }

    fun saveLink(context: Context, userId: String, last4: String) {
        if (userId.isBlank() || last4.isBlank()) return
        context.getSharedPreferences(WALLET_LINK_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LINKED_UID, userId)
            .putString(KEY_LINKED_LAST4, last4)
            .apply()
    }

    fun clearLink(context: Context) {
        context.getSharedPreferences(WALLET_LINK_PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}

/**
 * Verify-first Smilesleep Credit Card checkout section.
 * Never auto-connects: user must enter card number, expiry, and CVV to verify against their live
 * wallet card. If they choose "Save for faster payments", only the non-sensitive link flag and
 * last4 are stored locally so future visits show "Connected with ****{last4}".
 */
@Composable
fun SmilesleepCardVerifySection(
    walletCard: WalletCard?,
    requiredSperx: Long,
    onOpenWallet: () -> Unit,
    onVerifiedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mono = rememberMonoPalette()
    val context = LocalContext.current

    var cardNumberInput by remember { mutableStateOf("") }
    var expiryInput by remember { mutableStateOf("") }
    var cvvInput by remember { mutableStateOf("") }
    var saveForFaster by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val savedLast4 = remember(walletCard?.userId, walletCard?.last4) {
        walletCard?.let { card ->
            val stored = SmilesleepWalletLinkStore.getSavedLast4(context, card.userId)
            if (stored != null && stored == card.last4) stored else null
        }
    }

    var isVerified by remember(walletCard?.userId, savedLast4) {
        mutableStateOf(savedLast4 != null)
    }

    LaunchedEffect(isVerified) {
        onVerifiedChanged(isVerified)
    }

    if (walletCard == null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = mono.card,
            border = BorderStroke(1.dp, mono.divider),
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(mono.pill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreditCard,
                            contentDescription = "No Smilesleep Card",
                            tint = mono.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No Smilesleep Card yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = mono.ink,
                        )
                        Text(
                            text = "Create your digital wallet card in Payment Methods to pay with Sperx.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mono.muted,
                        )
                    }
                }
                Button(
                    onClick = onOpenWallet,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wallet_verify_create_card_button"),
                ) {
                    Text("Open Payment Methods", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = mono.ink,
        unfocusedBorderColor = mono.divider,
        focusedTextColor = mono.ink,
        unfocusedTextColor = mono.ink,
        focusedLabelColor = mono.ink,
        unfocusedLabelColor = mono.muted,
        cursorColor = mono.ink,
    )

    val hasEnough = walletCard.sperxBalance >= requiredSperx

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = mono.card,
        border = BorderStroke(1.dp, if (isVerified) mono.ink.copy(alpha = 0.45f) else mono.divider),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isVerified) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + scaleIn(initialScale = 0.94f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(mono.pill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SmilesleepCardSvgIcon(size = 24.dp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = "Card ****${walletCard.last4}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = mono.ink,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Verified",
                                            tint = Color(0xFF16A34A),
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Text(
                                        text = "Verified Smilesleep Card",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mono.muted,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = mono.pill,
                                border = BorderStroke(1.dp, mono.divider),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        SmilesleepWalletLinkStore.clearLink(context)
                                        isVerified = false
                                        cardNumberInput = ""
                                        expiryInput = ""
                                        cvvInput = ""
                                        errorText = null
                                    }
                                    .testTag("wallet_verify_disconnect_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LinkOff,
                                        contentDescription = "Change card",
                                        tint = mono.ink,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Change",
                                        color = mono.ink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = mono.pill,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = "Sperx balance",
                                        tint = mono.ink,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Available balance",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mono.muted,
                                    )
                                }
                                Text(
                                    text = "${SperxPricingHelper.formatSperx(walletCard.sperxBalance)} Sperx",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (hasEnough) mono.ink else Color(0xFFDC2626),
                                )
                            }
                        }

                        if (!hasEnough) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Need ${SperxPricingHelper.formatSperx(requiredSperx)} Sperx",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFDC2626),
                                )
                                TextButton(
                                    onClick = onOpenWallet,
                                    modifier = Modifier.testTag("wallet_verify_topup_button"),
                                ) {
                                    Text("Top Up Sperx", color = mono.ink, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Verify card",
                        tint = mono.ink,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Verify your Smilesleep Card",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = mono.ink,
                    )
                }
                Text(
                    text = "Enter your card number, expiry date, and CVV to connect your wallet for this payment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mono.muted,
                )

                OutlinedTextField(
                    value = cardNumberInput,
                    onValueChange = { raw ->
                        cardNumberInput = SperxPricingHelper.formatExternalCardNumber(raw)
                        errorText = null
                    },
                    label = { Text("Card Number") },
                    placeholder = { Text("0000 0000 0000 0000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_verify_card_number_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = expiryInput,
                        onValueChange = { raw ->
                            expiryInput = SperxPricingHelper.formatExpiry(raw)
                            errorText = null
                        },
                        label = { Text("Expiry (MM/YY)") },
                        placeholder = { Text("MM/YY") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallet_verify_expiry_input"),
                    )
                    OutlinedTextField(
                        value = cvvInput,
                        onValueChange = { raw ->
                            cvvInput = raw.filter { it.isDigit() }.take(4)
                            errorText = null
                        },
                        label = { Text("CVV") },
                        placeholder = { Text("123") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallet_verify_cvv_input"),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { saveForFaster = !saveForFaster }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = saveForFaster,
                        onCheckedChange = { saveForFaster = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = mono.ink,
                            uncheckedColor = mono.muted,
                            checkmarkColor = mono.accentFg,
                        ),
                    )
                    Text(
                        text = "Save for faster payments on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = mono.ink,
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFDC2626),
                    )
                }

                Button(
                    onClick = {
                        val enteredNum = cardNumberInput.filter { it.isDigit() }
                        val actualNum = walletCard.cardNumber.filter { it.isDigit() }
                        val enteredExp = expiryInput.trim()
                        val actualExp = walletCard.expiry.trim()
                        val enteredCvv = cvvInput.trim()
                        val actualCvv = walletCard.cvv.trim()

                        when {
                            enteredNum.length < 12 || enteredExp.length < 4 || enteredCvv.length < 3 -> {
                                errorText = "Enter your full card number, expiry, and CVV."
                            }
                            enteredNum != actualNum || enteredExp != actualExp || enteredCvv != actualCvv -> {
                                errorText = "Card details do not match your Smilesleep Credit Card."
                            }
                            else -> {
                                errorText = null
                                if (saveForFaster) {
                                    SmilesleepWalletLinkStore.saveLink(context, walletCard.userId, walletCard.last4)
                                }
                                isVerified = true
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = mono.accentBg,
                        contentColor = mono.accentFg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wallet_verify_submit_button"),
                ) {
                    Text("Verify Card", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
