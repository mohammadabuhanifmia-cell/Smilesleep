package com.example.data

import android.content.Context
import com.example.util.CountryCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

data class CountryLandmarkInfo(
    val countryName: String,
    val landmarkName: String,
    val imageUrl: String?,
    val sourceUrl: String?,
)

data class CountryCommunicationRules(
    val countryName: String,
    val reviewedAsOf: String,
    val languages: List<String>,
    val communicationEtiquette: List<String>,
    val onlineChatGuidance: List<String>,
    val restrictedSpeechCategories: List<String>,
    val slangNotes: String,
    val riskNote: String,
    val sourceQuality: String,
)

object CountryInfoCatalog {
    @Volatile
    private var rulesByKey: Map<String, CountryCommunicationRules>? = null

    @Volatile
    private var landmarksByKey: Map<String, CountryLandmarkInfo>? = null

    private val isoAliases: Map<String, List<String>> = mapOf(
        "TR" to listOf("turkiye", "turkey"),
        "CI" to listOf("cote d'ivoire", "cote divoire", "ivory coast"),
        "CD" to listOf("democratic republic of the congo", "dr congo", "congo-kinshasa"),
        "CG" to listOf("republic of the congo", "congo", "congo-brazzaville"),
        "KP" to listOf("north korea", "democratic people's republic of korea"),
        "KR" to listOf("south korea", "republic of korea"),
        "GB" to listOf("united kingdom", "great britain", "uk"),
        "UK" to listOf("united kingdom", "great britain", "uk"),
        "US" to listOf("united states", "united states of america", "usa"),
        "CZ" to listOf("czechia", "czech republic"),
        "PS" to listOf("palestine", "state of palestine", "palestinian territories"),
        "VA" to listOf("vatican city", "holy see"),
        "CV" to listOf("cabo verde", "cape verde"),
        "SZ" to listOf("eswatini", "swaziland"),
        "ST" to listOf("sao tome and principe"),
        "TL" to listOf("timor-leste", "east timor"),
        "MM" to listOf("myanmar", "burma"),
        "BN" to listOf("brunei", "brunei darussalam"),
        "LA" to listOf("laos", "lao pdr"),
        "SY" to listOf("syria", "syrian arab republic"),
        "IR" to listOf("iran", "islamic republic of iran"),
        "VE" to listOf("venezuela"),
        "BO" to listOf("bolivia"),
        "TZ" to listOf("tanzania"),
        "RU" to listOf("russia", "russian federation"),
        "FM" to listOf("micronesia"),
        "MK" to listOf("north macedonia"),
        "MD" to listOf("moldova"),
        "AE" to listOf("united arab emirates", "uae"),
        "SA" to listOf("saudi arabia", "kingdom of saudi arabia"),
        "VN" to listOf("vietnam", "viet nam"),
        "TW" to listOf("taiwan"),
    )

    private val invalidLandmarkKeywords = listOf(
        "logo",
        "coat_of_arms",
        "coat of arms",
        "flag_of",
        "map_of",
        "_map.",
        "percent_population",
        "percent_of_christians",
        "population_of_",
        "diaspora",
        "clapperboard",
        "empiretheatres",
        "civil_war",
        "battle_of_",
        "orrin_hatch",
        "chadwick_boseman",
        "grace_kelly",
        "willa_shalit",
        "hinduism_percent",
        "hodges_cape-good-hope",
        "wimpy",
        "johnny_rockets",
        "mtn_2022",
        "besiktasjk",
        "army_of_the_republic",
        "redshirt",
        "locationwestpapua",
        "locationbarbados",
        "nationaltheatret",
    )

    private val invalidLandmarkTitles = setOf(
        "landmark",
        "beşiktaş j.k.",
        "besiktas j.k.",
        "empire theatres",
        "hinduism in seychelles",
        "mtn group",
        "orrin hatch",
        "wimpy (restaurant)",
        "johnny rockets",
        "chadwick boseman",
        "grace kelly",
        "willa shalit",
        "cinema of india",
        "myanmar civil war (2021–present)",
        "demographics of nauru",
        "christianity in аzerbaijan",
        "christianity in azerbaijan",
        "serbs",
        "army of the republic of bosnia and herzegovina",
        "ministry of culture (cape verde)",
    )

    fun rulesForCountry(context: Context, countryCode: String?): CountryCommunicationRules {
        val cc = normalizeCode(countryCode)
        val displayName = CountryCatalog.nameForCode(cc, context)
        ensureRulesLoaded(context.applicationContext)
        val map = rulesByKey.orEmpty()
        for (candidate in candidateKeys(cc, displayName)) {
            map[candidate]?.let { return it }
        }
        return fallbackRules(displayName)
    }

    fun landmarkForCountry(context: Context, countryCode: String?): CountryLandmarkInfo {
        val cc = normalizeCode(countryCode)
        val displayName = CountryCatalog.nameForCode(cc, context)
        ensureLandmarksLoaded(context.applicationContext)
        val map = landmarksByKey.orEmpty()
        for (candidate in candidateKeys(cc, displayName)) {
            map[candidate]?.let { return it }
        }
        return CountryLandmarkInfo(
            countryName = displayName,
            landmarkName = "",
            imageUrl = null,
            sourceUrl = null,
        )
    }

