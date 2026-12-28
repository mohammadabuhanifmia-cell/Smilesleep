package com.example.ui.components

import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.SmileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class ArenaLinkPreviewMeta(
    val url: String,
    val title: String,
    val description: String,
    val domain: String,
    val imageUrl: String?,
)

private object ArenaLinkPreviewCache {
    private val cache = LruCache<String, ArenaLinkPreviewMeta>(120)

    fun get(url: String): ArenaLinkPreviewMeta? = cache.get(url)
    fun put(url: String, meta: ArenaLinkPreviewMeta) {
        cache.put(url, meta)
    }
}

private val ARENA_URL_REGEX = Regex("https?://[^\\s<>()\\[\\]\"]+", RegexOption.IGNORE_CASE)

fun extractFirstArenaUrl(text: String): String? {
    val raw = ARENA_URL_REGEX.find(text)?.value ?: return null
    return raw.trimEnd('.', ',', ';', ')', ']', '!', '?')
}

private fun extractMetaContent(html: String, key: String): String? {
    val escaped = Regex.escape(key)
    val pattern1 = Regex(
        """<meta\b[^>]*\b(?:property|name)\s*=\s*["']$escaped["'][^>]*\bcontent\s*=\s*["']([^"']*)["'][^>]*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    val pattern2 = Regex(
        """<meta\b[^>]*\bcontent\s*=\s*["']([^"']*)["'][^>]*\b(?:property|name)\s*=\s*["']$escaped["'][^>]*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    val raw = pattern1.find(html)?.groupValues?.getOrNull(1)
        ?: pattern2.find(html)?.groupValues?.getOrNull(1)
        ?: return null
    return decodeBasicHtmlEntities(raw).trim().takeIf { it.isNotEmpty() }
}

private fun extractHtmlTitle(html: String): String? {
    val m = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        .find(html)?.groupValues?.getOrNull(1) ?: return null
    return decodeBasicHtmlEntities(m.replace(Regex("\\s+"), " ")).trim().takeIf { it.isNotEmpty() }
}

private fun decodeBasicHtmlEntities(input: String): String =
    input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")

private fun resolveAbsoluteUrl(baseUrl: String, maybeRelative: String?): String? {
    val raw = maybeRelative?.trim().orEmpty()
    if (raw.isEmpty()) return null
    return runCatching {
        URI(baseUrl).resolve(raw).toString().takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }.getOrNull()
}

suspend fun fetchArenaLinkPreviewMeta(targetUrl: String): ArenaLinkPreviewMeta {
    ArenaLinkPreviewCache.get(targetUrl)?.let { return it }

    val host = runCatching {
        URI(targetUrl).host?.removePrefix("www.").orEmpty()
    }.getOrDefault("")
    val fallback = ArenaLinkPreviewMeta(
        url = targetUrl,
        title = host.ifBlank { targetUrl },
        description = targetUrl,
        domain = host,
        imageUrl = null,
    )

    val fetched = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_500
                readTimeout = 4_500
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Mobile Safari/537.36",
                )
            }
            try {
                val code = conn.responseCode
                val contentType = conn.contentType.orEmpty().lowercase()
                if (code !in 200..299 || (!contentType.contains("text/html") && !contentType.contains("xhtml") && contentType.isNotBlank())) {
                    return@runCatching fallback
                }
                val buf = ByteArray(96 * 1024)
                val stream = conn.inputStream ?: return@runCatching fallback
                val sb = StringBuilder()
                stream.use { input ->
                    var total = 0
                    while (total < buf.size) {
                        val read = input.read(buf, total, buf.size - total)
                        if (read <= 0) break
                        total += read
                    }
                    sb.append(String(buf, 0, total, Charsets.UTF_8))
                }
                val html = sb.toString()
                val ogTitle = extractMetaContent(html, "og:title")
                    ?: extractMetaContent(html, "twitter:title")
                    ?: extractHtmlTitle(html)
                val ogDesc = extractMetaContent(html, "og:description")
                    ?: extractMetaContent(html, "twitter:description")
                    ?: extractMetaContent(html, "description")
                val ogImg = resolveAbsoluteUrl(
                    targetUrl,
                    extractMetaContent(html, "og:image")
                        ?: extractMetaContent(html, "twitter:image"),
                )
                ArenaLinkPreviewMeta(
                    url = targetUrl,
                    title = (ogTitle ?: host.ifBlank { targetUrl }).take(140),
                    description = (ogDesc ?: host.ifBlank { targetUrl }).take(240),
                    domain = host,
                    imageUrl = ogImg,
                )
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(fallback)
    }
    ArenaLinkPreviewCache.put(targetUrl, fetched)
    return fetched
}

/**
 * WhatsApp-style URL preview block matching the inner rounded preview card + underlined clickable URL below.
 */
@Composable
fun ArenaWhatsAppLinkPreviewCard(
    url: String,
    isOwn: Boolean,
    modifier: Modifier = Modifier,
) {
    val smile = SmileTheme.colors
    val uriHandler = LocalUriHandler.current
    var meta by remember(url) { mutableStateOf(ArenaLinkPreviewCache.get(url)) }

    LaunchedEffect(url) {
        if (meta == null) {
            meta = fetchArenaLinkPreviewMeta(url)
        }
    }

    val cardBg = if (smile.isNight) {
        Color.Black.copy(alpha = 0.24f)
    } else if (isOwn) {
        Color(0xFFCCEBC6)
    } else {
        Color(0xFFF0F2F5)
    }
    val urlInk = if (smile.isNight) Color(0xFF53BDEB) else Color(0xFF027EB5)
    val titleInk = if (smile.isNight) Color(0xFFE9EDEF) else Color(0xFF111B21)
    val descInk = if (smile.isNight) Color(0xFF9FB0B9) else Color(0xFF54656F)

    val host = remember(url) {
        runCatching { URI(url).host?.removePrefix("www.").orEmpty() }.getOrDefault("")
    }
    val displayMeta = meta ?: ArenaLinkPreviewMeta(
        url = url,
        title = host.ifBlank { "Open link" },
        description = url,
        domain = host,
        imageUrl = null,
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = cardBg,
            border = BorderStroke(0.5.dp, Color.Black.copy(alpha = if (smile.isNight) 0.20f else 0.06f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { runCatching { uriHandler.openUri(url) } },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .background(if (smile.isNight) Color(0xFF1F2C33) else Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!displayMeta.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = displayMeta.imageUrl,
                            contentDescription = displayMeta.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = urlInk,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = displayMeta.title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            lineHeight = 16.sp,
                        ),
                        color = titleInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = displayMeta.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 14.5.sp,
                        ),
                        color = descInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Text(
            text = url,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                textDecoration = TextDecoration.Underline,
            ),
            color = urlInk,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable { runCatching { uriHandler.openUri(url) } },
        )
    }
}
