package com.example.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Interactive WhatsApp-style action button rendered beneath a Robo broadcast message.
 * Supports either an internal in-app route (e.g. "explore", "nightly", "arena_events")
 * or a verified external https:// URL.
 */
data class RoboActionButton(
    val label: String,
    val target: String,
    val isExternal: Boolean = target.startsWith("https://"),
) {
    fun normalized(): RoboActionButton? {
        val cleanLabel = label.trim().take(36)
        val cleanTarget = target.trim().take(300)
        if (cleanLabel.isEmpty() || cleanTarget.isEmpty()) return null
        val external = cleanTarget.startsWith("https://")
        return RoboActionButton(
            label = cleanLabel,
            target = cleanTarget,
            isExternal = external,
        )
    }
}

val ROBO_INTERNAL_ROUTE_OPTIONS: List<Pair<String, String>> = listOf(
    "explore" to "Explore Audio",
    "nightly" to "Nightly Stories",
    "arena" to "Chat Arena",
    "ARENA_EVENTS" to "Arena Events",
    "alarm" to "Alarms",
    "prayer" to "Prayer Times",
    "library" to "Library",
    "travel" to "City Travel",
    "wallet" to "Payment Methods",
    "subscription" to "Pro Subscription",
    "SETTINGS_UPDATE" to "App Updates",
    "ai" to "Smilesleep AI",
)

fun roboRouteDisplayLabel(route: String): String {
    val clean = route.trim()
    if (clean.startsWith("https://")) return "Open Link"
    return ROBO_INTERNAL_ROUTE_OPTIONS.firstOrNull { it.first.equals(clean, ignoreCase = true) }?.second
        ?: clean.replaceFirstChar { it.uppercase() }
}

/**
 * Admin-composed Robo broadcast delivered via Firestore (`robo_broadcasts/{broadcastId}`).
 * Users sync broadcasts matching their audience ("all" or matching country code) into the
 * official Robo chat channel (`dm_robo_safety_ai`).
 */
