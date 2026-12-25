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
import java.io.IOException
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
 */
object GitHubReleasesClient {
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
            msg.contains("rate limit") -> "Too many requests right now. Please try again shortly."
            msg.contains("http ") -> error?.message ?: "Could not load updates right now."
            else -> "No connection"
        }
    }

    suspend fun fetchReleases(context: Context? = null): Result<List<GitHubReleaseInfo>> =
        withContext(Dispatchers.IO) {
            if (context != null && !isNetworkAvailable(context)) {
                return@withContext Result.failure(IOException("No internet connection"))
            }

            var lastError: Throwable? = null
            // Attempt up to 2 times to smoothly recover from brief mobile/Wi-Fi hiccups
            for (attempt in 0 until 2) {
                try {
                    val request = Request.Builder()
                        .url(SMILESLEEP_GITHUB_RELEASES_API)
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "Smilesleep-Android/${VersionHelper.currentInstalledName()}")
                        .build()

                    client.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            val hint = when (resp.code) {
                                403, 429 -> "GitHub rate limit reached. Try again in a moment."
                                404 -> "Release repository not found."
                                else -> "Could not load GitHub releases (HTTP ${resp.code})."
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

                        return@withContext Result.success(sorted)
                    }
                } catch (e: Exception) {
                    lastError = e
                    val isRetryable = e is IOException || e is SocketTimeoutException || e is ConnectException
                    if (attempt == 0 && isRetryable && (context == null || isNetworkAvailable(context))) {
                        delay(700L)
                        continue
                    }
                }
            }

            Result.failure(IOException(friendlyNetworkError(lastError, context)))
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
