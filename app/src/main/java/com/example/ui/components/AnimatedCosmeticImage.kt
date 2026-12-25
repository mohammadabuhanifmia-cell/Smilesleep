package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.view.View
import android.widget.ImageView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil.ImageLoader
import coil.decode.DecodeResult
import coil.decode.Decoder
import coil.decode.ImageSource
import coil.fetch.SourceResult
import coil.request.Options
import com.example.data.ArenaCosmeticItem
import com.github.penfeizhou.animation.apng.APNGDrawable
import com.github.penfeizhou.animation.apng.decode.APNGParser
import com.github.penfeizhou.animation.gif.GifDrawable
import com.github.penfeizhou.animation.gif.decode.GifParser
import com.github.penfeizhou.animation.io.ByteBufferReader
import com.github.penfeizhou.animation.loader.FileLoader
import com.github.penfeizhou.animation.loader.Loader
import com.github.penfeizhou.animation.webp.WebPDrawable
import com.github.penfeizhou.animation.webp.decode.WebPParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.BufferedSource
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

object CosmeticMediaSupport {
    const val MAX_UPLOAD_BYTES = 620_000 // keeps raw data URI safely under Firestore's 1 MiB doc limit
    const val MAX_DATA_URI_LENGTH = 900_000

    private val DATA_URI_REGEX = Regex("^data:image/(png|webp|gif|jpeg);base64,[A-Za-z0-9+/=\\r\\n]+$")

    private val rawHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun isValidCosmeticSource(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return false
        if (clean.startsWith("https://") && clean.length in 9..1000 && !clean.any { it.isWhitespace() }) {
            return true
        }
        return clean.length <= MAX_DATA_URI_LENGTH && DATA_URI_REGEX.matches(clean)
    }

    fun isDataUri(raw: String?): Boolean =
        raw?.trim()?.startsWith("data:image/") == true

    /**
     * Resolves a cosmetic source string from either an explicit URL or by looking up
     * its ID inside the live catalog (so phone-uploaded raw APNG/WebP data URIs stay
     * off user profile docs and still display animated for every member).
     */
    fun resolveCosmeticSource(
        id: String?,
        directUrl: String?,
        cosmetics: List<ArenaCosmeticItem>,
    ): String? {
        if (!id.isNullOrBlank()) {
            val catalogHit = cosmetics.firstOrNull { it.id == id }?.imageUrl
            if (isValidCosmeticSource(catalogHit)) return catalogHit!!.trim()
        }
        if (isValidCosmeticSource(directUrl)) return directUrl!!.trim()
        return null
    }

