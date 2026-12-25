package com.example.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.IOException
import java.io.StringReader
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

/**
 * Fetches public releases from GitHub (`mohammadabuhanifmia-cell/Smilesleep`),
 * extracts `.apk` assets, parses version codes, and marks the latest release.
 *
 * Includes:
 * 1. In-memory + SharedPreferences caching (avoids hitting the 60/hr unauthenticated API limit)
 * 2. Automatic fallback to GitHub's non-rate-limited Atom feed (`releases.atom`) on HTTP 403/429
 * 3. Stale-cache fallback if both endpoints are temporarily unreachable
 */
object GitHubReleasesClient {
    private const val PREFS_NAME = "smilesleep_gh_releases_cache"
    private const val KEY_JSON = "releases_json"
    private const val KEY_FETCHED_AT = "fetched_at_ms"
    private const val CACHE_TTL_MS = 5 * 60 * 1000L // 5 minutes fresh cache

    private const val RELEASES_ATOM_URL =
        "https://github.com/$SMILESLEEP_GITHUB_OWNER/$SMILESLEEP_GITHUB_REPO/releases.atom"

    @Volatile
    private var memoryCache: List<GitHubReleaseInfo> = emptyList()

    @Volatile
    private var memoryCacheMs: Long = 0L

    private val client = OkHttpClient.Builder()
        .connectTimeout(18, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(40, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
    }

    fun friendlyNetworkError(error: Throwable?, context: Context? = null): String {
        if (context != null && !isNetworkAvailable(context)) {
            return "No internet connection"
        }
        val msg = error?.message.orEmpty().lowercase(Locale.US)
        return when {
            error is UnknownHostException ||
                error is ConnectException ||
                error is SocketTimeoutException ||
                error is SSLException ||
                error is IOException ||
                msg.contains("failed to connect") ||
                msg.contains("unable to resolve host") ||
                msg.contains("timeout") ||
                msg.contains("timed out") ||
                msg.contains("network is unreachable") ||
                msg.contains("connection reset") ||
                msg.contains("connection abort") ||
                msg.contains("software caused") ||
                msg.contains("socket") ||
                msg.contains("eof") -> "No connection"
            msg.contains("rate limit") || msg.contains("too many requests") ->
                "GitHub is busy right now. Tap Retry in a moment."
            msg.contains("http ") -> error?.message ?: "Could not load updates right now."
            else -> "No connection"
        }
    }

    suspend fun fetchReleases(
        context: Context? = null,
        forceRefresh: Boolean = false,
    ): Result<List<GitHubReleaseInfo>> = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        // Hydrate memory cache from disk if empty
        if (memoryCache.isEmpty() && context != null) {
            loadCache(context)?.let { (items, ts) ->
                memoryCache = items
                memoryCacheMs = ts
            }
        }
        // Serve fresh cache without consuming GitHub API quota
        if (!forceRefresh && memoryCache.isNotEmpty() && (nowMs - memoryCacheMs) in 0L..CACHE_TTL_MS) {
            return@withContext Result.success(memoryCache)
        }

        if (context != null && !isNetworkAvailable(context)) {
            return@withContext if (memoryCache.isNotEmpty()) {
                Result.success(memoryCache)
            } else {
                Result.failure(IOException("No internet connection"))
            }
        }

        var lastError: Throwable? = null
        var hitRateLimit = false

        // 1. Primary: GitHub REST API (gives exact APK asset sizes & filenames)
        for (attempt in 0 until 2) {
            try {
                val request = Request.Builder()
                    .url(SMILESLEEP_GITHUB_RELEASES_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Smilesleep-Android/${VersionHelper.currentInstalledName()}")
                    .build()

                client.newCall(request).execute().use { resp ->
                    if (resp.code == 403 || resp.code == 429) {
                        hitRateLimit = true
                        lastError = Exception("GitHub rate limit reached.")
                        return@use
                    }
                    if (!resp.isSuccessful) {
                        lastError = Exception("Could not load GitHub releases (HTTP ${resp.code}).")
                        return@use
                    }
                    val raw = resp.body?.string().orEmpty()
                    val sorted = parseRestApiJson(raw)
                    if (sorted.isNotEmpty()) {
                        saveCache(context, sorted, nowMs)
                        return@withContext Result.success(sorted)
                    }
                }
                if (hitRateLimit) break
            } catch (e: Exception) {
                lastError = e
                val isRetryable = e is IOException || e is SocketTimeoutException || e is ConnectException
                if (attempt == 0 && isRetryable && (context == null || isNetworkAvailable(context))) {
                    delay(500L)
                    continue
                }
            }
        }

        // 2. Fallback: GitHub Atom Feed (NO 60/hr API rate limit!)
        val atomResult = fetchFromAtomFeed()
        if (atomResult.isSuccess) {
            val atomList = atomResult.getOrNull().orEmpty()
            if (atomList.isNotEmpty()) {
                saveCache(context, atomList, nowMs)
                return@withContext Result.success(atomList)
            }
        } else if (lastError == null) {
            lastError = atomResult.exceptionOrNull()
        }

        // 3. Final fallback: Return last cached releases if available
        if (memoryCache.isNotEmpty()) {
            return@withContext Result.success(memoryCache)
        }

        Result.failure(IOException(friendlyNetworkError(lastError, context)))
    }

    private fun parseRestApiJson(raw: String): List<GitHubReleaseInfo> {
        val arr = JSONArray(raw)
        val releases = mutableListOf<GitHubReleaseInfo>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            val tag = obj.optString("tag_name", "").trim()
            if (tag.isBlank()) continue
            val assets = obj.optJSONArray("assets") ?: continue
            var apkUrl = ""
            var apkName = ""
            var apkSize = 0L
            for (j in 0 until assets.length()) {
                val asset = assets.optJSONObject(j) ?: continue
                val name = asset.optString("name", "")
                val dl = asset.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://")) {
                    apkUrl = dl
                    apkName = name
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
            if (apkUrl.isBlank()) continue
            val publishedIso = obj.optString("published_at", "")
            val publishedMs = parseIsoDate(publishedIso)
            val vCode = VersionHelper.extractVersionCode(tag).takeIf { it > 0 }
                ?: VersionHelper.extractVersionCode(apkName)
            releases += GitHubReleaseInfo(
                id = obj.optLong("id", i.toLong()),
                tagName = tag,
                name = obj.optString("name", tag).ifBlank { tag },
                body = obj.optString("body", "").trim(),
                apkUrl = apkUrl,
                apkName = apkName,
                apkSizeBytes = apkSize,
                publishedAtIso = publishedIso,
                publishedAtMs = publishedMs,
                versionCode = vCode,
                isPrerelease = obj.optBoolean("prerelease", false),
                isLatest = false,
            )
        }
        return releases
            .sortedWith(
                compareByDescending<GitHubReleaseInfo> { it.versionCode }
                    .thenByDescending { it.publishedAtMs },
            )
            .mapIndexed { idx, item -> item.copy(isLatest = idx == 0) }
    }

    private fun fetchFromAtomFeed(): Result<List<GitHubReleaseInfo>> = runCatching {
        val req = Request.Builder()
            .url(RELEASES_ATOM_URL)
            .header("Accept", "application/atom+xml, application/xml, text/xml")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Smilesleep-Updater")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Atom feed HTTP ${resp.code}")
            val xml = resp.body?.string().orEmpty()
            if (xml.isBlank()) return@runCatching emptyList()
            parseAtomFeed(xml)
        }
    }

    private fun parseAtomFeed(xml: String): List<GitHubReleaseInfo> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(StringReader(xml)) }
        val items = mutableListOf<GitHubReleaseInfo>()
        var inEntry = false
        var currentTagName = ""
        var entryTitle = ""
        var entryLink = ""
        var entryUpdated = ""
        var entryContent = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTagName = parser.name.orEmpty().lowercase(Locale.US)
                    if (currentTagName == "entry") {
                        inEntry = true
                        entryTitle = ""
                        entryLink = ""
                        entryUpdated = ""
                        entryContent = ""
                    } else if (inEntry && currentTagName == "link") {
                        val href = parser.getAttributeValue(null, "href").orEmpty()
                        if (href.isNotBlank()) entryLink = href
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val t = parser.text.orEmpty()
                        when (currentTagName) {
                            "title" -> entryTitle += t
                            "updated" -> entryUpdated += t
                            "content" -> entryContent += t
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name.orEmpty().lowercase(Locale.US)
                    if (name == "entry" && inEntry) {
                        inEntry = false
                        val rawTag = entryLink.substringAfterLast("/tag/", "")
                            .substringBefore("?")
                            .trim()
                            .ifBlank { entryTitle.trim() }
                        if (rawTag.isNotBlank()) {
                            val cleanTag = rawTag
                            val apkName = "Smilesleep-$cleanTag.apk"
                            val apkUrl =
                                "https://github.com/$SMILESLEEP_GITHUB_OWNER/$SMILESLEEP_GITHUB_REPO/releases/download/$cleanTag/$apkName"
                            val vCode = VersionHelper.extractVersionCode(cleanTag)
                            val publishedIso = entryUpdated.trim()
                            val cleanBody = stripHtml(entryContent)
                            items += GitHubReleaseInfo(
                                id = vCode.toLong().takeIf { it > 0L } ?: items.size.toLong(),
                                tagName = cleanTag,
                                name = entryTitle.trim().ifBlank { cleanTag },
                                body = cleanBody,
                                apkUrl = apkUrl,
                                apkName = apkName,
                                apkSizeBytes = 0L,
                                publishedAtIso = publishedIso,
                                publishedAtMs = parseIsoDate(publishedIso),
                                versionCode = vCode,
                                isPrerelease = false,
                                isLatest = false,
                            )
                        }
                    }
                    currentTagName = ""
                }
            }
            event = parser.next()
        }

        return items
            .distinctBy { it.tagName }
            .sortedWith(
                compareByDescending<GitHubReleaseInfo> { it.versionCode }
                    .thenByDescending { it.publishedAtMs },
            )
            .mapIndexed { idx, item -> item.copy(isLatest = idx == 0) }
    }

    private fun stripHtml(raw: String): String = raw
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</li>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "• ")
        .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

    private fun saveCache(context: Context?, items: List<GitHubReleaseInfo>, ts: Long) {
        memoryCache = items
        memoryCacheMs = ts
        if (context == null) return
        runCatching {
            val arr = JSONArray()
            items.take(25).forEach { r ->
                arr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("tagName", r.tagName)
                        put("name", r.name)
                        put("body", r.body.take(1500))
                        put("apkUrl", r.apkUrl)
                        put("apkName", r.apkName)
                        put("apkSizeBytes", r.apkSizeBytes)
                        put("publishedAtIso", r.publishedAtIso)
                        put("publishedAtMs", r.publishedAtMs)
                        put("versionCode", r.versionCode)
                        put("isPrerelease", r.isPrerelease)
                        put("isLatest", r.isLatest)
                    },
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_JSON, arr.toString())
                .putLong(KEY_FETCHED_AT, ts)
                .apply()
        }
    }

    private fun loadCache(context: Context): Pair<List<GitHubReleaseInfo>, Long>? = runCatching {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_JSON, null) ?: return null
        val ts = sp.getLong(KEY_FETCHED_AT, 0L)
        val arr = JSONArray(raw)
        val list = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    GitHubReleaseInfo(
                        id = o.optLong("id"),
                        tagName = o.optString("tagName"),
                        name = o.optString("name"),
                        body = o.optString("body"),
                        apkUrl = o.optString("apkUrl"),
                        apkName = o.optString("apkName"),
                        apkSizeBytes = o.optLong("apkSizeBytes"),
                        publishedAtIso = o.optString("publishedAtIso"),
                        publishedAtMs = o.optLong("publishedAtMs"),
                        versionCode = o.optInt("versionCode"),
                        isPrerelease = o.optBoolean("isPrerelease"),
                        isLatest = o.optBoolean("isLatest", i == 0),
                    ),
                )
            }
        }
        if (list.isEmpty()) null else list to ts
    }.getOrNull()

    private fun parseIsoDate(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(iso)?.time ?: run {
                val fmtOffset = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
                fmtOffset.parse(iso)?.time ?: 0L
            }
        }.getOrDefault(0L)
    }
}
