package com.example.smartcontrols

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

const val APP_LOCK_PREVIEW_VIDEO_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqNJzp2zAr4FwgSu2jPvp5IXYLyRmxBEH0KZ6U"

const val APP_LOCK_DEFAULT_WALLPAPER_ID = "default_aurora"
const val APP_LOCK_DEFAULT_WALLPAPER_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq4ZRh8HeEucslIMYBngkedJvZUCrDw8t3hjWf"

enum class AppLockType(val id: String, val label: String, val hint: String) {
    PIN("pin", "PIN", "4 to 6 digit numeric passcode"),
    PATTERN("pattern", "Pattern", "Draw a path connecting 4+ dots"),
    PASSWORD("password", "Password", "Letters, numbers, or symbols");

    companion object {
        fun fromId(id: String?): AppLockType = entries.firstOrNull { it.id == id } ?: PIN
    }
}

data class AppLockWallpaperPreset(
    val id: String,
    val label: String,
    val startHex: Long,
    val endHex: Long,
    val isLightSurface: Boolean = false,
    val imageUrl: String? = null,
)

val APP_LOCK_WALLPAPERS: List<AppLockWallpaperPreset> = listOf(
    AppLockWallpaperPreset(
        id = APP_LOCK_DEFAULT_WALLPAPER_ID,
        label = "Default",
        startHex = 0xFF0A0F18L,
        endHex = 0xFF172133L,
        isLightSurface = false,
        imageUrl = APP_LOCK_DEFAULT_WALLPAPER_URL,
    ),
    AppLockWallpaperPreset("pure_black", "Pure Black", 0xFF050505L, 0xFF141414L, isLightSurface = false),
    AppLockWallpaperPreset("snow_white", "Snow White", 0xFFFFFFFFL, 0xFFF2F2F2L, isLightSurface = true),
    AppLockWallpaperPreset("matte_slate", "Matte Slate", 0xFF1C2026L, 0xFF2D333BL, isLightSurface = false),
    AppLockWallpaperPreset("charcoal_grid", "Charcoal Grid", 0xFF101010L, 0xFF232323L, isLightSurface = false),
    AppLockWallpaperPreset("soft_sand", "Soft Sand", 0xFFF5F1EAL, 0xFFE6DECEL, isLightSurface = true),
    AppLockWallpaperPreset("midnight", "Midnight Ink", 0xFF0B0F19L, 0xFF1E293BL, isLightSurface = false),
)

enum class AppLockFingerprintMode(val id: String, val label: String) {
    IN_APP("in_app", "In-App Finger Scanner"),
    DEVICE("device", "Phone System Fingerprint");

    companion object {
        fun fromId(id: String?): AppLockFingerprintMode =
            entries.firstOrNull { it.id == id } ?: IN_APP
    }
}

data class AppLockConfig(
    val enabled: Boolean = false,
    val lockType: AppLockType = AppLockType.PIN,
    val secretHash: String = "",
    val secretSalt: String = "",
    val securityQuestion: String = "",
    val securityAnswerHash: String = "",
    val securityAnswerSalt: String = "",
    val visibilityEnabled: Boolean = true,
    val hapticSoundEnabled: Boolean = true,
    val intruderSelfieEnabled: Boolean = false,
    val unreadIntruderCount: Int = 0,
    val faceUnlockEnabled: Boolean = false,
    val faceTemplateJson: String = "",
    val fingerprintUnlockEnabled: Boolean = false,
    val fingerprintMode: AppLockFingerprintMode = AppLockFingerprintMode.IN_APP,
    val inAppFingerprintJson: String = "",
    val wallpaperId: String = APP_LOCK_DEFAULT_WALLPAPER_ID,
    val wallpaperUserSelected: Boolean = false,
    val customWallpaperPath: String = "",
    val lockedPackages: Set<String> = emptySet(),
) {
    val hasSecret: Boolean get() = secretHash.isNotBlank() && secretSalt.isNotBlank()
    val hasSecurityQuestion: Boolean get() = securityQuestion.isNotBlank() && securityAnswerHash.isNotBlank()
    val hasFaceTemplate: Boolean get() = faceTemplateJson.isNotBlank()
    val enrolledFaceCount: Int get() = if (hasFaceTemplate) 1 else 0
    val hasInAppFingerprint: Boolean get() = InAppFingerprintProfile.fromJson(inAppFingerprintJson) != null
    val enrolledFingerprintCount: Int
        get() = if (hasInAppFingerprint || (fingerprintUnlockEnabled && fingerprintMode == AppLockFingerprintMode.DEVICE)) 1 else 0
    val hasFingerprintConfigured: Boolean
        get() = hasInAppFingerprint || (fingerprintUnlockEnabled && fingerprintMode == AppLockFingerprintMode.DEVICE)
    val isReadyToLock: Boolean get() = enabled && hasSecret && lockedPackages.isNotEmpty()
}

