package com.example.util

import android.content.Context
import org.json.JSONArray
import java.util.Locale

data class CountryEntry(
    val code: String,
    val name: String,
    val region: String,
    val aliases: List<String> = emptyList(),
    val imageUrl: String = "https://flagcdn.com/w160/${code.lowercase(Locale.US)}.png",
)

object CountryCatalog {
    @Volatile
    private var cachedList: List<CountryEntry>? = null

    @Volatile
    private var cachedByCode: Map<String, CountryEntry>? = null

    val popularPriorityCodes: List<String> = listOf(
        "BD", "IN", "PK", "SA", "AE", "EG", "DE", "RU", "FR", "IT",
        "TR", "ID", "MY", "GB", "US", "CA", "QA", "KW", "OM", "MA",
        "SG", "JP", "KR", "BR", "NG", "ZA", "EU", "PS", "JO", "AU",
    )

    val regionFilters: List<String> = listOf(
        "All", "Middle East", "Asia", "Europe", "Americas", "Africa", "Oceania",
    )

    private val builtInFallbackNames = mapOf(
        "BD" to "Bangladesh",
        "IN" to "India",
        "PK" to "Pakistan",
        "SA" to "Saudi Arabia",
        "AE" to "United Arab Emirates",
        "QA" to "Qatar",
        "KW" to "Kuwait",
        "OM" to "Oman",
        "BH" to "Bahrain",
        "JO" to "Jordan",
        "PS" to "Palestine",
        "LB" to "Lebanon",
        "IQ" to "Iraq",
        "SY" to "Syria",
        "YE" to "Yemen",
        "TR" to "Turkey",
        "IR" to "Iran",
        "ID" to "Indonesia",
        "MY" to "Malaysia",
        "SG" to "Singapore",
        "JP" to "Japan",
        "KR" to "South Korea",
        "CN" to "China",
        "GB" to "United Kingdom",
        "UK" to "United Kingdom",
        "EU" to "European Union",
        "US" to "United States",
        "CA" to "Canada",
        "AU" to "Australia",
        "NZ" to "New Zealand",
        "BR" to "Brazil",
        "MA" to "Morocco",
        "DZ" to "Algeria",
        "TN" to "Tunisia",
        "NG" to "Nigeria",
        "ZA" to "South Africa",
        "EG" to "Egypt",
        "DE" to "Germany",
        "RU" to "Russia",
        "FR" to "France",
        "IT" to "Italy",
        "ES" to "Spain",
        "PT" to "Portugal",
        "NL" to "Netherlands",
        "BE" to "Belgium",
        "CH" to "Switzerland",
        "AT" to "Austria",
        "SE" to "Sweden",
        "NO" to "Norway",
        "DK" to "Denmark",
        "FI" to "Finland",
        "PL" to "Poland",
        "UA" to "Ukraine",
        "PH" to "Philippines",
        "TH" to "Thailand",
        "VN" to "Vietnam",
        "MX" to "Mexico",
        "AR" to "Argentina",
    )

    fun ensureLoaded(context: Context) {
        if (cachedList == null) {
            all(context)
        }
    }

    fun all(context: Context): List<CountryEntry> {
        cachedList?.let { return it }
        synchronized(this) {
            cachedList?.let { return it }
            val parsed = parseFromAssets(context.applicationContext)
            val result = if (parsed.isNotEmpty()) {
                parsed
            } else {
                builtInFallbackNames.entries
                    .filter { it.key != "UK" }
                    .map { (code, name) ->
                        CountryEntry(
                            code = code,
                            name = name,
                            region = "Global",
                            imageUrl = imageUrlFor(code),
                        )
                    }
                    .sortedBy { it.name }
            }
            cachedList = result
            cachedByCode = result.associateBy { it.code.uppercase(Locale.US) }
            return result
        }
    }

    fun findByCode(code: String?, context: Context? = null): CountryEntry? {
        val raw = code?.trim()?.uppercase(Locale.US).orEmpty()
        if (raw.isEmpty()) return null
        val cc = if (raw == "UK") "GB" else raw
        if (cachedByCode == null && context != null) {
            all(context)
        }
        return cachedByCode?.get(cc)
    }