data class RoboBroadcast(
    val id: String = "",
    val message: String = "",
    val imageUrl: String = "",
    val tag: String = "",
    val buttons: List<RoboActionButton> = emptyList(),
    val audienceType: String = AUDIENCE_ALL, // "all" | "country"
    val targetCountryCode: String = "",
    val createdBy: String = "",
    val createdAtMs: Long = 0L,
) {
    fun matchesUser(userCountryCode: String): Boolean {
        if (audienceType == AUDIENCE_ALL) return true
        if (audienceType == AUDIENCE_COUNTRY) {
            val target = targetCountryCode.trim().uppercase()
            val mine = userCountryCode.trim().uppercase()
            return target.isNotEmpty() && mine.isNotEmpty() && target == mine
        }
        return false
    }

    companion object {
        const val AUDIENCE_ALL = "all"
        const val AUDIENCE_COUNTRY = "country"
        const val MAX_BUTTONS = 4

        fun encodeButtonsJson(buttons: List<RoboActionButton>): String {
            val arr = JSONArray()
            buttons.mapNotNull { it.normalized() }.take(MAX_BUTTONS).forEach { clean ->
                arr.put(
                    JSONObject().apply {
                        put("label", clean.label)
                        put("target", clean.target)
                        put("isExternal", clean.isExternal)
                    },
                )
            }
            return arr.toString()
        }

        fun decodeButtonsJson(json: String?): List<RoboActionButton> {
            if (json.isNullOrBlank() || json == "[]") return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length().coerceAtMost(MAX_BUTTONS)) {
                        val o = arr.optJSONObject(i) ?: continue
                        val parsed = RoboActionButton(
                            label = o.optString("label"),
                            target = o.optString("target"),
                            isExternal = o.optBoolean("isExternal", o.optString("target").startsWith("https://")),
                        ).normalized()
                        if (parsed != null) add(parsed)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

/**
 * Admin-composed targeted notification delivered via Firestore (`admin_notifications/{notifId}`).
 * Matched clients record seen IDs locally, persist an in-app notification row, and post a
 * native OS notification (with optional BigPictureStyle when imageUrl is https://).
 */
data class AdminTargetedNotification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val imageUrl: String = "",
    val audienceType: String = AUDIENCE_ALL, // "all" | "user" | "country"
    val targetUid: String = "",
    val targetDisplayName: String = "",
    val targetCountryCode: String = "",
    val createdBy: String = "",
    val createdAtMs: Long = 0L,
) {
    fun matchesUser(userUid: String?, userCountryCode: String): Boolean = when (audienceType) {
        AUDIENCE_ALL -> true
        AUDIENCE_USER -> !userUid.isNullOrBlank() && targetUid.isNotBlank() && targetUid == userUid
        AUDIENCE_COUNTRY -> {
            val target = targetCountryCode.trim().uppercase()
            val mine = userCountryCode.trim().uppercase()
            target.isNotEmpty() && mine.isNotEmpty() && target == mine
        }
        else -> false
    }

    fun audienceSummary(): String = when (audienceType) {
        AUDIENCE_USER -> if (targetDisplayName.isNotBlank()) "User: $targetDisplayName" else "User: ${targetUid.take(8)}…"
        AUDIENCE_COUNTRY -> "Country: ${targetCountryCode.uppercase()}"
        else -> "Everyone"
    }

    companion object {
        const val AUDIENCE_ALL = "all"
        const val AUDIENCE_USER = "user"
        const val AUDIENCE_COUNTRY = "country"
    }
}

/**
 * Global payment availability flags managed by Admin on the Overview tab (`app_config/payment_controls`).
 * Note: Smilesleep Credit Card is ALWAYS enabled and cannot be disabled by design.
 */
data class PaymentControlFlags(
    val onlinePaymentEnabled: Boolean = true,
    val localPaymentEnabled: Boolean = true,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = "",
) {
    val smilesleepCardEnabled: Boolean get() = true

    fun canUseAnyExternalPayment(): Boolean = onlinePaymentEnabled || localPaymentEnabled

    fun isMethodAllowed(methodLabel: String): Boolean {
        val m = methodLabel.trim()
        if (m.contains("Smilesleep", ignoreCase = true)) return true
        return if (isLocalCheckoutMethod(m)) localPaymentEnabled else onlinePaymentEnabled
    }

    fun toJson(): String = JSONObject().apply {
        put("onlinePaymentEnabled", onlinePaymentEnabled)
        put("localPaymentEnabled", localPaymentEnabled)
        put("updatedAtMs", updatedAtMs)
        put("updatedBy", updatedBy)
    }.toString()

    companion object {
        fun isLocalCheckoutMethod(methodLabel: String): Boolean {
            val lower = methodLabel.trim().lowercase()
            return lower.contains("bkash") ||
                lower.contains("nagad") ||
                lower.contains("rocket") ||
                lower.contains("upay") ||
                lower.contains("upi") ||
                lower.contains("paytm") ||
                lower.contains("phonepe") ||
                lower.contains("easypaisa") ||
                lower.contains("jazzcash") ||
                lower.contains("vodafone") ||
                lower.contains("instapay") ||
                lower.contains("fawry") ||
                lower.contains("mada") ||
                lower.contains("stc") ||
                lower.contains("gopay") ||
                lower.contains("ovo") ||
                lower.contains("dana") ||
                lower.contains("grab") ||
                lower.contains("gcash") ||
                lower.contains("maya") ||
                lower.contains("google pay") ||
                lower.contains("apple pay") ||
                lower.contains("local")
        }

        fun fromJson(json: String?): PaymentControlFlags {
            if (json.isNullOrBlank()) return PaymentControlFlags()
            return runCatching {
                val o = JSONObject(json)
                PaymentControlFlags(
                    onlinePaymentEnabled = o.optBoolean("onlinePaymentEnabled", true),
                    localPaymentEnabled = o.optBoolean("localPaymentEnabled", true),
                    updatedAtMs = o.optLong("updatedAtMs", 0L),
                    updatedBy = o.optString("updatedBy", ""),
                )
            }.getOrDefault(PaymentControlFlags())
        }
    }
}