    private fun normalizeCode(code: String?): String {
        val raw = code?.trim()?.uppercase(Locale.US).orEmpty()
        return if (raw == "UK") "GB" else raw
    }

    private fun candidateKeys(code: String, displayName: String): List<String> = buildList {
        add(normalizeName(displayName))
        isoAliases[code]?.forEach { add(normalizeName(it)) }
        if (code.length == 2 && code != "EU") {
            val localeName = Locale("", code).getDisplayCountry(Locale.ENGLISH)
            if (localeName.isNotBlank()) add(normalizeName(localeName))
        }
    }.filter { it.isNotBlank() }.distinct()

    private fun normalizeName(input: String): String {
        val clean = input
            .replace("’", "'")
            .replace("‘", "'")
            .replace("“", "\"")
            .replace("”", "\"")
            .trim()
        val decomposed = Normalizer.normalize(clean, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9 ]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun ensureRulesLoaded(context: Context) {
        if (rulesByKey != null) return
        synchronized(this) {
            if (rulesByKey != null) return
            rulesByKey = parseRules(context)
        }
    }

    private fun ensureLandmarksLoaded(context: Context) {
        if (landmarksByKey != null) return
        synchronized(this) {
            if (landmarksByKey != null) return
            landmarksByKey = parseLandmarks(context)
        }
    }

    private fun parseRules(context: Context): Map<String, CountryCommunicationRules> = runCatching {
        val raw = context.assets.open("countries_communication_rules.json")
            .bufferedReader()
            .use { it.readText() }
        val arr = JSONObject(raw).optJSONArray("countries") ?: return emptyMap()
        val result = HashMap<String, CountryCommunicationRules>(arr.length() * 2)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("country").trim()
            if (name.isBlank()) continue
            val entry = CountryCommunicationRules(
                countryName = name,
                reviewedAsOf = obj.optString("reviewed_as_of").trim(),
                languages = obj.optJSONArray("official_or_main_languages").toStringList(),
                communicationEtiquette = obj.optJSONArray("communication_etiquette").toStringList(),
                onlineChatGuidance = obj.optJSONArray("online_chat_guidance").toStringList(),
                restrictedSpeechCategories = obj.optJSONArray("restricted_speech_categories").toStringList(),
                slangNotes = obj.optString("slang_notes").trim(),
                riskNote = obj.optString("risk_note").trim(),
                sourceQuality = obj.optString("source_quality").trim(),
            )
            result[normalizeName(name)] = entry
        }
        result
    }.getOrDefault(emptyMap())

    private fun parseLandmarks(context: Context): Map<String, CountryLandmarkInfo> = runCatching {
        val raw = context.assets.open("countries_landmarks.json")
            .bufferedReader()
            .use { it.readText() }
        val arr = JSONObject(raw).optJSONArray("countries") ?: return emptyMap()
        val result = HashMap<String, CountryLandmarkInfo>(arr.length() * 2)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isBlank()) continue
            val rawLandmark = obj.optString("landmark").trim()
            val rawUrl = obj.optString("image_url").trim()
            val sourceUrl = obj.optString("source_url").trim().ifBlank { null }

            val landmarkLower = rawLandmark.lowercase(Locale.US)
            val urlLower = rawUrl.lowercase(Locale.US)
            val isJunkTitle = landmarkLower in invalidLandmarkTitles || landmarkLower == "landmark"
            val isJunkUrl = rawUrl.isBlank() ||
                !rawUrl.startsWith("https://") ||
                urlLower.endsWith(".svg") ||
                invalidLandmarkKeywords.any { urlLower.contains(it) }

            val safeUrl = if (isJunkTitle || isJunkUrl) null else rawUrl
            val safeLandmark = if (isJunkTitle) "" else rawLandmark

            result[normalizeName(name)] = CountryLandmarkInfo(
                countryName = name,
                landmarkName = safeLandmark,
                imageUrl = safeUrl,
                sourceUrl = sourceUrl,
            )
        }
        result
    }.getOrDefault(emptyMap())

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList(length()) {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotBlank()) add(item)
            }
        }
    }

    private fun fallbackRules(countryName: String): CountryCommunicationRules = CountryCommunicationRules(
        countryName = countryName,
        reviewedAsOf = "2025-2026 general guidance",
        languages = listOf("English"),
        communicationEtiquette = listOf(
            "Use the person's preferred language and respectful forms of address.",
            "Avoid personal attacks, threats, hate-based stereotypes, and unverified allegations.",
        ),
        onlineChatGuidance = listOf(
            "Obtain consent before recording or forwarding private chats, images, or voice notes.",
            "Do not share doxxing, intimate images, passwords, or identifying personal data.",
            "Treat group chats as public spaces and follow community guidelines.",
        ),
        restrictedSpeechCategories = listOf(
            "Threats and incitement to violence may be unlawful.",
            "Hate speech, harassment, and defamation may create legal or civil exposure.",
            "Privacy, public-order, and child-protection rules always apply.",
        ),
        slangNotes = "Slang depends on region and context. Friendly conversation is welcome; targeted threats, hate, or harassment are never allowed.",
        riskNote = "General community reference only — not legal advice. Always follow local laws and respectful chat standards.",
        sourceQuality = "General reference guidance",
    )
}