data class IntruderPhotoItem(
    val file: File,
    val timestampMs: Long,
)

object AppLockCrypto {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashSecret(value: String, salt: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt.toByteArray(Charsets.UTF_8))
        md.update(":".toByteArray(Charsets.UTF_8))
        val digest = md.digest(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    fun verify(input: String, salt: String, expectedHash: String): Boolean {
        if (salt.isBlank() || expectedHash.isBlank()) return false
        val computed = hashSecret(input, salt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
    }

    fun normalizeAnswer(raw: String): String =
        raw.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")
}

object AppLockPrefs {
    private const val PREFS_NAME = "smilesleep_app_lock_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LOCK_TYPE = "lock_type"
    private const val KEY_SECRET_HASH = "secret_hash"
    private const val KEY_SECRET_SALT = "secret_salt"
    private const val KEY_SEC_Q = "security_question"
    private const val KEY_SEC_A_HASH = "security_answer_hash"
    private const val KEY_SEC_A_SALT = "security_answer_salt"
    private const val KEY_VISIBILITY = "visibility_enabled"
    private const val KEY_HAPTIC_SOUND = "haptic_sound_enabled"
    private const val KEY_INTRUDER_SELFIE = "intruder_selfie_enabled"
    private const val KEY_UNREAD_INTRUDERS = "unread_intruder_count"
    private const val KEY_FACE_UNLOCK = "face_unlock_enabled"
    private const val KEY_FACE_TEMPLATE = "face_template_json"
    private const val KEY_FINGERPRINT_UNLOCK = "fingerprint_unlock_enabled"
    private const val KEY_FINGERPRINT_MODE = "fingerprint_mode"
    private const val KEY_IN_APP_FINGERPRINT = "in_app_fingerprint_json"
    private const val KEY_WALLPAPER_ID = "wallpaper_id"
    private const val KEY_WALLPAPER_USER_SET = "wallpaper_user_selected"
    private const val KEY_CUSTOM_WALLPAPER = "custom_wallpaper_path"
    private const val KEY_LOCKED_PACKAGES = "locked_packages"

    private val _config = MutableStateFlow(AppLockConfig())
    val config: StateFlow<AppLockConfig> = _config.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): AppLockConfig {
        val p = prefs(context)
        val rawSet = p.getStringSet(KEY_LOCKED_PACKAGES, emptySet()).orEmpty()
        val userSelectedWall = p.getBoolean(KEY_WALLPAPER_USER_SET, false)
        val storedWall = p.getString(KEY_WALLPAPER_ID, APP_LOCK_DEFAULT_WALLPAPER_ID).orEmpty()
        val resolvedWall = if (userSelectedWall && storedWall.isNotBlank()) {
            storedWall
        } else {
            APP_LOCK_DEFAULT_WALLPAPER_ID
        }

        val cfg = AppLockConfig(
            enabled = p.getBoolean(KEY_ENABLED, false),
            lockType = AppLockType.fromId(p.getString(KEY_LOCK_TYPE, AppLockType.PIN.id)),
            secretHash = p.getString(KEY_SECRET_HASH, "").orEmpty(),
            secretSalt = p.getString(KEY_SECRET_SALT, "").orEmpty(),
            securityQuestion = p.getString(KEY_SEC_Q, "").orEmpty(),
            securityAnswerHash = p.getString(KEY_SEC_A_HASH, "").orEmpty(),
            securityAnswerSalt = p.getString(KEY_SEC_A_SALT, "").orEmpty(),
            visibilityEnabled = p.getBoolean(KEY_VISIBILITY, true),
            hapticSoundEnabled = p.getBoolean(KEY_HAPTIC_SOUND, true),
            intruderSelfieEnabled = p.getBoolean(KEY_INTRUDER_SELFIE, false),
            unreadIntruderCount = p.getInt(KEY_UNREAD_INTRUDERS, 0).coerceAtLeast(0),
            faceUnlockEnabled = p.getBoolean(KEY_FACE_UNLOCK, false),
            faceTemplateJson = p.getString(KEY_FACE_TEMPLATE, "").orEmpty(),
            fingerprintUnlockEnabled = p.getBoolean(KEY_FINGERPRINT_UNLOCK, false),
            fingerprintMode = AppLockFingerprintMode.fromId(
                p.getString(KEY_FINGERPRINT_MODE, AppLockFingerprintMode.IN_APP.id),
            ),
            inAppFingerprintJson = p.getString(KEY_IN_APP_FINGERPRINT, "").orEmpty(),
            wallpaperId = resolvedWall,
            wallpaperUserSelected = userSelectedWall,
            customWallpaperPath = p.getString(KEY_CUSTOM_WALLPAPER, "").orEmpty(),
            lockedPackages = HashSet(rawSet),
        )
        _config.value = cfg
        loaded = true
        return cfg
    }

    fun get(context: Context): AppLockConfig = if (loaded) _config.value else load(context)

    fun update(context: Context, transform: (AppLockConfig) -> AppLockConfig): AppLockConfig {
        val next = transform(get(context))
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, next.enabled)
            .putString(KEY_LOCK_TYPE, next.lockType.id)
            .putString(KEY_SECRET_HASH, next.secretHash)
            .putString(KEY_SECRET_SALT, next.secretSalt)
            .putString(KEY_SEC_Q, next.securityQuestion)
            .putString(KEY_SEC_A_HASH, next.securityAnswerHash)
            .putString(KEY_SEC_A_SALT, next.securityAnswerSalt)
            .putBoolean(KEY_VISIBILITY, next.visibilityEnabled)
            .putBoolean(KEY_HAPTIC_SOUND, next.hapticSoundEnabled)
            .putBoolean(KEY_INTRUDER_SELFIE, next.intruderSelfieEnabled)
            .putInt(KEY_UNREAD_INTRUDERS, next.unreadIntruderCount.coerceAtLeast(0))
            .putBoolean(KEY_FACE_UNLOCK, next.faceUnlockEnabled)
            .putString(KEY_FACE_TEMPLATE, next.faceTemplateJson)
            .putBoolean(KEY_FINGERPRINT_UNLOCK, next.fingerprintUnlockEnabled)
            .putString(KEY_FINGERPRINT_MODE, next.fingerprintMode.id)
            .putString(KEY_IN_APP_FINGERPRINT, next.inAppFingerprintJson)
            .putString(KEY_WALLPAPER_ID, next.wallpaperId)
            .putBoolean(KEY_WALLPAPER_USER_SET, next.wallpaperUserSelected)
            .putString(KEY_CUSTOM_WALLPAPER, next.customWallpaperPath)
            .putStringSet(KEY_LOCKED_PACKAGES, HashSet(next.lockedPackages))
            .apply()
        _config.value = next
        SmartControlsService.syncFromPrefs(context)
        return next
    }