    /**
     * Reads exact untouched bytes from a device-selected URI without any bitmap decoding,
     * resizing, or frame stripping. Preserves APNG (acTL), Animated WebP, and GIF frames!
     */
    suspend fun readRawCosmeticAsDataUri(context: Context, uri: Uri): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = stream.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_UPLOAD_BYTES) {
                            throw IllegalArgumentException(
                                "File is too large for direct upload (${total / 1024} KB). Max is ${MAX_UPLOAD_BYTES / 1024} KB — please paste an HTTPS link for larger animations.",
                            )
                        }
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                } ?: throw IllegalArgumentException("Could not open selected file.")

                require(bytes.isNotEmpty()) { "Selected file is empty." }

                val detected = detectImageFormat(bytes)
                    ?: throw IllegalArgumentException("Unsupported image format. Choose a PNG/APNG, WebP, GIF, or JPEG file.")

                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val dataUri = "data:${detected.mime};base64,$b64"
                require(dataUri.length <= MAX_DATA_URI_LENGTH) {
                    "Encoded animation exceeds cloud limit. Please use an HTTPS URL instead."
                }
                val summary = "${detected.label} • ${bytes.size / 1024} KB (raw frames preserved)"
                dataUri to summary
            }
        }

    data class DetectedFormat(val mime: String, val label: String, val isAnimated: Boolean)

    fun detectImageFormat(bytes: ByteArray): DetectedFormat? {
        if (bytes.size < 12) return null
        // PNG / APNG
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        if (isPng) {
            val anim = containsApngActl(bytes)
            return DetectedFormat("image/png", if (anim) "APNG Animated" else "PNG", anim)
        }
        // WebP / Animated WebP
        val isWebp = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        if (isWebp) {
            val anim = containsAnimatedWebp(bytes)
            return DetectedFormat("image/webp", if (anim) "WebP Animated" else "WebP", anim)
        }
        // GIF
        val isGif = bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte()
        if (isGif) {
            return DetectedFormat("image/gif", "GIF Animated", true)
        }
        // JPEG
        val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        if (isJpeg) {
            return DetectedFormat("image/jpeg", "JPEG", false)
        }
        return null
    }

    /** Exact PNG chunk scan for `acTL` (Animation Control) chunk BEFORE `IDAT`. */
    fun containsApngActl(bytes: ByteArray): Boolean {
        if (bytes.size < 33) return false
        var offset = 8 // skip 8-byte PNG signature
        while (offset + 12 <= bytes.size) {
            val length = ((bytes[offset].toInt() and 0xFF) shl 24) or
                ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
                (bytes[offset + 3].toInt() and 0xFF)
            val c0 = bytes[offset + 4].toInt().toChar()
            val c1 = bytes[offset + 5].toInt().toChar()
            val c2 = bytes[offset + 6].toInt().toChar()
            val c3 = bytes[offset + 7].toInt().toChar()
            val type = "$c0$c1$c2$c3"
            if (type == "acTL") return true
            if (type == "IDAT" || type == "IEND") return false
            if (length < 0) return false
            offset += 12 + length
        }
        return false
    }

    private fun containsAnimatedWebp(bytes: ByteArray): Boolean {
        if (bytes.size < 30) return false
        // Check VP8X header flag byte at offset 20 (bit 1 = animation flag) or ANIM chunk
        val isVp8x = bytes[12] == 'V'.code.toByte() && bytes[13] == 'P'.code.toByte() &&
            bytes[14] == '8'.code.toByte() && bytes[15] == 'X'.code.toByte()
        if (isVp8x && (bytes[20].toInt() and 0x02) != 0) return true
        val limit = minOf(bytes.size - 4, 256)
        for (i in 12..limit) {
            if (bytes[i] == 'A'.code.toByte() && bytes[i + 1] == 'N'.code.toByte() &&
                bytes[i + 2] == 'I'.code.toByte() && bytes[i + 3] == 'M'.code.toByte()
            ) {
                return true
            }
        }
        return false
    }

    private fun cacheDir(context: Context): File =
        File(context.cacheDir, "smilesleep_cosmetics_raw").apply { mkdirs() }

    private fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Fast non-blocking check to see if a remote/data cosmetic is already cached locally on disk.
     */
    fun peekCachedFile(context: Context, source: String): File? {
        val clean = source.trim()
        if (!isValidCosmeticSource(clean)) return null
        val file = File(cacheDir(context), "${sha256Hex(clean)}.bin")
        return if (file.exists() && file.length() > 16L) file else null
    }

    /**
     * Returns a local disk file holding the EXACT raw untouched bytes of an HTTPS URL
     * or `data:image/...;base64,...` URI — zero resizing, zero re-encoding, zero frame loss.
     */
    suspend fun fetchRawFile(context: Context, source: String): File? = withContext(Dispatchers.IO) {
        val clean = source.trim()
        if (!isValidCosmeticSource(clean)) return@withContext null

        val file = File(cacheDir(context), "${sha256Hex(clean)}.bin")
        if (file.exists() && file.length() > 16L) return@withContext file

        runCatching {
            val bytes = if (isDataUri(clean)) {
                val commaIdx = clean.indexOf(',')
                if (commaIdx < 0) return@runCatching null
                val b64 = clean.substring(commaIdx + 1)
                Base64.decode(b64, Base64.DEFAULT)
            } else {
                val req = Request.Builder()
                    .url(clean)
                    .header("Accept", "image/apng,image/webp,image/gif,image/png,image/*;q=0.8")
                    .header("User-Agent", "SmilesleepAndroid/1.0")
                    .build()
                rawHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.bytes() ?: return@runCatching null
                    if (body.size > 15 * 1024 * 1024) return@runCatching null // safety guard
                    body
                }
            }
            if (bytes.isEmpty()) return@runCatching null
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeBytes(bytes)
            if (file.exists()) file.delete()
            tmp.renameTo(file)
            file
        }.getOrNull()
    }

    /**
     * Decodes a raw cached file into a native looping Drawable:
     * - APNG (even `.png` files with `acTL` chunks) -> APNGDrawable (full frame rate + alpha)
     * - Animated WebP -> WebPDrawable (full frame rate + alpha)
     * - GIF -> AnimatedImageDrawable (API 28+) or GifDrawable (API 24-27)
     * - Static PNG/JPG/WebP -> BitmapDrawable
     */
    suspend fun decodeDrawable(file: File): Drawable? = withContext(Dispatchers.IO) {
        runCatching {
            val header = file.inputStream().use { ins ->
                val buf = ByteArray(minOf(file.length().toInt(), 64 * 1024))
                val read = ins.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
            val fmt = detectImageFormat(header)
            when {
                fmt?.mime == "image/png" && (fmt.isAnimated || runCatching { APNGParser.isAPNG(file.absolutePath) }.getOrDefault(false)) -> {
                    APNGDrawable(FileLoader(file.absolutePath)).apply {
                        setLoopLimit(0) // infinite loop
                    }
                }
                fmt?.mime == "image/webp" && (fmt.isAnimated || runCatching { WebPParser.isAWebP(file.absolutePath) }.getOrDefault(false)) -> {
                    WebPDrawable(FileLoader(file.absolutePath)).apply {
                        setLoopLimit(0)
                    }
                }
                fmt?.mime == "image/gif" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(file)
                        ImageDecoder.decodeDrawable(src) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        }.also { d ->
                            if (d is AnimatedImageDrawable) {
                                d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                            }
                        }
                    } else {
                        GifDrawable(FileLoader(file.absolutePath)).apply {
                            setLoopLimit(0)
                        }
                    }
                }
                else -> {
                    val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
                    BitmapDrawable(null, bmp)
                }
            }
        }.getOrNull()
    }
}

