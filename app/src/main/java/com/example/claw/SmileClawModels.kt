package com.example.claw

import android.content.Context
import android.os.Environment
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import java.util.Locale

data class ImportedGgufModel(
    val id: String,
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
)

data class SmileClawModelVariant(
    val id: String,
    val fileName: String,
    val displayLabel: String,
    val sizeLabel: String,
    val approxSizeBytes: Long,
    val downloadUrl: String,
    val familyLabel: String = "LFM3-1.7B",
    val isMemoryTight: Boolean = false,
    val isRecommended: Boolean = false,
    val isLighter: Boolean = false,
    val isImported: Boolean = false,
    val supportsReasoning: Boolean = false,
    val customFilePath: String? = null,
) {
    fun resolveFile(context: Context): File {
        if (!customFilePath.isNullOrBlank()) return File(customFilePath)
        val persistent = File(resolvePersistentModelsDir(context), fileName)
        if (persistent.exists() && persistent.length() > 0L) return persistent
        val legacy = File(File(context.filesDir, MODELS_DIR_NAME), fileName)
        if (legacy.exists() && legacy.length() > 0L) return legacy
        return persistent
    }

    fun resolvePartFile(context: Context): File {
        val target = resolveFile(context)
        return File(target.parentFile, "${target.name}.part")
    }
}

fun inferGgufSupportsReasoning(fileName: String): Boolean {
    val lower = fileName.lowercase(Locale.US)
    if (lower.contains("lfm2.5") || lower.contains("lfm-2.5")) return false
    return listOf("lfm3", "lfm-3", "think", "reason", "deepseek-r1", "r1-", "-r1", "qwen3", "qwq")
        .any { lower.contains(it) }
}

data class OpenRouterModelInfo(
    val id: String,
    val name: String,
    val contextLength: Int,
    val promptPrice: Double,
    val completionPrice: Double,
    val supportsReasoning: Boolean,
    val description: String = "",
) {
    val isFree: Boolean
        get() = (promptPrice <= 0.0 && completionPrice <= 0.0) || id.endsWith(":free", ignoreCase = true)

    val priceLabel: String
        get() = if (isFree) {
            "FREE"
        } else {
            val perMillionIn = promptPrice * 1_000_000.0
            val perMillionOut = completionPrice * 1_000_000.0
            String.format(Locale.US, "$%.2f / $%.2f per 1M", perMillionIn, perMillionOut)
        }

    val contextLabel: String
        get() = when {
            contextLength >= 1_000_000 -> "${contextLength / 1_000_000}M ctx"
            contextLength >= 1_000 -> "${contextLength / 1_000}K ctx"
            contextLength > 0 -> "$contextLength ctx"
            else -> ""
        }
}

data class OpenRouterKeyInfo(
    val maskedKey: String = "",
    val label: String = "",
    val isVerified: Boolean = false,
    val syncedToAccount: Boolean = false,
    val hasKey: Boolean = false,
    val limitRemainingText: String? = null,
)

enum class SmileClawProviderMode {
    OFFLINE,
    OPENROUTER,
}

const val OPENROUTER_MODEL_PREFIX = "openrouter:"
const val DEFAULT_OPENROUTER_MODEL_ID = "liquid/lfm-3-1.7b:free"
const val MODELS_DIR_NAME = "models"
const val PERSISTENT_MODELS_FOLDER_NAME = "SmilesleepModels"

/**
 * Returns the uninstall-safe public Downloads/SmilesleepModels folder when writable by this install,
 * falling back cleanly to the app-private filesDir/models directory on Scoped Storage restrictions.
 */