    fun nameForCode(code: String?, context: Context? = null): String {
        val raw = code?.trim()?.uppercase(Locale.US).orEmpty()
        if (raw.isEmpty()) return "Global"
        val cc = if (raw == "UK") "GB" else raw
        findByCode(cc, context)?.let { return it.name }
        builtInFallbackNames[cc]?.let { return it }
        if (cc.length == 2 && cc != "EU") {
            val localeName = Locale("", cc).getDisplayCountry(Locale.ENGLISH)
            if (localeName.isNotBlank() && !localeName.equals(cc, ignoreCase = true)) {
                return localeName
            }
        }
        return cc
    }

    fun imageUrlFor(code: String?): String {
        val raw = code?.trim()?.uppercase(Locale.US).orEmpty()
        val cc = if (raw == "UK") "GB" else raw
        if (cc.isBlank()) return "https://flagcdn.com/w160/un.png"
        cachedByCode?.get(cc)?.imageUrl?.takeIf { it.startsWith("https://") }?.let { return it }
        return "https://flagcdn.com/w160/${cc.lowercase(Locale.US)}.png"
    }

    fun smartSearch(
        countries: List<CountryEntry>,
        query: String,
        regionFilter: String = "All",
        priorityCodes: List<String> = emptyList(),
        memberCounts: Map<String, Int> = emptyMap(),
    ): List<CountryEntry> {
        val q = query.trim().lowercase(Locale.US)
        val byRegion = if (regionFilter.equals("All", ignoreCase = true)) {
            countries
        } else {
            countries.filter { it.region.equals(regionFilter, ignoreCase = true) }
        }
        val prioIndex = priorityCodes.map { it.uppercase(Locale.US) }
            .withIndex()
            .associate { it.value to it.index }

        if (q.isBlank()) {
            return byRegion.sortedWith(
                compareBy<CountryEntry>(
                    { entry ->
                        val cc = entry.code.uppercase(Locale.US)
                        val idx = prioIndex[cc]
                        if (idx != null) 0 else 1
                    },
                    { entry -> prioIndex[entry.code.uppercase(Locale.US)] ?: Int.MAX_VALUE },
                    { entry -> -(memberCounts[entry.code.uppercase(Locale.US)] ?: 0) },
                    { entry ->
                        val idx = popularPriorityCodes.indexOf(entry.code.uppercase(Locale.US))
                        if (idx >= 0) idx else Int.MAX_VALUE
                    },
                    { entry -> entry.name.lowercase(Locale.US) },
                ),
            )
        }

        val scored = byRegion.mapNotNull { entry ->
            val nameL = entry.name.lowercase(Locale.US)
            val codeL = entry.code.lowercase(Locale.US)
            val regionL = entry.region.lowercase(Locale.US)
            val aliasesL = entry.aliases.map { it.lowercase(Locale.US) }
            val score = when {
                codeL == q || (q == "uk" && codeL == "gb") -> 0
                nameL == q -> 1
                aliasesL.any { it == q } -> 2
                nameL.startsWith(q) -> 3
                codeL.startsWith(q) -> 4
                aliasesL.any { it.startsWith(q) } -> 5
                nameL.split(" ", "-").any { it.startsWith(q) } -> 6
                nameL.contains(q) -> 7
                aliasesL.any { it.contains(q) } -> 8
                regionL.contains(q) -> 9
                else -> -1
            }
            if (score < 0) null else (score to entry)
        }
        return scored.sortedWith(
            compareBy<Pair<Int, CountryEntry>>(
                { it.first },
                { -(memberCounts[it.second.code.uppercase(Locale.US)] ?: 0) },
                { it.second.name.lowercase(Locale.US) },
            ),
        ).map { it.second }
    }

    private fun parseFromAssets(context: Context): List<CountryEntry> = runCatching {
        val raw = context.assets.open("countries.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val code = obj.optString("code").trim().uppercase(Locale.US)
                val name = obj.optString("name").trim()
                if (code.length != 2 || name.isBlank()) continue
                val region = obj.optString("region").trim().ifBlank { "Global" }
                val aliasArr = obj.optJSONArray("aliases")
                val aliases = if (aliasArr != null) {
                    buildList {
                        for (j in 0 until aliasArr.length()) {
                            val a = aliasArr.optString(j).trim()
                            if (a.isNotBlank()) add(a)
                        }
                    }
                } else emptyList()
                val img = obj.optString("imageUrl").trim()
                    .takeIf { it.startsWith("https://") }
                    ?: "https://flagcdn.com/w160/${code.lowercase(Locale.US)}.png"
                add(CountryEntry(code = code, name = name, region = region, aliases = aliases, imageUrl = img))
            }
        }
    }.getOrDefault(emptyList())
}
