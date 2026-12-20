package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

data class AdhanReciter(
    val id: String,
    val name: String,
    val arabicName: String,
    val subtitle: String,
    val audioUrl: String?,
)

object AdhanReciters {
    const val CUSTOM_RECITER_ID = "custom"
    const val CHIME_RECITER_ID = "chime:bell"
    const val DEFAULT_RECITER_ID = "alafasy"

    private const val MAX_CUSTOM_AUDIO_BYTES = 40L * 1024L * 1024L // 40 MB safety cap

    val builtInReciters: List<AdhanReciter> = listOf(
        AdhanReciter(
            id = "alafasy",
            name = "Mishary Rashid Alafasy",
            arabicName = "مشاري راشد العفاسي",
            subtitle = "Kuwait • Clear melodic Adhan (HQ)",
            audioUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mishary_Al_Afasy_-_HQ_%28%D9%85%D8%B4%D8%A7%D8%B1%D9%8A_%D8%A7%D9%84%D8%B9%D9%81%D8%A7%D8%B3%D9%8A%29.mp3",
        ),
        AdhanReciter(
            id = "makkah",
            name = "Makkah Al-Haram (Ali Mala)",
            arabicName = "الحرم المكي • علي بن أحمد ملا",
            subtitle = "Masjid al-Haram • Classic Makkah call",
            audioUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Ali_Ibn_Ahmad_Mala_1_-_Al_Haram_Al_Maki_%28%D8%B9%D9%84%D9%8A_%D8%A8%D9%86_%D8%A3%D8%AD%D9%85%D8%AF_%D9%85%D9%84%D8%A7_-_%D8%A7%D9%84%D8%AD%D8%B1%D9%85_%D8%A7%D9%84%D9%85%D9%83%D9%8A%29.mp3",
        ),
        AdhanReciter(
            id = "madinah",
            name = "Madinah Al-Haram",
            arabicName = "المسجد النبوي • المدينة المنورة",
            subtitle = "Al-Masjid an-Nabawi • Peaceful Medinan tone",
            audioUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Adhan_Al_Haram_Al_Madani_-_Al_Madinah_1_%28%D8%A3%D8%B0%D8%A7%D9%86_%D8%A7%D9%84%D8%AD%D8%B1%D9%85_%D8%A7%D9%84%D9%85%D8%AF%D9%86%D9%8A_-_%D8%A7%D9%84%D9%85%D8%AF%D9%8A%D9%86%D8%A9_%D8%A7%D9%84%D9%85%D9%86%D9%88%D8%B1%D8%A9%29.mp3",
        ),
        AdhanReciter(
            id = "qatami",
            name = "Nasser Al-Qatami",
            arabicName = "ناصر القطامي",
            subtitle = "Riyadh • Soulful echoing Adhan (HQ)",
            audioUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Nasser_Al_Qatami_-_HQ_%28%D9%86%D8%A7%D8%B5%D8%B1_%D8%A7%D9%84%D9%82%D8%B7%D8%A7%D9%85%D9%8A%29.mp3",
        ),
        AdhanReciter(
            id = "alaqsa",
            name = "Al-Aqsa Mosque (Jerusalem)",
            arabicName = "المسجد الأقصى • القدس",
            subtitle = "Bayt al-Maqdis • Reverent traditional Adhan",
            audioUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Adhan_Al_Aqsa_-_Jerusalem_%28%D8%A3%D8%B0%D8%A7%D9%86_%D8%A7%D9%84%D9%85%D8%B3%D8%AC%D8%AF_%D8%A7%D9%84%D8%A3%D9%82%D8%B5%D9%89_-_%D8%A7%D9%84%D9%82%D8%AF%D8%B3%29.mp3",
        ),
        AdhanReciter(
            id = "minshawi",
            name = "Mohamed Siddiq El-Minshawi",
            arabicName = "محمد صديق المنشاوي",
            subtitle = "Egypt • Golden classic Maqam",
            audioUrl = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mohamed_Siddiq_El-Minshawi_-_Egypt_1_%28%D9%85%D8%AD%D9%85%D8%AF_%D8%B5%D8%AF%D9%8A%D9%82_%D8%A7%D9%84%D9%85%D9%86%D8%B4%D8%A7%D9%88%D9%8A_-_%D9%85%D8%B5%D8%B1%29.mp3",
        ),
        AdhanReciter(
            id = CHIME_RECITER_ID,
            name = "Gentle Crystal Chime",
            arabicName = "تنبيه هادئ",
            subtitle = "Built-in offline • Soft awakening bell",
            audioUrl = null,
        ),
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun findById(id: String?): AdhanReciter? =
        builtInReciters.firstOrNull { it.id.equals(id, ignoreCase = true) }

    fun displayNameFor(reciterId: String, customAudioTitle: String): String {
        if (reciterId == CUSTOM_RECITER_ID) {
            return customAudioTitle.ifBlank { "Custom Uploaded Adhan" }
        }
        return findById(reciterId)?.name ?: "Mishary Rashid Alafasy"
    }

    private fun adhanDir(context: Context): File =
        File(context.filesDir, "adhan").apply { mkdirs() }

    fun cachedFileForReciter(context: Context, reciterId: String): File =
        File(adhanDir(context), "${reciterId.replace(":", "_")}.mp3")

    fun isCached(context: Context, reciterId: String): Boolean {
        if (reciterId == CHIME_RECITER_ID) return true
        val f = cachedFileForReciter(context, reciterId)
        return f.exists() && f.length() > 8_192L
    }

    fun resolvePlaybackUri(context: Context, reciterId: String, customAudioPath: String): String {
        if (reciterId == CUSTOM_RECITER_ID && customAudioPath.isNotBlank()) {
            val f = File(customAudioPath)
            if (f.exists() && f.length() > 0L) {
                return Uri.fromFile(f).toString()
            }
        }
        if (reciterId == CHIME_RECITER_ID) {
            return CHIME_RECITER_ID
        }
        val cached = cachedFileForReciter(context, reciterId)
        if (cached.exists() && cached.length() > 8_192L) {
            return Uri.fromFile(cached).toString()
        }
        val reciter = findById(reciterId) ?: builtInReciters.first()
        return reciter.audioUrl ?: CHIME_RECITER_ID
    }

    suspend fun ensureReciterCached(context: Context, reciterId: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val reciter = findById(reciterId)
                    ?: error("Unknown reciter: $reciterId")
                val url = reciter.audioUrl
                    ?: return@runCatching cachedFileForReciter(context, reciterId)
                val dest = cachedFileForReciter(context, reciter.id)
                if (dest.exists() && dest.length() > 8_192L) {
                    return@runCatching dest
                }
                val tmp = File(dest.parentFile, "${dest.name}.tmp")
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Smilesleep-Android/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code} while downloading ${reciter.name}")
                    }
                    val body = resp.body ?: error("Empty Adhan audio response")
                    tmp.outputStream().use { out ->
                        body.byteStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                }
                if (tmp.length() < 8_192L) {
                    tmp.delete()
                    error("Downloaded Adhan file was incomplete")
                }
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                dest
            }
        }

    suspend fun importCustomAdhanUri(context: Context, uri: Uri): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cr = context.contentResolver
                var displayName = "Custom Adhan Audio"
                cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            displayName = c.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                        }
                        if (sizeIdx >= 0) {
                            val size = c.getLong(sizeIdx)
                            if (size > MAX_CUSTOM_AUDIO_BYTES) {
                                error("Audio file is larger than 40 MB. Please choose a shorter Adhan audio.")
                            }
                        }
                    }
                }

                val dest = File(adhanDir(context), "custom_adhan.audio")
                val tmp = File(adhanDir(context), "custom_adhan.tmp")
                var totalCopied = 0L
                val input = cr.openInputStream(uri) ?: error("Unable to read selected audio file.")
                input.use { stream ->
                    tmp.outputStream().use { out ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            totalCopied += read
                            if (totalCopied > MAX_CUSTOM_AUDIO_BYTES) {
                                error("Audio file is larger than 40 MB. Please choose a shorter Adhan audio.")
                            }
                            out.write(buffer, 0, read)
                        }
                    }
                }
                if (totalCopied < 1024L) {
                    tmp.delete()
                    error("Selected audio file appears empty.")
                }
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                dest.absolutePath to displayName
            }
        }
}
