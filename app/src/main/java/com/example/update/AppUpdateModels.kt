package com.example.update

import com.example.BuildConfig

const val SMILESLEEP_GITHUB_OWNER = "mohammadabuhanifmia-cell"
const val SMILESLEEP_GITHUB_REPO = "Smilesleep"
const val SMILESLEEP_GITHUB_RELEASES_API =
    "https://api.github.com/repos/$SMILESLEEP_GITHUB_OWNER/$SMILESLEEP_GITHUB_REPO/releases?per_page=25"

const val UPDATE_MODE_MANUAL = "manual"
const val UPDATE_MODE_AUTO = "auto"

const val DEFAULT_UPDATE_COVER_IMAGE_URL =
    "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ_jbRZ3B1fmRFKPwxWQy3NEhmozEGYUOjgEeCcUHUXbQ&s=10"

data class AppUpdateRelease(
    val id: String = "",
    val mode: String = UPDATE_MODE_MANUAL,
    val releaseTag: String = "",
    val versionName: String = "",
    val versionCode: Int = 0,
    val apkUrl: String = "",
    val apkSizeBytes: Long = 0L,
    val title: String = "",
    val description: String = "",
    val coverImageUrl: String = "",
    val notices: String = "",
    val forceUpdate: Boolean = false,
    val publishedAtMs: Long = 0L,
    val publishedBy: String = "",
    val isActive: Boolean = false,
) {
    fun displayVersion(): String = VersionHelper.formatDisplayVersion(
        versionName.ifBlank { releaseTag },
        versionCode,
    )

    fun effectiveTitle(): String = title.trim().ifBlank {
        "Smilesleep ${displayVersion()} is here"
    }

    fun effectiveDescription(): String = description.trim().ifBlank {
        "A fresh update with smoother performance, clearer alarms, and refined sleep tracking is ready to install."
    }

    fun effectiveCoverImageUrl(): String =
        coverImageUrl.trim().takeIf { ReleaseTextSanitizer.isSafePublicHttpsUrl(it) }
            ?: DEFAULT_UPDATE_COVER_IMAGE_URL

    fun isValidForDelivery(): Boolean =
        apkUrl.startsWith("https://") &&
            (versionCode > 0 || versionName.isNotBlank() || releaseTag.isNotBlank())
}

data class GitHubReleaseInfo(
    val id: Long,
    val tagName: String,
    val name: String,
    val body: String,
    val apkUrl: String,
    val apkName: String,
    val apkSizeBytes: Long,
    val publishedAtIso: String,
    val publishedAtMs: Long,
    val versionCode: Int,
    val isPrerelease: Boolean = false,
    val isLatest: Boolean = false,
) {
    fun displayVersion(): String = VersionHelper.formatDisplayVersion(tagName, versionCode)
}

data class AppUpdateDraft(
    val title: String,
    val description: String,
    val notices: String = "",
    val usedAi: Boolean = false,
)

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(
        val progressPct: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
        val versionName: String,
        val versionCode: Int,
        val releaseTag: String,
        val apkUrl: String,
    ) : UpdateDownloadState

    data class ReadyToInstall(
        val apkPath: String,
        val versionName: String,
        val versionCode: Int,
        val releaseTag: String,
        val fileSizeBytes: Long,
    ) : UpdateDownloadState

    data class Failed(
        val errorMessage: String,
        val versionName: String,
        val versionCode: Int,
        val releaseTag: String,
        val apkUrl: String,
        val expectedSizeBytes: Long = 0L,
    ) : UpdateDownloadState
}

object VersionHelper {

    fun currentInstalledCode(): Int = BuildConfig.VERSION_CODE

    fun currentInstalledName(): String = BuildConfig.VERSION_NAME

    fun currentInstalledDisplay(): String {
        val code = BuildConfig.VERSION_CODE
        val name = BuildConfig.VERSION_NAME
        // In CI: VERSION_CODE=35 gives versionName="1.35" and GitHub tag="v1.0.35"
        return if (code > 1 && name == "1.$code") {
            "v1.0.$code"
        } else if (name.startsWith("v", ignoreCase = true)) {
            name
        } else {
            "v$name"
        }
    }