    fun incrementUnreadIntruderCount(context: Context): AppLockConfig =
        update(context) { it.copy(unreadIntruderCount = it.unreadIntruderCount + 1) }

    fun clearUnreadIntruderCount(context: Context): AppLockConfig =
        update(context) { it.copy(unreadIntruderCount = 0) }

    fun saveSecret(context: Context, type: AppLockType, rawSecret: String): AppLockConfig {
        val salt = AppLockCrypto.generateSalt()
        val hash = AppLockCrypto.hashSecret(rawSecret, salt)
        return update(context) {
            it.copy(
                lockType = type,
                secretSalt = salt,
                secretHash = hash,
                enabled = true,
            )
        }
    }

    fun verifySecret(context: Context, rawSecret: String): Boolean {
        val cfg = get(context)
        return AppLockCrypto.verify(rawSecret, cfg.secretSalt, cfg.secretHash)
    }

    fun saveSecurityQuestion(context: Context, question: String, rawAnswer: String): AppLockConfig {
        val salt = AppLockCrypto.generateSalt()
        val hash = AppLockCrypto.hashSecret(AppLockCrypto.normalizeAnswer(rawAnswer), salt)
        return update(context) {
            it.copy(
                securityQuestion = question.trim(),
                securityAnswerSalt = salt,
                securityAnswerHash = hash,
            )
        }
    }

    fun verifySecurityAnswer(context: Context, rawAnswer: String): Boolean {
        val cfg = get(context)
        return AppLockCrypto.verify(
            AppLockCrypto.normalizeAnswer(rawAnswer),
            cfg.securityAnswerSalt,
            cfg.securityAnswerHash,
        )
    }

