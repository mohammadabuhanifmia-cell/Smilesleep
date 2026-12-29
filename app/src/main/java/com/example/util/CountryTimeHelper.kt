package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Maps ISO-2 country codes to their primary IANA timezone and formats live local time.
 */
object CountryTimeHelper {
    private val COUNTRY_TIMEZONES = mapOf(
        "AE" to "Asia/Dubai",
        "AF" to "Asia/Kabul",
        "AR" to "America/Argentina/Buenos_Aires",
        "AT" to "Europe/Vienna",
        "AU" to "Australia/Sydney",
        "AZ" to "Asia/Baku",
        "BD" to "Asia/Dhaka",
        "BE" to "Europe/Brussels",
        "BH" to "Asia/Bahrain",
        "BR" to "America/Sao_Paulo",
        "CA" to "America/Toronto",
        "CH" to "Europe/Zurich",
        "CL" to "America/Santiago",
        "CN" to "Asia/Shanghai",
        "CO" to "America/Bogota",
        "CZ" to "Europe/Prague",
        "DE" to "Europe/Berlin",
        "DK" to "Europe/Copenhagen",
        "DZ" to "Africa/Algiers",
        "EG" to "Africa/Cairo",
        "ES" to "Europe/Madrid",
        "FI" to "Europe/Helsinki",
        "FR" to "Europe/Paris",
        "GB" to "Europe/London",
        "GH" to "Africa/Accra",
        "GR" to "Europe/Athens",
        "HK" to "Asia/Hong_Kong",
        "HU" to "Europe/Budapest",
        "ID" to "Asia/Jakarta",
        "IE" to "Europe/Dublin",
        "IL" to "Asia/Jerusalem",
        "IN" to "Asia/Kolkata",
        "IQ" to "Asia/Baghdad",
        "IR" to "Asia/Tehran",
        "IT" to "Europe/Rome",
        "JO" to "Asia/Amman",
        "JP" to "Asia/Tokyo",
        "KE" to "Africa/Nairobi",
        "KR" to "Asia/Seoul",
        "KW" to "Asia/Kuwait",
        "KZ" to "Asia/Almaty",
        "LB" to "Asia/Beirut",
        "LK" to "Asia/Colombo",
        "MA" to "Africa/Casablanca",
        "MX" to "America/Mexico_City",
        "MY" to "Asia/Kuala_Lumpur",
        "NG" to "Africa/Lagos",
        "NL" to "Europe/Amsterdam",
        "NO" to "Europe/Oslo",
        "NP" to "Asia/Kathmandu",
        "NZ" to "Pacific/Auckland",
        "OM" to "Asia/Muscat",
        "PE" to "America/Lima",
        "PH" to "Asia/Manila",
        "PK" to "Asia/Karachi",
        "PL" to "Europe/Warsaw",
        "PT" to "Europe/Lisbon",
        "QA" to "Asia/Qatar",
        "RO" to "Europe/Bucharest",
        "RU" to "Europe/Moscow",
        "SA" to "Asia/Riyadh",
        "SD" to "Africa/Khartoum",
        "SE" to "Europe/Stockholm",
        "SG" to "Asia/Singapore",
        "SY" to "Asia/Damascus",
        "TH" to "Asia/Bangkok",
        "TN" to "Africa/Tunis",
        "TR" to "Europe/Istanbul",
        "TW" to "Asia/Taipei",
        "UA" to "Europe/Kyiv",
        "UK" to "Europe/London",
        "US" to "America/New_York",
        "UZ" to "Asia/Tashkent",
        "VE" to "America/Caracas",
        "VN" to "Asia/Ho_Chi_Minh",
        "YE" to "Asia/Aden",
        "ZA" to "Africa/Johannesburg",
    )

    fun timeZoneForCountry(countryCode: String): TimeZone {
        val normalized = countryCode.trim().uppercase(Locale.US)
        val id = COUNTRY_TIMEZONES[normalized]
        return if (id != null) {
            TimeZone.getTimeZone(id)
        } else {
            TimeZone.getDefault()
        }
    }

    fun formatLocalTime(countryCode: String, nowMs: Long = System.currentTimeMillis()): String {
        val tz = timeZoneForCountry(countryCode)
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault()).apply {
            timeZone = tz
        }
        return sdf.format(Date(nowMs))
    }
}