    /**
     * Extracts numeric build/version code from tags like "v1.0.36", "1.36", "Smilesleep-v1.0.36.apk".
     */
    fun extractVersionCode(raw: String): Int {
        val clean = raw.trim()
        if (clean.isBlank()) return 0
        val threePart = Regex("""v?(\d+)\.(\d+)\.(\d+)""", RegexOption.IGNORE_CASE).find(clean)
        if (threePart != null) {
            val major = threePart.groupValues[1].toIntOrNull() ?: 0
            val minor = threePart.groupValues[2].toIntOrNull() ?: 0
            val patch = threePart.groupValues[3].toIntOrNull() ?: 0
            return if (major == 1 && minor == 0) {
                patch
            } else {
                major * 10000 + minor * 100 + patch
            }
        }
        val twoPart = Regex("""v?(\d+)\.(\d+)""", RegexOption.IGNORE_CASE).find(clean)
        if (twoPart != null) {
            val major = twoPart.groupValues[1].toIntOrNull() ?: 0
            val minor = twoPart.groupValues[2].toIntOrNull() ?: 0
            return if (major == 1) minor else major * 1000 + minor
        }
        return Regex("""(\d+)""").find(clean)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    fun normalizeTag(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("v", ignoreCase = true)) {
            "v" + trimmed.substring(1)
        } else {
            "v$trimmed"
        }
    }

    fun formatDisplayVersion(rawVersion: String, versionCode: Int): String {
        val clean = rawVersion.trim()
        return when {
            clean.isNotBlank() -> normalizeTag(clean)
            versionCode > 0 -> "v1.0.$versionCode"
            else -> "Latest"
        }
    }

    fun isNewerThanInstalled(
        remoteVersionCode: Int,
        remoteVersionName: String,
        installedCode: Int = currentInstalledCode(),
        installedName: String = currentInstalledName(),
    ): Boolean {
        val effectiveRemoteCode = if (remoteVersionCode > 0) remoteVersionCode else extractVersionCode(remoteVersionName)
        if (effectiveRemoteCode > 0 && installedCode > 0) {
            if (effectiveRemoteCode != installedCode) {
                return effectiveRemoteCode > installedCode
            }
        }
        val remoteSem = parseSemverTuple(remoteVersionName)
        val localSem = parseSemverTuple(installedName)
        if (remoteSem != null && localSem != null) {
            for (i in 0 until 3) {
                if (remoteSem[i] != localSem[i]) return remoteSem[i] > localSem[i]
            }
        }
        return false
    }

    fun isNewerThan(
        candidateCode: Int,
        candidateTag: String,
        referenceCode: Int,
        referenceTag: String,
    ): Boolean {
        val cCode = if (candidateCode > 0) candidateCode else extractVersionCode(candidateTag)
        val rCode = if (referenceCode > 0) referenceCode else extractVersionCode(referenceTag)
        if (cCode > 0 && rCode > 0 && cCode != rCode) return cCode > rCode
        val cSem = parseSemverTuple(candidateTag)
        val rSem = parseSemverTuple(referenceTag)
        if (cSem != null && rSem != null) {
            for (i in 0 until 3) {
                if (cSem[i] != rSem[i]) return cSem[i] > rSem[i]
            }
        }
        return false
    }

    private fun parseSemverTuple(raw: String): List<Int>? {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
        val nums = Regex("""\d+""").findAll(clean).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.isEmpty()) return null
        return listOf(nums.getOrElse(0) { 0 }, nums.getOrElse(1) { 0 }, nums.getOrElse(2) { 0 })
    }
}

object ReleaseTextSanitizer {
    private val secretPatterns = listOf(
        Regex("""(?i)\b(gsk|sk|pk|ghp|gho|ghu|ghs|ghr|xoxb|xoxp|AIza)[A-Za-z0-9_\-]{12,}"""),
        Regex("""(?i)(api[_-]?key|secret|token|password|keystore|store_password|key_password|bearer)\s*[:=]\s*[^\s,;]+"""),
        Regex("""(?i)\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b"""),
        Regex("""https?://[^\s]*?(token|key|sig|secret|auth)=[^\s]*""", RegexOption.IGNORE_CASE),
        Regex("""(/home/|/Users/|C:\\|/app/applet/)[^\s,;)]+"""),
    )

    fun sanitize(raw: String, maxLen: Int = 1800): String {
        var text = raw.replace("\r\n", "\n").trim()
        secretPatterns.forEach { regex ->
            text = text.replace(regex, "")
        }
        text = text.replace(Regex("""[ \t]{2,}"""), " ")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
        return text.take(maxLen)
    }

    fun isSafePublicHttpsUrl(url: String): Boolean {
        val clean = url.trim()
        if (!clean.startsWith("https://")) return false
        if (clean.length > 1000) return false
        if (clean.contains(" ") || clean.contains("\n")) return false
        val lower = clean.lowercase()
        if (lower.contains("token=") || lower.contains("api_key=") || lower.contains("secret=")) return false
        return true
    }
}
