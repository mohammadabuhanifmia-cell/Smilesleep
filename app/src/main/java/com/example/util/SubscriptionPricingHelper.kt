package com.example.util

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale
import java.util.TimeZone

data class PaymentBadgeSpec(
    val id: String,
    val label: String,
    val bgHex: Long,
    val fgHex: Long,
    val iconUrl: String? = null,
)

data class CountryPricing(
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val currencySymbol: String,
    val monthlyShort: String,
    val monthlyFullLabel: String,
    val lifetimeShort: String,
    val lifetimeFullLabel: String,
    val creditPackShort: String,
    val creditPackFullLabel: String,
    val monthlyPromoTag: String,
    val lifetimePromoTag: String,
    val acceptedBadges: List<PaymentBadgeSpec>,
    val checkoutMethods: List<String>,
)

object SubscriptionPricingHelper {
    const val ICON_BKASH_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqdrO6Ni1nk5IFexAZGVLOfm06Q7ta8TWnCvyp"
    const val ICON_PAY_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq64yZy60ctDLClpg57WVnIzUFZSmRX9Oajwfq"
    const val ICON_NAGAD_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqhPYk1T6fHcGxtLuykg1QNnlP4zpwBDAUWqR3"
    const val ICON_VISA_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqHTYfH6qtvohC1dHYk3OMSRZzXDUPWric9gmV"
    const val ICON_ROCKET_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqCVFy0HLgV2NK9pT0tZXOJ5WFos18zvBm74dR"
    const val ICON_MASTERCARD_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqf0qQ4EgjPMRyXtCLOSaN2HpsVxZI17iKoT0J"
    const val ICON_SMILESLEEP_CARD_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqhH8mys6fHcGxtLuykg1QNnlP4zpwBDAUWqR3"
    const val ICON_ONLINE_PAYMENT_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqoGaXCCDI9gpPCKZY2vnb3oVdhOiW7LmEeGQj"
    const val PRO_BADGE_SVG_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqo1c3teDI9gpPCKZY2vnb3oVdhOiW7LmEeGQj"
    const val PRO_SUBSCRIBED_ICON_SVG_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq87BcsIX3JHnGuyUwQ91lBfoW5vit0a2eYRm7"
    const val SCREEN_TIME_ILLUSTRATION_URL = "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqZVgoFW1NgzMR61tIupXaGxl7VbZfKsQCYwOF"

    private val BADGE_BKASH = PaymentBadgeSpec("bkash", "bKash", 0xFFE2136E, 0xFFFFFFFF, ICON_BKASH_URL)
    private val BADGE_NAGAD = PaymentBadgeSpec("nagad", "Nagad", 0xFFF6921E, 0xFFFFFFFF, ICON_NAGAD_URL)
    private val BADGE_ROCKET = PaymentBadgeSpec("rocket", "Rocket", 0xFF8C3494, 0xFFFFFFFF, ICON_ROCKET_URL)
    private val BADGE_UPI = PaymentBadgeSpec("upi", "UPI", 0xFF097939, 0xFFFFFFFF)
    private val BADGE_EASYPAISA = PaymentBadgeSpec("easypaisa", "Easypaisa", 0xFF00A859, 0xFFFFFFFF)
    private val BADGE_MADA = PaymentBadgeSpec("mada", "mada", 0xFF0085CA, 0xFFFFFFFF)
    private val BADGE_GOPAY = PaymentBadgeSpec("gopay", "GoPay", 0xFF00AED6, 0xFFFFFFFF)
    private val BADGE_VISA = PaymentBadgeSpec("visa", "VISA", 0xFF1A1F71, 0xFFFFFFFF, ICON_VISA_URL)
    private val BADGE_MC = PaymentBadgeSpec("mc", "Mastercard", 0xFFEB001B, 0xFFFFFFFF, ICON_MASTERCARD_URL)
    private val BADGE_AMEX = PaymentBadgeSpec("amex", "AMEX", 0xFF2E77BC, 0xFFFFFFFF)
    private val BADGE_GPAY = PaymentBadgeSpec("gpay", "G Pay", 0xFF4285F4, 0xFFFFFFFF, ICON_PAY_URL)

    fun iconUrlForMethod(methodName: String): String? {
        val m = methodName.lowercase(Locale.US)
        return when {
            m.contains("smilesleep") -> ICON_SMILESLEEP_CARD_URL
            m.contains("bkash") -> ICON_BKASH_URL
            m.contains("nagad") -> ICON_NAGAD_URL
            m.contains("rocket") -> ICON_ROCKET_URL
            m.contains("visa") -> ICON_VISA_URL
            m.contains("mastercard") || m.contains("master card") -> ICON_MASTERCARD_URL
            m.contains("google pay") || m.contains("gpay") || m == "pay" -> ICON_PAY_URL
            m.contains("credit / debit") || m.contains("credit/debit") -> ICON_VISA_URL
            else -> null
        }
    }

