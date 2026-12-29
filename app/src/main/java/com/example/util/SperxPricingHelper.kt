package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class SperxCurrencyRate(
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val currencyCode: String,
    val currencySymbol: String,
    val unitPricePerSperx: Double,
    val symbolAfter: Boolean = false,
    val checkoutMethods: List<String>,
)

/**
 * Consistent Sperx exchange pricing across all countries.
 * Anchored to the exact rates specified by the product:
 *  - 1 Sperx = 2 BDT (Bangladeshi Taka)
 *  - 1 Sperx = 4 EGP (Egyptian Pound)
 * All other currencies derive proportionally from that anchor.
 */
object SperxPricingHelper {
    val QUICK_TOPUP_AMOUNTS: List<Long> = listOf(10L, 20L, 50L, 100L, 1000L)

    val SUPPORTED_RATES: List<SperxCurrencyRate> = listOf(
        SperxCurrencyRate(
            countryCode = "BD",
            countryName = "Bangladesh",
            flagEmoji = "🇧🇩",
            currencyCode = "BDT",
            currencySymbol = "৳",
            unitPricePerSperx = 2.0,
            checkoutMethods = listOf("bKash", "Nagad", "Rocket", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "EG",
            countryName = "Egypt",
            flagEmoji = "🇪🇬",
            currencyCode = "EGP",
            currencySymbol = "EGP ",
            unitPricePerSperx = 4.0,
            checkoutMethods = listOf("Vodafone Cash", "InstaPay", "Fawry", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "US",
            countryName = "United States",
            flagEmoji = "🇺🇸",
            currencyCode = "USD",
            currencySymbol = "$",
            unitPricePerSperx = 0.017,
            checkoutMethods = listOf("Google Pay", "Apple Pay / Wallet", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "IN",
            countryName = "India",
            flagEmoji = "🇮🇳",
            currencyCode = "INR",
            currencySymbol = "₹",
            unitPricePerSperx = 1.4,
            checkoutMethods = listOf("UPI / PhonePe", "Google Pay", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "PK",
            countryName = "Pakistan",
            flagEmoji = "🇵🇰",
            currencyCode = "PKR",
            currencySymbol = "Rs ",
            unitPricePerSperx = 4.7,
            checkoutMethods = listOf("Easypaisa", "JazzCash", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "SA",
            countryName = "Saudi Arabia",
            flagEmoji = "🇸🇦",
            currencyCode = "SAR",
            currencySymbol = "SAR ",
            unitPricePerSperx = 0.064,
            checkoutMethods = listOf("mada Card", "STC Pay", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "AE",
            countryName = "UAE",
            flagEmoji = "🇦🇪",
            currencyCode = "AED",
            currencySymbol = "AED ",
            unitPricePerSperx = 0.062,
            checkoutMethods = listOf("Google Pay", "Careem Pay", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "ID",
            countryName = "Indonesia",
            flagEmoji = "🇮🇩",
            currencyCode = "IDR",
            currencySymbol = "Rp ",
            unitPricePerSperx = 270.0,
            checkoutMethods = listOf("GoPay", "Dana", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "MY",
            countryName = "Malaysia",
            flagEmoji = "🇲🇾",
            currencyCode = "MYR",
            currencySymbol = "RM ",
            unitPricePerSperx = 0.075,
            checkoutMethods = listOf("Touch 'n Go", "FPX", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "GB",
            countryName = "United Kingdom",
            flagEmoji = "🇬🇧",
            currencyCode = "GBP",
            currencySymbol = "£",
            unitPricePerSperx = 0.013,
            checkoutMethods = listOf("Google Pay", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
        SperxCurrencyRate(
            countryCode = "EU",
            countryName = "Europe",
            flagEmoji = "🇪🇺",
            currencyCode = "EUR",
            currencySymbol = "€",
            unitPricePerSperx = 0.016,
            checkoutMethods = listOf("Google Pay", "SEPA / iDEAL", "Smilesleep Credit Card", "Credit / Debit Card"),
        ),
    )

    fun rateForCountry(countryCode: String?): SperxCurrencyRate {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        return SUPPORTED_RATES.firstOrNull { it.countryCode == code }
            ?: SUPPORTED_RATES.first { it.countryCode == "US" }
    }

    fun totalPrice(sperxAmount: Long, rate: SperxCurrencyRate): Double {
        return sperxAmount.coerceAtLeast(0L) * rate.unitPricePerSperx
    }

    fun formatTotal(sperxAmount: Long, rate: SperxCurrencyRate): String {
        val total = totalPrice(sperxAmount, rate)
        val symbols = DecimalFormatSymbols(Locale.US)
        val formatted = when {
            rate.currencyCode in setOf("BDT", "EGP", "INR", "PKR", "IDR") -> {
                if (total >= 100.0 || total % 1.0 == 0.0) {
                    DecimalFormat("#,##0", symbols).format(total)
                } else {
                    DecimalFormat("#,##0.##", symbols).format(total)
                }
            }
            else -> DecimalFormat("#,##0.00", symbols).format(total)
        }
        return if (rate.symbolAfter) "$formatted ${rate.currencySymbol.trim()}" else "${rate.currencySymbol}$formatted"
    }

    fun formatUnitRate(rate: SperxCurrencyRate): String {
        return "1 Sperx = ${formatTotal(1L, rate)}"
    }

    fun formatSperx(amount: Long): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        return DecimalFormat("#,##0", symbols).format(amount)
    }

    /**
     * Exact Sperx prices for Pro Gifts derived cleanly from the base rates:
     *  - Monthly Pro: 50 Sperx (৳100 / EGP 200 / ~$0.85-$1.49 tier)
     *  - Lifetime Pro: 225 Sperx (৳450 / EGP 900)
     */
    fun giftSperxCost(planType: String): Long {
        return if (planType == "lifetime") 225L else 50L
    }

    fun detectCardBrand(numberDigits: String): String {
        val d = numberDigits.filter { it.isDigit() }
        return when {
            d.startsWith("4") -> "Visa"
            d.startsWith("5") || d.startsWith("2") -> "Mastercard"
            d.startsWith("34") || d.startsWith("37") -> "Amex"
            d.startsWith("6") -> "Discover"
            else -> "Card"
        }
    }

    fun formatExternalCardNumber(raw: String): String {
        return raw.filter { it.isDigit() }.take(16).chunked(4).joinToString(" ")
    }

    fun formatExpiry(raw: String): String {
        val digits = raw.filter { it.isDigit() }.take(4)
        return if (digits.length <= 2) digits else "${digits.substring(0, 2)}/${digits.substring(2)}"
    }
}
