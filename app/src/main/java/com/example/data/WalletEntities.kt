package com.example.data

const val WALLET_CARD_CREATION_GIF_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqCE6halLgV2NK9pT0tZXOJ5WFos18zvBm74dR"

const val WALLET_CARD_INTRO_ANIM_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqb4GKI7rgIYXwRCu39mrqzvDc2GH4TPMJS8al"

val WALLET_CARD_GUIDE_SLIDES: List<String> = listOf(
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqPhJEbIQTAO56xUK3EjoYLbBiqvzHhQpyFtIs",
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqxkIsiKhDGXkdZWhfYC5gvsIyuQJOteT7SFj6",
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqLeZwwWogT7Me34H1vPOVAjoqmRfywcDtCdNI",
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqeC4o2WPL2npbFZHYi74gc93jvEGk8VzfDIul",
)

data class WalletCard(
    val userId: String = "",
    val holderName: String = "",
    val cardNumber: String = "",
    val cvv: String = "",
    val expiry: String = "",
    val sperxBalance: Long = 0L,
    val lockType: String = "pin", // "pin" or "password"
    val lockSalt: String = "",
    val lockHash: String = "",
    val faceEnabled: Boolean = false,
    val fingerprintEnabled: Boolean = false,
    val privacyAccepted: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val last4: String
        get() = cardNumber.filter { it.isDigit() }.takeLast(4).ifBlank { "0000" }

    val formattedNumber: String
        get() {
            val digits = cardNumber.filter { it.isDigit() }
            if (digits.length < 4) return cardNumber
            return digits.chunked(4).joinToString(" ")
        }

    val maskedNumber: String
        get() = "•••• •••• •••• $last4"
}

data class WalletTransaction(
    val id: String = "",
    val userId: String = "",
    val txCode: String = "",
    val txType: String = "topup", // "topup", "gift_purchase", "refund"
    val title: String = "",
    val paymentMethodLabel: String = "",
    val previousBalance: Long = 0L,
    val amountDelta: Long = 0L,
    val newBalance: Long = 0L,
    val totalPaidLabel: String = "",
    val currencyCode: String = "USD",
    val relatedGiftId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val isTopUp: Boolean get() = txType == "topup" || amountDelta > 0L
}

/**
 * Saved external payment card metadata for faster online checkout.
 * Note: Raw CVV is never persisted in Firestore.
 */
data class SavedPaymentCard(
    val id: String = "",
    val userId: String = "",
    val holderName: String = "",
    val last4: String = "",
    val brand: String = "Card",
    val expiry: String = "",
    val maskedNumber: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class SperxReceiptData(
    val txCode: String,
    val holderName: String,
    val paymentMethodLabel: String,
    val timestampMs: Long,
    val previousBalance: Long,
    val sperxBought: Long,
    val newBalance: Long,
    val totalPaidLabel: String,
)
