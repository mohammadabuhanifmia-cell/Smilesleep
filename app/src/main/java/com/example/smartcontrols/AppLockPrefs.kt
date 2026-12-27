package com.example.smartcontrols

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

const val APP_LOCK_PREVIEW_VIDEO_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqNJzp2zAr4FwgSu2jPvp5IXYLyRmxBEH0KZ6U"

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
)

val APP_LOCK_WALLPAPERS: List<AppLockWallpaperPreset> = listOf(
    AppLockWallpaperPreset("pure_black", "Pure Black", 0xFF050505L, 0xFF141414L, isLightSurface = false),
    AppLockWallpaperPreset("snow_white", "Snow White", 0xFFFFFFFFL, 0xFFF2F2F2L, isLightSurface = true),
    AppLockWallpaperPreset("matte_slate", "Matte Slate", 0xFF1C2026L, 0xFF2D333BL, isLightSurface = false),
    AppLockWallpaperPreset("charcoal_grid", "Charcoal Grid", 0xFF101010L, 0xFF232323L, isLightSurface = false),
    AppLockWallpaperPreset("soft_sand", "Soft Sand", 0xFFF5F1EAL, 0xFFE6DECEL, isLightSurface = true),
    AppLockWallpaperPreset("midnight", "Midnight Ink", 0xFF0B0F19L, 0xFF1E293BL, isLightSurface = false),
)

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
    val faceUnlockEnabled: Boolean = false,
    val faceTemplateJson: String = "",
    val wallpaperId: String = "pure_black",
    val customWallpaperPath: String = "",
    val lockedPackages: Set<String> = emptySet(),
) {
    val hasSecret: Boolean get() = secretHash.isNotBlank() && secretSalt.isNotBlank()
    val hasSecurityQuestion: Boolean get() = securityQuestion.isNotBlank() && securityAnswerHash.isNotBlank()
    val hasFaceTemplate: Boolean get() = faceTemplateJson.isNotBlank()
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
    private const val KEY_FACE_UNLOCK = "face_unlock_enabled"
    private const val KEY_FACE_TEMPLATE = "face_template_json"
    private const val KEY_WALLPAPER_ID = "wallpaper_id"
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
            faceUnlockEnabled = p.getBoolean(KEY_FACE_UNLOCK, false),
            faceTemplateJson = p.getString(KEY_FACE_TEMPLATE, "").orEmpty(),
            wallpaperId = p.getString(KEY_WALLPAPER_ID, "pure_black").orEmpty().ifBlank { "pure_black" },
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
            .putBoolean(KEY_FACE_UNLOCK, next.faceUnlockEnabled)
            .putString(KEY_FACE_TEMPLATE, next.faceTemplateJson)
            .putString(KEY_WALLPAPER_ID, next.wallpaperId)
            .putString(KEY_CUSTOM_WALLPAPER, next.customWallpaperPath)
            .putStringSet(KEY_LOCKED_PACKAGES, HashSet(next.lockedPackages))
            .apply()
        _config.value = next
        return next
    }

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

    fun saveFaceTemplate(context: Context, signature: FloatArray): AppLockConfig {
        val arr = JSONArray()
        for (v in signature) {
            arr.put(v.toDouble())
        }
        return update(context) {
            it.copy(faceTemplateJson = arr.toString(), faceUnlockEnabled = true)
        }
    }

    fun loadFaceTemplate(context: Context): FloatArray? {
        val raw = get(context).faceTemplateJson
        if (raw.isBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            FloatArray(arr.length()) { i -> arr.optDouble(i, 0.0).toFloat() }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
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
            it.copy(wallpaperId = "custom", customWallpaperPath = outFile.absolutePath)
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