/**
 * Native Android View-backed animated cosmetic renderer for APNG (.png), Animated WebP (.webp),
 * GIF, and static PNG/JPEG. Never flattens frames, never intercepts touch events, and runs at
 * full native frame rate with alpha transparency and continuous infinite looping.
 */
@Composable
fun AnimatedCosmeticImage(
    source: String?,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    playDurationMs: Long = 0L,
    autoPauseIntervalMs: Long = 0L,
    replayTrigger: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cleanSource = remember(source) {
        source?.trim()?.takeIf { CosmeticMediaSupport.isValidCosmeticSource(it) }
    }
    var loadedDrawable by remember(cleanSource) { mutableStateOf<Drawable?>(null) }
    var shouldPlay by remember(cleanSource) { mutableStateOf(true) }

    LaunchedEffect(cleanSource) {
        loadedDrawable = null
        if (cleanSource == null) return@LaunchedEffect
        val rawFile = CosmeticMediaSupport.fetchRawFile(context, cleanSource) ?: return@LaunchedEffect
        loadedDrawable = CosmeticMediaSupport.decodeDrawable(rawFile)
    }

    LaunchedEffect(cleanSource, loadedDrawable, playDurationMs, autoPauseIntervalMs, replayTrigger) {
        if (loadedDrawable == null) return@LaunchedEffect
        if (playDurationMs <= 0L || autoPauseIntervalMs <= 0L) {
            shouldPlay = true
            return@LaunchedEffect
        }
        while (true) {
            shouldPlay = true
            kotlinx.coroutines.delay(playDurationMs)
            shouldPlay = false
            kotlinx.coroutines.delay(autoPauseIntervalMs)
        }
    }

    if (cleanSource == null) return

    val scaleType = when (contentScale) {
        ContentScale.Crop -> ImageView.ScaleType.CENTER_CROP
        ContentScale.FillBounds -> ImageView.ScaleType.FIT_XY
        else -> ImageView.ScaleType.FIT_CENTER
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                isClickable = false
                isFocusable = false
                isLongClickable = false
                isFocusableInTouchMode = false
                setOnTouchListener { _, _ -> false } // pointer-events: none
                importantForAccessibility = if (contentDescription.isNullOrBlank()) {
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO
                } else {
                    View.IMPORTANT_FOR_ACCESSIBILITY_YES
                }
                this.contentDescription = contentDescription
                this.scaleType = scaleType
                this.alpha = alpha
                adjustViewBounds = false
            }
        },
        update = { imageView ->
            imageView.scaleType = scaleType
            imageView.alpha = alpha
            imageView.contentDescription = contentDescription
            val current = imageView.drawable
            val next = loadedDrawable
            if (current !== next) {
                if (current is Animatable && current.isRunning) {
                    runCatching { current.stop() }
                }
                imageView.setImageDrawable(next)
            }
            if (next is Animatable) {
                if (shouldPlay && !next.isRunning) {
                    runCatching { next.start() }
                } else if (!shouldPlay && next.isRunning) {
                    runCatching { next.stop() }
                }
            }
        },
        onRelease = { imageView ->
            val d = imageView.drawable
            if (d is Animatable && d.isRunning) {
                runCatching { d.stop() }
            }
            imageView.setImageDrawable(null)
        },
    )
}

