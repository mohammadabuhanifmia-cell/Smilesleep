package com.example.smartcontrols

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

const val SMART_FILES_HIDER_VIDEO_URL =
    "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciqDfmuJRdqRdQWoSINE4JCxMgh8PZrOft5HsF1"

enum class VaultItemType(val id: String, val label: String) {
    IMAGE("image", "Photo"),
    VIDEO("video", "Video"),
    FILE("file", "File");

    companion object {
        fun fromId(id: String?): VaultItemType = entries.firstOrNull { it.id == id } ?: FILE
    }
}

enum class HiddenAppCoverMode(val id: String, val label: String, val description: String) {
    SILENT_HOME("silent_home", "Silent Exit", "Immediately closes back to Home without mentioning Smilesleep."),
    FAKE_UNAVAILABLE("fake_unavailable", "App Unavailable", "Shows a plain system \"App isn't available\" popup with no Smilesleep branding."),
    PASSCODE("passcode", "Ask Passcode", "Opens the blank lock screen directly to unlock.");

    companion object {
        fun fromId(id: String?): HiddenAppCoverMode =
            entries.firstOrNull { it.id == id } ?: SILENT_HOME
    }
}

data class VaultMediaItem(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val type: VaultItemType,
    val sizeBytes: Long,
    val addedAtMs: Long,
    val blobFileName: String,
    val thumbFileName: String = "",
    val backedUpToFolder: Boolean = false,
)

data class SmartVaultConfig(
    val items: List<VaultMediaItem> = emptyList(),
    val hiddenAppPackages: Set<String> = emptySet(),
    val backupFolderUri: String = "",
    val backupFolderLabel: String = "",
    val autoLockOnExit: Boolean = true,
    val hideAppsFromSearch: Boolean = true,
    val stealthGuardEnabled: Boolean = true,
    val hiddenAppCoverMode: HiddenAppCoverMode = HiddenAppCoverMode.SILENT_HOME,
    val vaultKeyBase64: String = "",
) {
    val hasBackupFolder: Boolean get() = backupFolderUri.isNotBlank()
    val totalCount: Int get() = items.size + hiddenAppPackages.size
}

/**
 * Encrypted, uninstall-surviving Smart Files & Apps Hider vault engine.
 *
 * - All photos, videos, and documents are encrypted with AES-256-GCM before being written to
 *   internal vault storage (`filesDir/smart_vault/blobs/`).
 * - When the user configures a Survival Folder (SAF `ACTION_OPEN_DOCUMENT_TREE`), a `.nomedia`
 *   marker plus every encrypted `.ssv` blob and `vault_manifest.json` are mirrored there so
 *   uninstalling and reinstalling Smilesleep never erases the vault.
 */
object SmartVaultPrefs {
    private const val PREFS_NAME = "smilesleep_smart_vault_prefs"
    private const val KEY_MANIFEST_JSON = "vault_manifest_json"
    private const val KEY_BACKUP_URI = "backup_folder_uri"
    private const val KEY_BACKUP_LABEL = "backup_folder_label"
    private const val KEY_AUTO_LOCK = "auto_lock_on_exit"
    private const val KEY_HIDE_FROM_SEARCH = "hide_apps_from_search"
    private const val KEY_STEALTH_GUARD = "stealth_guard_enabled"
    private const val KEY_HIDDEN_COVER_MODE = "hidden_app_cover_mode"
    private const val KEY_VAULT_KEY_B64 = "vault_master_key_b64"
    private const val KEY_HIDDEN_APPS = "hidden_app_packages"

    private const val MANIFEST_FILE_NAME = "vault_manifest.json"
    private const val BLOB_EXT = ".ssv"
    private const val THUMB_EXT = ".sst"
    private const val GCM_IV_LEN = 12
    private const val GCM_TAG_BITS = 128

    private val _config = MutableStateFlow(SmartVaultConfig())
    val config: StateFlow<SmartVaultConfig> = _config.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun vaultRootDir(context: Context): File =
        File(context.filesDir, "smart_vault").apply { mkdirs() }