fun resolvePersistentModelsDir(context: Context): File {
    val publicDownloads = runCatching {
        @Suppress("DEPRECATION")
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    }.getOrNull()
    if (publicDownloads != null) {
        val candidate = File(publicDownloads, PERSISTENT_MODELS_FOLDER_NAME)
        val usable = runCatching {
            if (!candidate.exists()) candidate.mkdirs()
            if (candidate.exists() && candidate.canWrite()) {
                val probe = File(candidate, ".write_probe")
                probe.writeBytes(byteArrayOf(1))
                probe.delete()
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (usable) return candidate
    }
    return File(context.filesDir, MODELS_DIR_NAME).apply { mkdirs() }
}
const val EXPLORE_HUB_COVER_IMAGE_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3d5mmKlVzxfFWgkiHjIBqZXU6clO85yCtuAa"
const val EXPLORE_HUB_DRAWER_ICON_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqFlCgUFl2vBzNOXcpQrLY1xlfosCdEKmt8Vg6"
const val SMILE_CLAW_ICON_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMPCZZvT40p6d9ErxLCBP8JWK5f1GiwAeRYqT"
const val WISDOM_HUB_IDEA_GIF_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqDTOKj1dqRdQWoSINE4JCxMgh8PZrOft5HsF1"
const val SHARE_KNOWLEDGE_IDEA_GIF_URL = WISDOM_HUB_IDEA_GIF_URL
const val WISDOM_HUB_BG_TILE_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq4Q6Yb7ieEucslIMYBngkedJvZUCrDw8t3hjW"
const val WISDOM_HUB_LIKE_BURST_GIF_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqE1nRfSzYukHbWZVflhsSUqc4Fv96GQPOt1M5"
const val SMART_CONTROLS_ICON_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMfhSMn40p6d9ErxLCBP8JWK5f1GiwAeRYqT4"
const val DOUBLE_TAP_PREVIEW_VIDEO_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqVuKlf5JNqlxwHnS7YPMJ4Fp9U521v3fOgr6t"
const val FOCUS_MODE_PREVIEW_VIDEO_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqNXCoZTAr4FwgSu2jPvp5IXYLyRmxBEH0KZ6U"

val LFM3_DEFAULT_CATALOG: List<SmileClawModelVariant> = listOf(
    SmileClawModelVariant(
        id = "LFM2.5-1.2B-Instruct-QAD-Q4_0.gguf",
        fileName = "LFM2.5-1.2B-Instruct-QAD-Q4_0.gguf",
        displayLabel = "LFM2.5-1.2B-Instruct-QAD-Q4_0.gguf",
        sizeLabel = "696 MB",
        approxSizeBytes = 695_755_488L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM2.5-1.2B-Instruct-GGUF/resolve/main/LFM2.5-1.2B-Instruct-QAD-Q4_0.gguf",
        familyLabel = "LFM2.5-1.2B-Instruct",
        isLighter = true,
        isRecommended = true,
        supportsReasoning = false,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-Q4_K_M.gguf",
        fileName = "LFM3-1.7B-Q4_K_M.gguf",
        displayLabel = "LFM3-1.7B-Q4_K_M.gguf",
        sizeLabel = "1.10 GB",
        approxSizeBytes = 1_099_627_808L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-Q4_K_M.gguf",
        familyLabel = "LFM3-1.7B",
        isRecommended = true,
        supportsReasoning = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-Q5_K_M.gguf",
        fileName = "LFM3-1.7B-Q5_K_M.gguf",
        displayLabel = "LFM3-1.7B-Q5_K_M.gguf",
        sizeLabel = "1.26 GB",
        approxSizeBytes = 1_352_914_698L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-Q5_K_M.gguf",
        familyLabel = "LFM3-1.7B",
        supportsReasoning = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-NVFP4.gguf",
        fileName = "LFM3-1.7B-NVFP4.gguf",
        displayLabel = "LFM3-1.7B-NVFP4.gguf",
        sizeLabel = "1.28 GB",
        approxSizeBytes = 1_374_389_534L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-NVFP4.gguf",
        familyLabel = "LFM3-1.7B",
        supportsReasoning = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-Q6_K.gguf",
        fileName = "LFM3-1.7B-Q6_K.gguf",
        displayLabel = "LFM3-1.7B-Q6_K.gguf",
        sizeLabel = "1.43 GB",
        approxSizeBytes = 1_535_450_808L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-Q6_K.gguf",
        familyLabel = "LFM3-1.7B",
        supportsReasoning = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-BF16.gguf",
        fileName = "LFM3-1.7B-BF16.gguf",
        displayLabel = "LFM3-1.7B-BF16.gguf",
        sizeLabel = "3.47 GB",
        approxSizeBytes = 3_725_884_928L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-BF16.gguf",
        familyLabel = "LFM3-1.7B",
        isMemoryTight = true,
        supportsReasoning = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-F16.gguf",
        fileName = "LFM3-1.7B-F16.gguf",
        displayLabel = "LFM3-1.7B-F16.gguf",
        sizeLabel = "3.47 GB",
        approxSizeBytes = 3_725_884_928L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-F16.gguf",
        familyLabel = "LFM3-1.7B",
        isMemoryTight = true,
        supportsReasoning = true,
    ),
)

sealed interface ModelDownloadState {
    data object Idle : ModelDownloadState

    data class Downloading(
        val modelId: String,
        val fileName: String,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val bytesPerSec: Long,
    ) : ModelDownloadState {
        val progress: Float
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
        val percent: Int
            get() = (progress * 100f).toInt().coerceIn(0, 100)
    }

    data class Paused(
        val modelId: String,
        val fileName: String,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val waitingForNetwork: Boolean = false,
        val reason: String? = null,
    ) : ModelDownloadState {
        val progress: Float
            get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
        val percent: Int
            get() = (progress * 100f).toInt().coerceIn(0, 100)
    }

    data class Completed(
        val modelId: String,
        val fileName: String,
        val filePath: String,
        val totalBytes: Long,
    ) : ModelDownloadState

    data class Error(
        val modelId: String,
        val fileName: String,
        val message: String,
    ) : ModelDownloadState
}

sealed interface EngineState {
    data object Unloaded : EngineState
    data class Loading(val modelName: String) : EngineState
    data class Ready(val modelId: String, val modelName: String, val modelPath: String) : EngineState
    data class Error(val modelName: String, val message: String) : EngineState
}

/**
 * Detects RTL vs LTR directionality from the first strong directional Unicode character
 * so mixed Arabic, English, and code blocks render cleanly without overlap or clipping.
 */
fun detectTextDirection(text: String): LayoutDirection {
    for (ch in text) {
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE -> return LayoutDirection.Rtl

            Character.DIRECTIONALITY_LEFT_TO_RIGHT,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE -> return LayoutDirection.Ltr
        }
    }
    return LayoutDirection.Ltr
}

fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) {
        String.format(Locale.US, "%.2f GB", gb)
    } else {
        val mb = bytes / (1024.0 * 1024.0)
        String.format(Locale.US, "%.1f MB", mb)
    }
}