    fun saveFaceTemplates(context: Context, signatures: List<FloatArray>): AppLockConfig {
        val outer = JSONArray()
        for (sig in signatures) {
            if (sig.isEmpty()) continue
            val inner = JSONArray()
            for (v in sig) {
                inner.put(v.toDouble())
            }
            outer.put(inner)
        }
        return update(context) {
            it.copy(faceTemplateJson = outer.toString(), faceUnlockEnabled = true)
        }
    }

    fun saveFaceTemplate(context: Context, signature: FloatArray): AppLockConfig =
        saveFaceTemplates(context, listOf(signature))

    fun loadFaceTemplates(context: Context): List<FloatArray> {
        val raw = get(context).faceTemplateJson
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            if (arr.length() == 0) return@runCatching emptyList()
            val firstInner = arr.optJSONArray(0)
            if (firstInner != null) {
                buildList {
                    for (i in 0 until arr.length()) {
                        val sub = arr.optJSONArray(i) ?: continue
                        if (sub.length() > 0) {
                            add(FloatArray(sub.length()) { j -> sub.optDouble(j, 0.0).toFloat() })
                        }
                    }
                }
            } else {
                listOf(FloatArray(arr.length()) { i -> arr.optDouble(i, 0.0).toFloat() })
            }
        }.getOrDefault(emptyList())
    }

    fun saveInAppFingerprint(context: Context, profile: InAppFingerprintProfile): AppLockConfig =
        update(context) {
            it.copy(
                fingerprintUnlockEnabled = true,
                fingerprintMode = AppLockFingerprintMode.IN_APP,
                inAppFingerprintJson = profile.toJson(),
            )
        }

    fun enableDeviceFingerprint(context: Context): AppLockConfig =
        update(context) {
            it.copy(
                fingerprintUnlockEnabled = true,
                fingerprintMode = AppLockFingerprintMode.DEVICE,
            )
        }

    fun loadInAppFingerprint(context: Context): InAppFingerprintProfile? =
        InAppFingerprintProfile.fromJson(get(context).inAppFingerprintJson)

    fun verifyInAppFingerprint(context: Context, samples: List<FingerTouchSample>): Boolean {
        val profile = loadInAppFingerprint(context) ?: return false
        return InAppFingerprintEngine.verifyMatch(profile, samples)
    }

    fun defaultWallpaperCacheFile(context: Context): File =
        File(context.filesDir, "app_lock_default_wallpaper.jpg")

    suspend fun ensureDefaultWallpaperDownloaded(context: Context): String? = withContext(Dispatchers.IO) {
        val target = defaultWallpaperCacheFile(context)
        if (target.exists() && target.length() > 2048L) {
            return@withContext target.absolutePath
        }
        runCatching {
            val temp = File(context.filesDir, "app_lock_default_wallpaper.tmp")
            val conn = (URL(APP_LOCK_DEFAULT_WALLPAPER_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) SmilesleepApp/1.0")
            }
            conn.connect()
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    FileOutputStream(temp).use { out ->
                        input.copyTo(out)
                    }
                }
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(temp.absolutePath, opts)
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    if (target.exists()) target.delete()
                    temp.renameTo(target)
                    target.absolutePath
                } else {
                    temp.delete()
                    null
                }
            } else {
                null
            }
        }.getOrNull()
    }

    fun saveCustomWallpaperFromUri(context: Context, uri: Uri): String? = runCatching {
        val outFile = File(context.filesDir, "app_lock_wallpaper.jpg")
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxSide = 1440
        val scale = minOf(
            1f,
            maxSide.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1),
        )
        val scaled = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
        }
        if (scaled !== decoded) decoded.recycle()
        update(context) {
            it.copy(
                wallpaperId = "custom",
                wallpaperUserSelected = true,
                customWallpaperPath = outFile.absolutePath,
            )
        }
        outFile.absolutePath
    }.getOrNull()

    fun intrudersDir(context: Context): File =
        File(context.filesDir, "intruders").apply { mkdirs() }

    fun listIntruderPhotos(context: Context): List<IntruderPhotoItem> {
        val dir = intrudersDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".jpg", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { IntruderPhotoItem(file = it, timestampMs = it.lastModified()) }
            .orEmpty()
    }

    fun deleteIntruderPhoto(file: File) {
        runCatching { file.delete() }
    }

    fun clearIntruderPhotos(context: Context) {
        intrudersDir(context).listFiles()?.forEach { runCatching { it.delete() } }
    }
}
