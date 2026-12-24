package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Fetches public releases from GitHub (`mohammadabuhanifmia-cell/Smilesleep`),
 * extracts `.apk` assets, parses version codes, and marks the latest release.
 */
object GitHubReleasesClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun fetchReleases(): Result<List<GitHubReleaseInfo>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(SMILESLEEP_GITHUB_RELEASES_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Smilesleep-Android/${VersionHelper.currentInstalledName()}")
                .build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val hint = if (resp.code == 403 || resp.code == 429) {
                        "GitHub rate limit reached. Try again in a moment."
                    } else {
                        "Could not load GitHub releases (HTTP ${resp.code})."
                    }
                    return@withContext Result.failure(Exception(hint))
                }
                val raw = resp.body?.string().orEmpty()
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

                val sorted = releases
                    .sortedWith(
                        compareByDescending<GitHubReleaseInfo> { it.versionCode }
                            .thenByDescending { it.publishedAtMs },
                    )
                    .mapIndexed { idx, item -> item.copy(isLatest = idx == 0) }

                Result.success(sorted)
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Unable to connect to GitHub Releases."))
        }
    }

    private fun parseIsoDate(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(iso)?.time ?: 0L
        }.getOrDefault(0L)
    }
}