    fun blobsDir(context: Context): File =
        File(vaultRootDir(context), "blobs").apply { mkdirs() }

    fun thumbsDir(context: Context): File =
        File(vaultRootDir(context), "thumbs").apply { mkdirs() }

    fun tempPreviewDir(context: Context): File =
        File(context.cacheDir, "vault_preview").apply { mkdirs() }

    fun clearTempPreviews(context: Context) {
        runCatching {
            tempPreviewDir(context).listFiles()?.forEach { runCatching { it.delete() } }
        }
    }

    private fun generateKeyBase64(): String {
        val raw = ByteArray(32)
        SecureRandom().nextBytes(raw)
        return Base64.encodeToString(raw, Base64.NO_WRAP)
    }

    private fun ensureKeyBase64(context: Context, existing: String): String {
        if (existing.isNotBlank()) return existing
        val generated = generateKeyBase64()
        prefs(context).edit().putString(KEY_VAULT_KEY_B64, generated).apply()
        return generated
    }

    private fun encryptBytes(plain: ByteArray, keyBase64: String): ByteArray {
        val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val iv = ByteArray(GCM_IV_LEN)
        SecureRandom().nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plain)
        return ByteArray(iv.size + encrypted.size).apply {
            System.arraycopy(iv, 0, this, 0, iv.size)
            System.arraycopy(encrypted, 0, this, iv.size, encrypted.size)
        }
    }

    private fun decryptBytes(payload: ByteArray, keyBase64: String): ByteArray {
        if (payload.size <= GCM_IV_LEN + 16) throw IllegalStateException("Corrupted vault file.")
        val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val iv = payload.copyOfRange(0, GCM_IV_LEN)
        val cipherText = payload.copyOfRange(GCM_IV_LEN, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherText)
    }

    fun load(context: Context): SmartVaultConfig {
        val p = prefs(context)
        val keyB64 = ensureKeyBase64(context, p.getString(KEY_VAULT_KEY_B64, "").orEmpty())
        val items = parseItemsJson(p.getString(KEY_MANIFEST_JSON, "").orEmpty())
        val hiddenSet = HashSet(p.getStringSet(KEY_HIDDEN_APPS, emptySet()).orEmpty())
        val cfg = SmartVaultConfig(
            items = items,
            hiddenAppPackages = hiddenSet,
            backupFolderUri = p.getString(KEY_BACKUP_URI, "").orEmpty(),
            backupFolderLabel = p.getString(KEY_BACKUP_LABEL, "").orEmpty(),
            autoLockOnExit = p.getBoolean(KEY_AUTO_LOCK, true),
            hideAppsFromSearch = p.getBoolean(KEY_HIDE_FROM_SEARCH, true),
            stealthGuardEnabled = p.getBoolean(KEY_STEALTH_GUARD, true),
            hiddenAppCoverMode = HiddenAppCoverMode.fromId(p.getString(KEY_HIDDEN_COVER_MODE, HiddenAppCoverMode.SILENT_HOME.id)),
            vaultKeyBase64 = keyB64,
        )
        _config.value = cfg
        loaded = true
        return cfg
    }

    fun get(context: Context): SmartVaultConfig = if (loaded) _config.value else load(context)

    private fun saveConfig(context: Context, cfg: SmartVaultConfig, syncFolderManifest: Boolean = true) {
        prefs(context).edit()
            .putString(KEY_MANIFEST_JSON, serializeItemsJson(cfg.items))
            .putStringSet(KEY_HIDDEN_APPS, HashSet(cfg.hiddenAppPackages))
            .putString(KEY_BACKUP_URI, cfg.backupFolderUri)
            .putString(KEY_BACKUP_LABEL, cfg.backupFolderLabel)
            .putBoolean(KEY_AUTO_LOCK, cfg.autoLockOnExit)
            .putBoolean(KEY_HIDE_FROM_SEARCH, cfg.hideAppsFromSearch)
            .putBoolean(KEY_STEALTH_GUARD, cfg.stealthGuardEnabled)
            .putString(KEY_HIDDEN_COVER_MODE, cfg.hiddenAppCoverMode.id)
            .putString(KEY_VAULT_KEY_B64, cfg.vaultKeyBase64)
            .apply()
        _config.value = cfg
        loaded = true
        SmartControlsService.syncFromPrefs(context)
        if (syncFolderManifest && cfg.backupFolderUri.isNotBlank()) {
            writeManifestToBackupFolder(context, cfg)
        }
    }

    fun updateSettings(context: Context, transform: (SmartVaultConfig) -> SmartVaultConfig): SmartVaultConfig {
        val next = transform(get(context))
        saveConfig(context, next, syncFolderManifest = true)
        return next
    }

    fun toggleHiddenApp(context: Context, packageName: String, hide: Boolean): SmartVaultConfig {
        val cur = get(context)
        val nextSet = cur.hiddenAppPackages.toMutableSet()
        if (hide) nextSet.add(packageName) else nextSet.remove(packageName)
        val next = cur.copy(hiddenAppPackages = nextSet)
        saveConfig(context, next, syncFolderManifest = true)
        return next
    }

    private fun serializeItemsJson(items: List<VaultMediaItem>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("displayName", item.displayName)
                    put("mimeType", item.mimeType)
                    put("type", item.type.id)
                    put("sizeBytes", item.sizeBytes)
                    put("addedAtMs", item.addedAtMs)
                    put("blobFileName", item.blobFileName)
                    put("thumbFileName", item.thumbFileName)
                    put("backedUpToFolder", item.backedUpToFolder)
                },
            )
        }
        return arr.toString()
    }

    private fun parseItemsJson(raw: String): List<VaultMediaItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val blob = o.optString("blobFileName").takeIf { it.isNotBlank() } ?: continue
                    add(
                        VaultMediaItem(
                            id = id,
                            displayName = o.optString("displayName", "Vault Item"),
                            mimeType = o.optString("mimeType", "application/octet-stream"),
                            type = VaultItemType.fromId(o.optString("type")),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            addedAtMs = o.optLong("addedAtMs", System.currentTimeMillis()),
                            blobFileName = blob,
                            thumbFileName = o.optString("thumbFileName", ""),
                            backedUpToFolder = o.optBoolean("backedUpToFolder", false),
                        ),
                    )
                }
            }.sortedByDescending { it.addedAtMs }
        }.getOrDefault(emptyList())
    }

    private fun serializeFullBackupManifest(cfg: SmartVaultConfig): String {
        return JSONObject().apply {
            put("version", 1)
            put("vaultKeyBase64", cfg.vaultKeyBase64)
            put("hiddenApps", JSONArray(cfg.hiddenAppPackages.toList()))
            put("items", JSONArray(serializeItemsJson(cfg.items)))
            put("updatedAtMs", System.currentTimeMillis())
        }.toString()
    }

    private fun treeFolderDisplayName(context: Context, treeUri: Uri): String = runCatching {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val afterColon = docId.substringAfter(":", docId)
        afterColon.ifBlank { "Selected Vault Folder" }
    }.getOrDefault("Vault Backup Folder")

    private fun listTreeChildren(context: Context, treeUri: Uri): Map<String, Uri> {
        val result = LinkedHashMap<String, Uri>()
        runCatching {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: continue
                    result[name] = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
        }
        return result
    }

    private fun writeBytesToTreeFile(
        context: Context,
        treeUri: Uri,
        existingChildren: Map<String, Uri>,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Boolean = runCatching {
        val existingUri = existingChildren[fileName]
        val targetUri = existingUri ?: run {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri),
            )
            DocumentsContract.createDocument(context.contentResolver, parentUri, mimeType, fileName)
        } ?: return@runCatching false
        context.contentResolver.openOutputStream(targetUri, "wt")?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: return@runCatching false
        true
    }.getOrDefault(false)

    private fun deleteTreeFileIfExists(context: Context, treeUri: Uri, fileName: String) {
        runCatching {
            val children = listTreeChildren(context, treeUri)
            val uri = children[fileName] ?: return@runCatching
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        }
    }

    private fun ensureNoMediaMarker(context: Context, treeUri: Uri, children: Map<String, Uri>) {
        if (!children.containsKey(".nomedia")) {
            writeBytesToTreeFile(context, treeUri, children, ".nomedia", "application/octet-stream", ByteArray(0))
        }
    }

    private fun writeManifestToBackupFolder(context: Context, cfg: SmartVaultConfig): Boolean {
        if (cfg.backupFolderUri.isBlank()) return false
        return runCatching {
            val treeUri = Uri.parse(cfg.backupFolderUri)
            val children = listTreeChildren(context, treeUri)
            ensureNoMediaMarker(context, treeUri, children)
            val jsonBytes = serializeFullBackupManifest(cfg).toByteArray(Charsets.UTF_8)
            writeBytesToTreeFile(context, treeUri, children, MANIFEST_FILE_NAME, "application/json", jsonBytes)
        }.getOrDefault(false)
    }

    /**
     * Connects an uninstall-safe SAF folder, restores any pre-existing vault manifest & encrypted
     * blobs from a prior install, and mirrors any current local vault items into the folder.
     * Returns pair of (restoredItemsCount, syncedItemsCount).
     */
    suspend fun connectAndSyncBackupFolder(context: Context, treeUri: Uri): Result<Pair<Int, Int>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                runCatching { context.contentResolver.takePersistableUriPermission(treeUri, flags) }

                val label = treeFolderDisplayName(context, treeUri)
                val children = listTreeChildren(context, treeUri)
                ensureNoMediaMarker(context, treeUri, children)

                var cur = get(context).copy(
                    backupFolderUri = treeUri.toString(),
                    backupFolderLabel = label,
                )
                val existingById = cur.items.associateBy { it.id }.toMutableMap()
                val restoredHiddenApps = cur.hiddenAppPackages.toMutableSet()
                var restoredCount = 0

                // 1) Import manifest from prior install if present
                val manifestUri = children[MANIFEST_FILE_NAME]
                if (manifestUri != null) {
                    val raw = context.contentResolver.openInputStream(manifestUri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }.orEmpty()
                    if (raw.isNotBlank()) {
                        val obj = runCatching { JSONObject(raw) }.getOrNull()
                        if (obj != null) {
                            val remoteKey = obj.optString("vaultKeyBase64", "")
                            if (remoteKey.isNotBlank() && cur.items.isEmpty()) {
                                cur = cur.copy(vaultKeyBase64 = remoteKey)
                            }
                            val hiddenArr = obj.optJSONArray("hiddenApps")
                            if (hiddenArr != null) {
                                for (i in 0 until hiddenArr.length()) {
                                    val pkg = hiddenArr.optString(i, "")
                                    if (pkg.isNotBlank()) restoredHiddenApps.add(pkg)
                                }
                            }
                            val itemsArr = obj.optJSONArray("items")
                            if (itemsArr != null) {
                                val remoteItems = parseItemsJson(itemsArr.toString())
                                for (item in remoteItems) {
                                    if (item.id !in existingById) {
                                        val remoteBlobUri = children[item.blobFileName]
                                        if (remoteBlobUri != null) {
                                            val blobBytes = context.contentResolver.openInputStream(remoteBlobUri)?.use {
                                                it.readBytes()
                                            }
                                            if (blobBytes != null && blobBytes.isNotEmpty()) {
                                                FileOutputStream(File(blobsDir(context), item.blobFileName)).use {
                                                    it.write(blobBytes)
                                                }
                                                if (item.thumbFileName.isNotBlank()) {
                                                    children[item.thumbFileName]?.let { tUri ->
                                                        runCatching {
                                                            context.contentResolver.openInputStream(tUri)?.use { tin ->
                                                                FileOutputStream(File(thumbsDir(context), item.thumbFileName)).use { tout ->
                                                                    tin.copyTo(tout)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                existingById[item.id] = item.copy(backedUpToFolder = true)
                                                restoredCount += 1
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2) Push all local blobs that aren't yet mirrored in the folder
                val refreshedChildren = listTreeChildren(context, treeUri)
                var syncedCount = 0
                val finalItems = existingById.values.sortedByDescending { it.addedAtMs }.map { item ->
                    val localBlob = File(blobsDir(context), item.blobFileName)
                    if (!item.backedUpToFolder || !refreshedChildren.containsKey(item.blobFileName)) {
                        if (localBlob.exists()) {
                            val ok = writeBytesToTreeFile(
                                context,
                                treeUri,
                                refreshedChildren,
                                item.blobFileName,
                                "application/octet-stream",
                                localBlob.readBytes(),
                            )
                            if (item.thumbFileName.isNotBlank()) {
                                val localThumb = File(thumbsDir(context), item.thumbFileName)
                                if (localThumb.exists() && !refreshedChildren.containsKey(item.thumbFileName)) {
                                    writeBytesToTreeFile(
                                        context,
                                        treeUri,
                                        refreshedChildren,
                                        item.thumbFileName,
                                        "application/octet-stream",
                                        localThumb.readBytes(),
                                    )
                                }
                            }
                            if (ok) syncedCount += 1
                            item.copy(backedUpToFolder = ok)
                        } else {
                            item
                        }
                    } else {
                        item
                    }
                }

                val updatedCfg = cur.copy(
                    items = finalItems,
                    hiddenAppPackages = restoredHiddenApps,
                )
                saveConfig(context, updatedCfg, syncFolderManifest = true)
                restoredCount to syncedCount
            }
        }

    private fun queryUriMeta(context: Context, uri: Uri): Pair<String, Long> {
        var name = "hidden_${System.currentTimeMillis()}"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0 && !c.isNull(nIdx)) name = c.getString(nIdx)
                    if (sIdx >= 0 && !c.isNull(sIdx)) size = c.getLong(sIdx)
                }
            }
        }
        return name to size
    }

    private fun detectItemType(mimeType: String, displayName: String): VaultItemType {
        val m = mimeType.lowercase()
        val n = displayName.lowercase()
        return when {
            m.startsWith("image/") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp") || n.endsWith(".gif") -> VaultItemType.IMAGE
            m.startsWith("video/") || n.endsWith(".mp4") || n.endsWith(".mkv") || n.endsWith(".mov") || n.endsWith(".webm") -> VaultItemType.VIDEO
            else -> VaultItemType.FILE
        }
    }

    private fun buildEncryptedThumbnail(context: Context, uri: Uri, type: VaultItemType, keyB64: String): ByteArray? =
        runCatching {
            val bmp: Bitmap? = when (type) {
                VaultItemType.IMAGE -> {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > 360 || bounds.outHeight / sample > 360) sample *= 2
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                }
                VaultItemType.VIDEO -> {
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, uri)
                        mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: mmr.frameAtTime
                    } finally {
                        runCatching { mmr.release() }
                    }
                }
                VaultItemType.FILE -> null
            }
            if (bmp == null) return@runCatching null
            val maxSide = 260
            val scale = minOf(1f, maxSide.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
            val scaled = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true,
                ).also { if (it !== bmp) bmp.recycle() }
            } else {
                bmp
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
            scaled.recycle()
            encryptBytes(out.toByteArray(), keyB64)
        }.getOrNull()

    data class ImportResult(
        val importedCount: Int,
        val mediaUrisPendingDelete: List<Uri>,
        val deletedDocumentsCount: Int,
    )

    suspend fun importUrisIntoVault(
        context: Context,
        uris: List<Uri>,
        deleteDocumentOriginals: Boolean,
    ): Result<ImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cur = get(context)
            val keyB64 = cur.vaultKeyBase64
            val addedItems = ArrayList<VaultMediaItem>()
            val pendingMediaDelete = ArrayList<Uri>()
            var deletedDocs = 0

            val backupUri = cur.backupFolderUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            val backupChildren = if (backupUri != null) {
                listTreeChildren(context, backupUri).also { ensureNoMediaMarker(context, backupUri, it) }
            } else {
                emptyMap()
            }

            for (uri in uris) {
                val (displayName, queriedSize) = queryUriMeta(context, uri)
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val type = detectItemType(mime, displayName)
                val plainBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: continue
                if (plainBytes.isEmpty()) continue

                val id = "v_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
                val blobName = "$id$BLOB_EXT"
                val encrypted = encryptBytes(plainBytes, keyB64)
                val blobFile = File(blobsDir(context), blobName)
                FileOutputStream(blobFile).use { fos ->
                    fos.write(encrypted)
                    fos.flush()
                }
                if (!blobFile.exists() || blobFile.length() == 0L) continue

                var thumbName = ""
                val encThumb = buildEncryptedThumbnail(context, uri, type, keyB64)
                if (encThumb != null) {
                    thumbName = "$id$THUMB_EXT"
                    FileOutputStream(File(thumbsDir(context), thumbName)).use { fos ->
                        fos.write(encThumb)
                        fos.flush()
                    }
                }

                var backedUp = false
                if (backupUri != null) {
                    backedUp = writeBytesToTreeFile(
                        context,
                        backupUri,
                        backupChildren,
                        blobName,
                        "application/octet-stream",
                        encrypted,
                    )
                    if (backedUp && encThumb != null && thumbName.isNotBlank()) {
                        writeBytesToTreeFile(
                            context,
                            backupUri,
                            backupChildren,
                            thumbName,
                            "application/octet-stream",
                            encThumb,
                        )
                    }
                }

                addedItems.add(
                    VaultMediaItem(
                        id = id,
                        displayName = displayName,
                        mimeType = mime,
                        type = type,
                        sizeBytes = if (queriedSize > 0L) queriedSize else plainBytes.size.toLong(),
                        addedAtMs = System.currentTimeMillis(),
                        blobFileName = blobName,
                        thumbFileName = thumbName,
                        backedUpToFolder = backedUp,
                    ),
                )

                // Safely remove original ONLY after encrypted copy is verified on disk
                if (deleteDocumentOriginals && DocumentsContract.isDocumentUri(context, uri)) {
                    val removed = runCatching {
                        DocumentsContract.deleteDocument(context.contentResolver, uri)
                    }.getOrDefault(false)
                    if (removed) deletedDocs += 1
                } else {
                    val mediaStoreUri = resolveMediaStoreUri(context, uri)
                    if (mediaStoreUri != null) {
                        pendingMediaDelete.add(mediaStoreUri)
                    }
                }
            }

            if (addedItems.isNotEmpty()) {
                val updated = cur.copy(items = (addedItems + cur.items).sortedByDescending { it.addedAtMs })
                saveConfig(context, updated, syncFolderManifest = true)
            }
            ImportResult(
                importedCount = addedItems.size,
                mediaUrisPendingDelete = pendingMediaDelete,
                deletedDocumentsCount = deletedDocs,
            )
        }
    }

    private fun resolveMediaStoreUri(context: Context, uri: Uri): Uri? = runCatching {
        if (uri.authority == MediaStore.AUTHORITY) return@runCatching uri
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.getMediaUri(context, uri)
        } else {
            uri
        }
    }.getOrNull()

    suspend fun loadDecryptedThumbnail(context: Context, item: VaultMediaItem): Bitmap? =
        withContext(Dispatchers.IO) {
            if (item.thumbFileName.isBlank()) return@withContext null
            runCatching {
                val keyB64 = get(context).vaultKeyBase64
                val f = File(thumbsDir(context), item.thumbFileName)
                if (!f.exists()) return@runCatching null
                val plain = decryptBytes(f.readBytes(), keyB64)
                BitmapFactory.decodeByteArray(plain, 0, plain.size)
            }.getOrNull()
        }

    suspend fun decryptItemToTempFile(context: Context, item: VaultMediaItem): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val keyB64 = get(context).vaultKeyBase64
                val blob = File(blobsDir(context), item.blobFileName)
                if (!blob.exists()) throw IllegalStateException("Encrypted file missing from local vault.")
                val plain = decryptBytes(blob.readBytes(), keyB64)
                val ext = item.displayName.substringAfterLast('.', "").takeIf { it.length in 1..6 }
                    ?: when (item.type) {
                        VaultItemType.IMAGE -> "jpg"
                        VaultItemType.VIDEO -> "mp4"
                        VaultItemType.FILE -> "bin"
                    }
                val out = File(tempPreviewDir(context), "${item.id}.$ext")
                FileOutputStream(out).use { fos ->
                    fos.write(plain)
                    fos.flush()
                }
                out
            }
        }

    suspend fun restoreItemToDevice(context: Context, item: VaultMediaItem): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val keyB64 = get(context).vaultKeyBase64
                val blob = File(blobsDir(context), item.blobFileName)
                if (!blob.exists()) throw IllegalStateException("Vault file not found.")
                val plain = decryptBytes(blob.readBytes(), keyB64)

                val savedPathLabel: String
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val collection = when (item.type) {
                        VaultItemType.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        VaultItemType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        VaultItemType.FILE -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
                    }
                    val relativePath = when (item.type) {
                        VaultItemType.IMAGE -> "${Environment.DIRECTORY_PICTURES}/SmilesleepRestored"
                        VaultItemType.VIDEO -> "${Environment.DIRECTORY_MOVIES}/SmilesleepRestored"
                        VaultItemType.FILE -> "${Environment.DIRECTORY_DOWNLOADS}/SmilesleepRestored"
                    }
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, item.displayName)
                        put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val outUri = context.contentResolver.insert(collection, values)
                        ?: throw IllegalStateException("Could not create restored file in device storage.")
                    context.contentResolver.openOutputStream(outUri)?.use { out ->
                        out.write(plain)
                        out.flush()
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    context.contentResolver.update(outUri, values, null, null)
                    savedPathLabel = relativePath
                } else {
                    val dir = when (item.type) {
                        VaultItemType.IMAGE -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                        VaultItemType.VIDEO -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
                        VaultItemType.FILE -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    }
                    val sub = File(dir, "SmilesleepRestored").apply { mkdirs() }
                    val dest = File(sub, item.displayName)
                    FileOutputStream(dest).use { out ->
                        out.write(plain)
                        out.flush()
                    }
                    MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf(item.mimeType), null)
                    savedPathLabel = dest.absolutePath
                }

                // Remove from vault after successful restoration
                deleteVaultItemInternal(context, item)
                savedPathLabel
            }
        }

    suspend fun deleteVaultItem(context: Context, item: VaultMediaItem): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching { deleteVaultItemInternal(context, item) }
        }

    private fun deleteVaultItemInternal(context: Context, item: VaultMediaItem) {
        runCatching { File(blobsDir(context), item.blobFileName).delete() }
        if (item.thumbFileName.isNotBlank()) {
            runCatching { File(thumbsDir(context), item.thumbFileName).delete() }
        }
        val cur = get(context)
        if (cur.backupFolderUri.isNotBlank()) {
            val treeUri = Uri.parse(cur.backupFolderUri)
            deleteTreeFileIfExists(context, treeUri, item.blobFileName)
            if (item.thumbFileName.isNotBlank()) {
                deleteTreeFileIfExists(context, treeUri, item.thumbFileName)
            }
        }
        val next = cur.copy(items = cur.items.filterNot { it.id == item.id })
        saveConfig(context, next, syncFolderManifest = true)
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(java.util.Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}