/**
 * Coil 2 custom Decoder.Factory so any AsyncImage across the app also decodes
 * APNG (.png with `acTL`), Animated WebP, and GIF natively instead of freezing on Frame 1.
 */
class ApngAndAwebpCoilDecoder(
    private val source: ImageSource,
    private val mode: Mode,
) : Decoder {

    enum class Mode { APNG, AWEBP, GIF }

    override suspend fun decode(): DecodeResult {
        val bb = source.source().squashToDirectByteBuffer()
        val loader = Loader { ByteBufferReader(bb.duplicate()) }
        val drawable: Drawable = when (mode) {
            Mode.APNG -> APNGDrawable(loader).apply {
                setLoopLimit(0)
                start()
            }
            Mode.AWEBP -> WebPDrawable(loader).apply {
                setLoopLimit(0)
                start()
            }
            Mode.GIF -> GifDrawable(loader).apply {
                setLoopLimit(0)
                start()
            }
        }
        return DecodeResult(drawable = drawable, isSampled = false)
    }

    class Factory : Decoder.Factory {
        override fun create(
            result: SourceResult,
            options: Options,
            imageLoader: ImageLoader,
        ): Decoder? {
            return runCatching {
                val peek = result.source.source().peek()
                val targetBytes = 65536L
                peek.request(targetBytes)
                val available = minOf(peek.buffer.size, targetBytes).toInt()
                if (available < 12) return null
                val header = peek.buffer.snapshot(available).toByteArray()
                val fmt = CosmeticMediaSupport.detectImageFormat(header) ?: return null
                when {
                    fmt.mime == "image/png" && fmt.isAnimated ->
                        ApngAndAwebpCoilDecoder(result.source, Mode.APNG)
                    fmt.mime == "image/webp" && fmt.isAnimated ->
                        ApngAndAwebpCoilDecoder(result.source, Mode.AWEBP)
                    fmt.mime == "image/gif" ->
                        ApngAndAwebpCoilDecoder(result.source, Mode.GIF)
                    else -> null
                }
            }.getOrNull()
        }
    }
}

private fun BufferedSource.squashToDirectByteBuffer(): ByteBuffer {
    request(Long.MAX_VALUE)
    val byteBuffer = ByteBuffer.allocateDirect(buffer.size.toInt())
    while (!buffer.exhausted()) {
        buffer.read(byteBuffer)
    }
    byteBuffer.flip()
    return byteBuffer
}

