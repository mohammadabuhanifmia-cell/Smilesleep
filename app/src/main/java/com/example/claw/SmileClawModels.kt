package com.example.claw

import android.content.Context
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
    val isMemoryTight: Boolean = false,
    val isRecommended: Boolean = false,
    val isImported: Boolean = false,
    val customFilePath: String? = null,
) {
    fun resolveFile(context: Context): File {
        if (!customFilePath.isNullOrBlank()) return File(customFilePath)
        val dir = File(context.filesDir, MODELS_DIR_NAME)
        return File(dir, fileName)
    }

    fun resolvePartFile(context: Context): File {
        val target = resolveFile(context)
        return File(target.parentFile, "${target.name}.part")
    }
}

const val MODELS_DIR_NAME = "models"
const val EXPLORE_HUB_COVER_IMAGE_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq3d5mmKlVzxfFWgkiHjIBqZXU6clO85yCtuAa"
const val SMILE_CLAW_ICON_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqMPCZZvT40p6d9ErxLCBP8JWK5f1GiwAeRYqT"

val LFM3_DEFAULT_CATALOG: List<SmileClawModelVariant> = listOf(
    SmileClawModelVariant(
        id = "LFM3-1.7B-BF16.gguf",
        fileName = "LFM3-1.7B-BF16.gguf",
        displayLabel = "LFM3-1.7B-BF16.gguf",
        sizeLabel = "3.47 GB",
        approxSizeBytes = 3_725_884_928L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-BF16.gguf",
        isMemoryTight = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-F16.gguf",
        fileName = "LFM3-1.7B-F16.gguf",
        displayLabel = "LFM3-1.7B-F16.gguf",
        sizeLabel = "3.47 GB",
        approxSizeBytes = 3_725_884_928L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-F16.gguf",
        isMemoryTight = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-NVFP4.gguf",
        fileName = "LFM3-1.7B-NVFP4.gguf",
        displayLabel = "LFM3-1.7B-NVFP4.gguf",
        sizeLabel = "1.28 GB",
        approxSizeBytes = 1_374_389_534L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-NVFP4.gguf",
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-Q4_K_M.gguf",
        fileName = "LFM3-1.7B-Q4_K_M.gguf",
        displayLabel = "LFM3-1.7B-Q4_K_M.gguf",
        sizeLabel = "1.10 GB",
        approxSizeBytes = 1_099_627_808L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-Q4_K_M.gguf",
        isRecommended = true,
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-Q5_K_M.gguf",
        fileName = "LFM3-1.7B-Q5_K_M.gguf",
        displayLabel = "LFM3-1.7B-Q5_K_M.gguf",
        sizeLabel = "1.26 GB",
        approxSizeBytes = 1_352_914_698L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-Q5_K_M.gguf",
    ),
    SmileClawModelVariant(
        id = "LFM3-1.7B-Q6_K.gguf",
        fileName = "LFM3-1.7B-Q6_K.gguf",
        displayLabel = "LFM3-1.7B-Q6_K.gguf",
        sizeLabel = "1.43 GB",
        approxSizeBytes = 1_535_450_808L,
        downloadUrl = "https://huggingface.co/LiquidAI/LFM3-1.7B-GGUF/resolve/main/LFM3-1.7B-Q6_K.gguf",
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