    val SUPPORTED_COUNTRIES: List<CountryPricing> = listOf(
        CountryPricing(
            countryCode = "BD",
            countryName = "Bangladesh",
            flagEmoji = "🇧🇩",
            currencySymbol = "৳",
            monthlyShort = "৳100",
            monthlyFullLabel = "৳100 / month",
            lifetimeShort = "৳450",
            lifetimeFullLabel = "৳450 One-Time",
            creditPackShort = "৳50",
            creditPackFullLabel = "100 Credits • ৳50",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 62%",
            acceptedBadges = listOf(BADGE_BKASH, BADGE_NAGAD, BADGE_ROCKET, BADGE_VISA, BADGE_MC, BADGE_GPAY),
            checkoutMethods = listOf("bKash", "Nagad", "Rocket", "Credit / Debit Card", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "IN",
            countryName = "India",
            flagEmoji = "🇮🇳",
            currencySymbol = "₹",
            monthlyShort = "₹79",
            monthlyFullLabel = "₹79 / month",
            lifetimeShort = "₹399",
            lifetimeFullLabel = "₹399 One-Time",
            creditPackShort = "₹45",
            creditPackFullLabel = "100 Credits • ₹45",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 58%",
            acceptedBadges = listOf(BADGE_UPI, BADGE_GPAY, BADGE_VISA, BADGE_MC),
            checkoutMethods = listOf("UPI / PhonePe", "Google Pay", "Credit / Debit Card"),
        ),
        CountryPricing(
            countryCode = "PK",
            countryName = "Pakistan",
            flagEmoji = "🇵🇰",
            currencySymbol = "Rs ",
            monthlyShort = "Rs 290",
            monthlyFullLabel = "Rs 290 / month",
            lifetimeShort = "Rs 1,290",
            lifetimeFullLabel = "Rs 1,290 One-Time",
            creditPackShort = "Rs 140",
            creditPackFullLabel = "100 Credits • Rs 140",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 63%",
            acceptedBadges = listOf(BADGE_EASYPAISA, BADGE_VISA, BADGE_MC, BADGE_GPAY),
            checkoutMethods = listOf("Easypaisa / JazzCash", "Credit / Debit Card", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "SA",
            countryName = "Saudi Arabia",
            flagEmoji = "🇸🇦",
            currencySymbol = "SAR ",
            monthlyShort = "SAR 5",
            monthlyFullLabel = "SAR 5 / month",
            lifetimeShort = "SAR 25",
            lifetimeFullLabel = "SAR 25 One-Time",
            creditPackShort = "SAR 2",
            creditPackFullLabel = "100 Credits • SAR 2",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 58%",
            acceptedBadges = listOf(BADGE_MADA, BADGE_VISA, BADGE_MC, BADGE_GPAY),
            checkoutMethods = listOf("mada Card", "Visa / Mastercard", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "AE",
            countryName = "UAE",
            flagEmoji = "🇦🇪",
            currencySymbol = "AED ",
            monthlyShort = "AED 5",
            monthlyFullLabel = "AED 5 / month",
            lifetimeShort = "AED 25",
            lifetimeFullLabel = "AED 25 One-Time",
            creditPackShort = "AED 2",
            creditPackFullLabel = "100 Credits • AED 2",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 58%",
            acceptedBadges = listOf(BADGE_VISA, BADGE_MC, BADGE_AMEX, BADGE_GPAY),
            checkoutMethods = listOf("Credit / Debit Card", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "ID",
            countryName = "Indonesia",
            flagEmoji = "🇮🇩",
            currencySymbol = "Rp ",
            monthlyShort = "Rp 19k",
            monthlyFullLabel = "Rp 19.000 / month",
            lifetimeShort = "Rp 79k",
            lifetimeFullLabel = "Rp 79.000 One-Time",
            creditPackShort = "Rp 8k",
            creditPackFullLabel = "100 Credits • Rp 8.000",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 65%",
            acceptedBadges = listOf(BADGE_GOPAY, BADGE_VISA, BADGE_MC, BADGE_GPAY),
            checkoutMethods = listOf("GoPay / Dana", "Credit / Debit Card", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "MY",
            countryName = "Malaysia",
            flagEmoji = "🇲🇾",
            currencySymbol = "RM ",
            monthlyShort = "RM 5",
            monthlyFullLabel = "RM 5 / month",
            lifetimeShort = "RM 24",
            lifetimeFullLabel = "RM 24 One-Time",
            creditPackShort = "RM 2.50",
            creditPackFullLabel = "100 Credits • RM 2.50",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 60%",
            acceptedBadges = listOf(BADGE_VISA, BADGE_MC, BADGE_GPAY),
            checkoutMethods = listOf("Credit / Debit Card", "Touch 'n Go / FPX", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "GB",
            countryName = "United Kingdom",
            flagEmoji = "🇬🇧",
            currencySymbol = "£",
            monthlyShort = "£1.29",
            monthlyFullLabel = "£1.29 / month",
            lifetimeShort = "£5.99",
            lifetimeFullLabel = "£5.99 One-Time",
            creditPackShort = "£0.49",
            creditPackFullLabel = "100 Credits • £0.49",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 61%",
            acceptedBadges = listOf(BADGE_VISA, BADGE_MC, BADGE_AMEX, BADGE_GPAY),
            checkoutMethods = listOf("Credit / Debit Card", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "EU",
            countryName = "Europe",
            flagEmoji = "🇪🇺",
            currencySymbol = "€",
            monthlyShort = "€1.39",
            monthlyFullLabel = "€1.39 / month",
            lifetimeShort = "€6.49",
            lifetimeFullLabel = "€6.49 One-Time",
            creditPackShort = "€0.55",
            creditPackFullLabel = "100 Credits • €0.55",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 61%",
            acceptedBadges = listOf(BADGE_VISA, BADGE_MC, BADGE_AMEX, BADGE_GPAY),
            checkoutMethods = listOf("Credit / Debit Card", "Google Pay"),
        ),
        CountryPricing(
            countryCode = "US",
            countryName = "United States",
            flagEmoji = "🇺🇸",
            currencySymbol = "$",
            monthlyShort = "$1.49",
            monthlyFullLabel = "$1.49 / month",
            lifetimeShort = "$6.99",
            lifetimeFullLabel = "$6.99 One-Time",
            creditPackShort = "$0.59",
            creditPackFullLabel = "100 Credits • $0.59",
            monthlyPromoTag = "100 AI Credits/mo",
            lifetimePromoTag = "Best Value • Save 61%",
            acceptedBadges = listOf(BADGE_VISA, BADGE_MC, BADGE_AMEX, BADGE_GPAY),
            checkoutMethods = listOf("Credit / Debit Card", "Google Pay"),
        ),
    )

    private val EURO_CODES = setOf(
        "DE", "FR", "IT", "ES", "NL", "BE", "AT", "PT", "IE", "FI", "GR", "SK", "SI", "EE", "LV", "LT", "LU", "MT", "CY", "HR",
    )

    fun detectCountryCode(context: Context): String {
        val tm = runCatching { context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager }.getOrNull()
        val netIso = tm?.networkCountryIso?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 }
        val simIso = tm?.simCountryIso?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 }
        val localeIso = Locale.getDefault().country.trim().uppercase(Locale.US).takeIf { it.length == 2 }
        val tzId = TimeZone.getDefault().id
        val tzIso = when (tzId) {
            "Asia/Dhaka", "Asia/Dacca" -> "BD"
            "Asia/Kolkata", "Asia/Calcutta" -> "IN"
            "Asia/Karachi" -> "PK"
            "Asia/Riyadh" -> "SA"
            "Asia/Dubai" -> "AE"
            "Asia/Jakarta", "Asia/Makassar", "Asia/Jayapura" -> "ID"
            "Asia/Kuala_Lumpur", "Asia/Kuching" -> "MY"
            "Europe/London" -> "GB"
            else -> if (tzId.startsWith("Europe/")) "EU" else null
        }

        val raw = netIso ?: simIso ?: tzIso ?: localeIso ?: "US"
        return when {
            raw in EURO_CODES -> "EU"
            SUPPORTED_COUNTRIES.any { it.countryCode == raw } -> raw
            tzIso != null -> tzIso
            else -> "US"
        }
    }

    fun pricingFor(countryCode: String?): CountryPricing {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        return when {
            code in EURO_CODES -> SUPPORTED_COUNTRIES.first { it.countryCode == "EU" }
            else -> SUPPORTED_COUNTRIES.firstOrNull { it.countryCode == code }
                ?: SUPPORTED_COUNTRIES.first { it.countryCode == "US" }
        }
    }
}