/**
 * Plays a bundled `@DrawableRes` animated GIF (e.g. `anim_waterfall`, `anim_fire_flames`)
 * at full native frame rate across all Android API levels without Coil bitmap flattening.
 */
@Composable
fun AnimatedResourceGif(
    @androidx.annotation.DrawableRes resId: Int,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    modifier: Modifier = Modifier,
) {
    if (resId == 0) return
    val context = LocalContext.current
    var gifDrawable by remember(resId) { mutableStateOf<Drawable?>(null) }

    LaunchedEffect(resId) {
        gifDrawable = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.resources, resId)
                    ImageDecoder.decodeDrawable(src) { decoder, _, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }.also { d ->
                        if (d is AnimatedImageDrawable) {
                            d.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                        }
                    }
                } else {
                    val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
                    val bb = ByteBuffer.allocateDirect(bytes.size).apply {
                        put(bytes)
                        flip()
                    }
                    GifDrawable(Loader { ByteBufferReader(bb.duplicate()) }).apply {
                        setLoopLimit(0)
                    }
                }
            }.getOrNull()
        }
    }

    val scaleType = when (contentScale) {
        ContentScale.Crop -> ImageView.ScaleType.CENTER_CROP
        ContentScale.FillBounds -> ImageView.ScaleType.FIT_XY
        ContentScale.FillWidth -> ImageView.ScaleType.FIT_CENTER
        else -> ImageView.ScaleType.FIT_CENTER
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                isClickable = false
                isFocusable = false
                setOnTouchListener { _, _ -> false }
                importantForAccessibility = if (contentDescription.isNullOrBlank()) {
                    View.IMPORTANT_FOR_ACCESSIBILITY_NO
                } else {
                    View.IMPORTANT_FOR_ACCESSIBILITY_YES
                }
                this.contentDescription = contentDescription
                this.scaleType = scaleType
                this.alpha = alpha
                adjustViewBounds = false
            }
        },
        update = { iv ->
            iv.scaleType = scaleType
            iv.alpha = alpha
            iv.contentDescription = contentDescription
            val cur = iv.drawable
            val next = gifDrawable
            if (cur !== next) {
                if (cur is Animatable && cur.isRunning) {
                    runCatching { cur.stop() }
                }
                iv.setImageDrawable(next)
            }
            if (next is Animatable && !next.isRunning) {
                runCatching { next.start() }
            }
        },
        onRelease = { iv ->
            val d = iv.drawable
            if (d is Animatable && d.isRunning) {
                runCatching { d.stop() }
            }
            iv.setImageDrawable(null)
        },
    )
}

/**
 * Resolves a bundled `@DrawableRes` by [drawableName] at runtime when present (zero network),
 * and seamlessly falls back to [fallbackUrl] (cached on disk by [AnimatedCosmeticImage]) if the
 * binary resource wasn't bundled in CI/remote sync — preventing compile-time `R.drawable` errors.
 */
@Composable
fun AnimatedBundledOrRemoteGif(
    drawableName: String,
    fallbackUrl: String,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resId = remember(context, drawableName) {
        @Suppress("DiscouragedApi")
        context.resources.getIdentifier(drawableName, "drawable", context.packageName)
    }
    if (resId != 0) {
        AnimatedResourceGif(
            resId = resId,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier,
        )
    } else {
        AnimatedCosmeticImage(
            source = fallbackUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = modifier,
        )
    }
}

/**
 * Plays a remote/cached GIF or WebP ONCE (never loops) and triggers [onFinished] immediately
 * when the single playback completes based on the actual GIF frame delay sum.
 */
