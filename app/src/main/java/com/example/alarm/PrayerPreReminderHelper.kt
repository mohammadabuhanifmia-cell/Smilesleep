package com.example.alarm

import com.example.util.PrayerName
import java.util.Locale

enum class PreReminderLanguage(
    val code: String,
    val label: String,
    val shortLabel: String,
) {
    AUTO("auto", "Auto (Location)", "Auto"),
    BENGALI("bn", "বাংলা (Bengali)", "বাংলা"),
    ENGLISH("en", "English", "EN"),
    ARABIC("ar", "العربية (Arabic)", "عربي"),
    URDU("ur", "اردو (Urdu)", "اردو"),
    INDONESIAN("id", "Bahasa Indonesia", "ID");

    companion object {
        fun fromCode(code: String?): PreReminderLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BENGALI
    }
}

data class PreReminderContent(
    val title: String,
    val message: String,
    val ttsLocale: Locale,
    val languageCode: String,
)

object PrayerPreReminderHelper {

    fun resolveLanguageCode(preferredCode: String, locationLabel: String): String {
        val pref = preferredCode.trim().lowercase(Locale.US)
        if (pref != "auto" && PreReminderLanguage.entries.any { it.code == pref }) {
            return pref
        }
        val loc = locationLabel.lowercase(Locale.US)
        return when {
            listOf("dhaka", "chittagong", "chattogram", "sylhet", "rajshahi", "khulna", "barisal", "rangpur", "mymensingh", "bangladesh", "kolkata", "west bengal", "india")
                .any { loc.contains(it) } -> "bn"
            listOf("makkah", "mecca", "madinah", "medina", "riyadh", "jeddah", "dubai", "abu dhabi", "doha", "kuwait", "cairo", "amman", "saudi", "uae", "qatar", "egypt")
                .any { loc.contains(it) } -> "ar"
            listOf("karachi", "lahore", "islamabad", "peshawar", "quetta", "pakistan")
                .any { loc.contains(it) } -> "ur"
            listOf("jakarta", "surabaya", "bandung", "medan", "indonesia", "kuala lumpur", "malaysia")
                .any { loc.contains(it) } -> "id"
            Locale.getDefault().language == "bn" -> "bn"
            Locale.getDefault().language == "ar" -> "ar"
            Locale.getDefault().language == "ur" -> "ur"
            Locale.getDefault().language == "id" -> "id"
            else -> "en"
        }
    }

    fun buildContent(
        prayer: PrayerName,
        minutesBefore: Int,
        preferredLangCode: String,
        locationLabel: String,
    ): PreReminderContent {
        val mins = minutesBefore.coerceIn(1, 60)
        val lang = resolveLanguageCode(preferredLangCode, locationLabel)
        return when (lang) {
            "bn" -> {
                val bnMins = toBengaliDigits(mins)
                val (bnName, bnPossessive) = when (prayer) {
                    PrayerName.FAJR -> "ফজর" to "ফজরের"
                    PrayerName.DHUHR -> "যোহর" to "জোহরের"
                    PrayerName.ASR -> "আসর" to "আসরের"
                    PrayerName.MAGHRIB -> "মাগরিব" to "মাগরিবের"
                    PrayerName.ISHA -> "এশা" to "এশার"
                    PrayerName.SUNRISE -> "সূর্যোদয়" to "সূর্যোদয়ের"
                }
                PreReminderContent(
                    title = "${prayer.englishName} ($bnName) • আর $bnMins মিনিট বাকি",
                    message = "$bnPossessive নামাজের আর $bnMins মিনিট বাকি আছে, অনুগ্রহ করে নামাজের জন্য প্রস্তুতি নিন।",
                    ttsLocale = Locale("bn", "BD"),
                    languageCode = "bn",
                )
            }
            "ar" -> {
                val msg = "بقي $mins دقيقة على صلاة ${prayer.arabicName}، يرجى الاستعداد للصلاة."
                PreReminderContent(
                    title = "${prayer.englishName} (${prayer.arabicName}) • $mins min left",
                    message = msg,
                    ttsLocale = Locale("ar"),
                    languageCode = "ar",
                )
            }
            "ur" -> {
                val urName = when (prayer) {
                    PrayerName.FAJR -> "فجر"
                    PrayerName.DHUHR -> "ظہر"
                    PrayerName.ASR -> "عصر"
                    PrayerName.MAGHRIB -> "مغرب"
                    PrayerName.ISHA -> "عشاء"
                    PrayerName.SUNRISE -> "طلوع آفتاب"
                }
                PreReminderContent(
                    title = "${prayer.englishName} ($urName) • $mins منٹ باقی",
                    message = "$urName کی نماز میں $mins منٹ باقی ہیں، برائے مہربانی نماز کی تیاری کریں۔",
                    ttsLocale = Locale("ur", "PK"),
                    languageCode = "ur",
                )
            }
            "id" -> {
                PreReminderContent(
                    title = "${prayer.englishName} • $mins menit lagi",
                    message = "Waktu sholat ${prayer.englishName} tinggal $mins menit lagi, silakan bersiap untuk menunaikan sholat.",
                    ttsLocale = Locale("id", "ID"),
                    languageCode = "id",
                )
            }
            else -> {
                PreReminderContent(
                    title = "${prayer.englishName} Prayer in $mins minutes",
                    message = "$mins minutes left until ${prayer.englishName} prayer. Please prepare for salah.",
                    ttsLocale = Locale.ENGLISH,
                    languageCode = "en",
                )
            }
        }
    }

    private fun toBengaliDigits(value: Int): String {
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        return value.toString().map { ch ->
            if (ch in '0'..'9') bnDigits[ch - '0'] else ch
        }.joinToString("")
    }
}