@Composable
fun OneShotGifPlayer(
    url: String,
    onFinished: () -> Unit,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var loadedDrawable by remember(url) { mutableStateOf<Drawable?>(null) }
    var durationMs by remember(url) { mutableStateOf(2600L) }

    LaunchedEffect(url) {
        loadedDrawable = null
        val file = CosmeticMediaSupport.fetchRawFile(context, url)
        if (file == null) {
            kotlinx.coroutines.delay(900L)
            onFinished()
            return@LaunchedEffect
        }
        val (drawable, parsedDuration) = withContext(Dispatchers.IO) {
            val bytes = runCatching { file.readBytes() }.getOrNull() ?: ByteArray(0)
            val dur = parseGifDurationMs(bytes)
            val fmt = CosmeticMediaSupport.detectImageFormat(bytes)
            val d: Drawable? = runCatching {
                when {
                    fmt?.mime == "image/gif" -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val src = ImageDecoder.createSource(file)
                            ImageDecoder.decodeDrawable(src) { decoder, _, _ ->
                                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            }.also { decoded ->
                                if (decoded is AnimatedImageDrawable) {
                                    decoded.repeatCount = 0
                                }
                            }
                        } else {
                            GifDrawable(FileLoader(file.absolutePath)).apply {
                                setLoopLimit(1)
                            }
                        }
                    }
                    fmt?.mime == "image/webp" && (fmt.isAnimated || runCatching { WebPParser.isAWebP(file.absolutePath) }.getOrDefault(false)) -> {
                        WebPDrawable(FileLoader(file.absolutePath)).apply {
                            setLoopLimit(1)
                        }
                    }
                    fmt?.mime == "image/png" && (fmt.isAnimated || runCatching { APNGParser.isAPNG(file.absolutePath) }.getOrDefault(false)) -> {
                        APNGDrawable(FileLoader(file.absolutePath)).apply {
                            setLoopLimit(1)
                        }
                    }
                    else -> {
                        val bmp = BitmapFactory.decodeFile(file.absolutePath)
                        if (bmp != null) BitmapDrawable(context.resources, bmp) else null
                    }
                }
            }.getOrNull()
            d to dur
        }
        durationMs = parsedDuration
        loadedDrawable = drawable
        kotlinx.coroutines.delay(parsedDuration)
        onFinished()
    }

    val scaleType = when (contentScale) {
        ContentScale.Crop -> ImageView.ScaleType.CENTER_CROP
        ContentScale.FillBounds -> ImageView.ScaleType.FIT_XY
        else -> ImageView.ScaleType.FIT_CENTER
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                isClickable = false
                isFocusable = false
                setOnTouchListener { _, _ -> false }
                this.contentDescription = contentDescription
                this.scaleType = scaleType
                adjustViewBounds = false
            }
        },
        update = { imageView ->
            imageView.scaleType = scaleType
            imageView.contentDescription = contentDescription
            val cur = imageView.drawable
            val next = loadedDrawable
            if (cur !== next) {
                if (cur is Animatable && cur.isRunning) {
                    runCatching { cur.stop() }
                }
                imageView.setImageDrawable(next)
                if (next is Animatable && !next.isRunning) {
                    runCatching { next.start() }
                }
            }
        },
        onRelease = { imageView ->
            val d = imageView.drawable
            if (d is Animatable && d.isRunning) {
                runCatching { d.stop() }
            }
            imageView.setImageDrawable(null)
        },
    )
}

private fun parseGifDurationMs(bytes: ByteArray): Long {
    if (bytes.size < 20) return 2400L
    val isGif = bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()
    if (!isGif) return 2400L
    var totalMs = 0L
    var i = 0
    while (i + 7 < bytes.size) {
        if (bytes[i] == 0x21.toByte() && bytes[i + 1] == 0xF9.toByte() && (bytes[i + 2].toInt() and 0xFF) == 4) {
            val lo = bytes[i + 4].toInt() and 0xFF
            val hi = bytes[i + 5].toInt() and 0xFF
            val delayCs = ((hi shl 8) or lo).coerceAtLeast(2)
            totalMs += delayCs * 10L
            i += 8
        } else {
            i++
        }
    }
    return totalMs.takeIf { it > 0L }?.coerceIn(1500L, 6500L) ?: 2600L
}



