package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.update.AppUpdateRelease
import com.example.update.DEFAULT_UPDATE_COVER_IMAGE_URL
import com.example.update.ReleaseTextSanitizer
import com.example.update.UPDATE_MODE_AUTO
import com.example.update.UPDATE_MODE_MANUAL
import com.example.update.VersionHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Firestore repository for Smilesleep's live In-App Update channel.
 * - `app_config/app_update` holds the active release + update mode (manual/auto).
 * - `app_updates/{updateId}` stores the published release history / changelog.
 */
class FirestoreAppUpdateRepository(context: Context) {
    private val appContext = context.applicationContext
    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }

    companion object {
        const val COLLECTION_APP_CONFIG = "app_config"
        const val DOC_APP_UPDATE = "app_update"
        const val COLLECTION_APP_UPDATES = "app_updates"
    }

    fun observeActiveUpdate(): Flow<Result<AppUpdateRelease?>> =
        db.collection(COLLECTION_APP_CONFIG)
            .document(DOC_APP_UPDATE)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    Result.success(null)
                } else {
                    Result.success(snap.toAppUpdateReleaseOrNull(isActive = true))
                }
            }
            .catch { err ->
                if (err is CancellationException) throw err
                val msg = handleFirestoreError(err, OperationType.GET, "$COLLECTION_APP_CONFIG/$DOC_APP_UPDATE")
                emit(Result.failure(Exception(msg)))
            }

    fun observeUpdateHistory(): Flow<Result<List<AppUpdateRelease>>> =
        db.collection(COLLECTION_APP_UPDATES)
            .orderBy("publishedAtMs", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snap ->
                val list = snap.documents.mapNotNull { it.toAppUpdateReleaseOrNull(isActive = false) }
                Result.success(list)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                val msg = handleFirestoreError(err, OperationType.LIST, COLLECTION_APP_UPDATES)
                emit(Result.failure(Exception(msg)))
            }

    suspend fun setUpdateMode(mode: String): Result<String> = try {
        val cleanMode = if (mode == UPDATE_MODE_AUTO) UPDATE_MODE_AUTO else UPDATE_MODE_MANUAL
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in as Admin to change update mode."))
        val payload = hashMapOf<String, Any>(
            "mode" to cleanMode,
            "publishedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection(COLLECTION_APP_CONFIG)
            .document(DOC_APP_UPDATE)
            .set(payload, SetOptions.merge())
            .await()
        Result.success(cleanMode)
    } catch (err: Exception) {
        if (err is CancellationException) throw err
        Result.failure(Exception(handleFirestoreError(err, OperationType.WRITE, "$COLLECTION_APP_CONFIG/$DOC_APP_UPDATE")))
    }

    suspend fun publishUpdate(
        mode: String,
        releaseTag: String,
        versionName: String,
        versionCode: Int,
        apkUrl: String,
        apkSizeBytes: Long,
        title: String,
        description: String,
        coverImageUrl: String,
        notices: String,
        forceUpdate: Boolean,
    ): Result<AppUpdateRelease> = try {
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in as Admin to publish updates."))
        val cleanApkUrl = apkUrl.trim()
        require(ReleaseTextSanitizer.isSafePublicHttpsUrl(cleanApkUrl)) {
            "APK download URL must be a valid https:// link."
        }
        val cleanTag = VersionHelper.normalizeTag(releaseTag.ifBlank { versionName })
        val cleanVersionName = versionName.trim().ifBlank { cleanTag }
        val resolvedCode = if (versionCode > 0) versionCode else VersionHelper.extractVersionCode(cleanTag)
        require(resolvedCode > 0 || cleanVersionName.isNotBlank()) {
            "Please enter a valid version like v1.0.36."
        }
        val cleanMode = if (mode == UPDATE_MODE_AUTO) UPDATE_MODE_AUTO else UPDATE_MODE_MANUAL
        val cleanTitle = ReleaseTextSanitizer.sanitize(title, 120)
        val cleanDesc = ReleaseTextSanitizer.sanitize(description, 2000)
        val cleanNotices = ReleaseTextSanitizer.sanitize(notices, 800)
        val cleanCover = coverImageUrl.trim().takeIf { ReleaseTextSanitizer.isSafePublicHttpsUrl(it) }
            ?: DEFAULT_UPDATE_COVER_IMAGE_URL
        val nowMs = System.currentTimeMillis()
        val docId = "upd_${resolvedCode}_${UUID.randomUUID().toString().replace("-", "").take(6)}"

        val payload = hashMapOf<String, Any>(
            "mode" to cleanMode,
            "releaseTag" to cleanTag.take(40),
            "versionName" to cleanVersionName.take(40),
            "versionCode" to resolvedCode,
            "apkUrl" to cleanApkUrl,
            "apkSizeBytes" to apkSizeBytes.coerceAtLeast(0L),
            "title" to cleanTitle,
            "description" to cleanDesc,
            "coverImageUrl" to cleanCover,
            "notices" to cleanNotices,
            "forceUpdate" to forceUpdate,
            "publishedAtMs" to nowMs,
            "publishedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        db.collection(COLLECTION_APP_CONFIG)
            .document(DOC_APP_UPDATE)
            .set(payload)
            .await()

        db.collection(COLLECTION_APP_UPDATES)
            .document(docId)
            .set(payload)
            .await()

        Result.success(
            AppUpdateRelease(
                id = docId,
                mode = cleanMode,
                releaseTag = cleanTag,
                versionName = cleanVersionName,
                versionCode = resolvedCode,
                apkUrl = cleanApkUrl,
                apkSizeBytes = apkSizeBytes.coerceAtLeast(0L),
                title = cleanTitle,
                description = cleanDesc,
                coverImageUrl = cleanCover,
                notices = cleanNotices,
                forceUpdate = forceUpdate,
                publishedAtMs = nowMs,
                publishedBy = uid,
                isActive = true,
            ),
        )
    } catch (err: Exception) {
        if (err is CancellationException) throw err
        Result.failure(Exception(handleFirestoreError(err, OperationType.WRITE, COLLECTION_APP_UPDATES)))
    }

    suspend fun clearActiveUpdate(): Result<Unit> = try {
        db.collection(COLLECTION_APP_CONFIG)
            .document(DOC_APP_UPDATE)
            .set(
                hashMapOf<String, Any>(
                    "apkUrl" to "",
                    "versionCode" to 0,
                    "versionName" to "",
                    "releaseTag" to "",
                    "title" to "",
                    "description" to "",
                    "coverImageUrl" to "",
                    "notices" to "",
                    "forceUpdate" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
            )
            .await()
        Result.success(Unit)
    } catch (err: Exception) {
        if (err is CancellationException) throw err
        Result.failure(Exception(handleFirestoreError(err, OperationType.UPDATE, "$COLLECTION_APP_CONFIG/$DOC_APP_UPDATE")))
    }

    suspend fun deleteHistoryItem(updateId: String): Result<Unit> = try {
        require(updateId.isNotBlank()) { "Invalid update id." }
        db.collection(COLLECTION_APP_UPDATES)
            .document(updateId)
            .delete()
            .await()
        Result.success(Unit)
    } catch (err: Exception) {
        if (err is CancellationException) throw err
        Result.failure(Exception(handleFirestoreError(err, OperationType.DELETE, COLLECTION_APP_UPDATES)))
    }

    private fun DocumentSnapshot.toAppUpdateReleaseOrNull(isActive: Boolean): AppUpdateRelease? {
        return runCatching {
            val modeRaw = getString("mode").orEmpty()
            AppUpdateRelease(
                id = id,
                mode = if (modeRaw == UPDATE_MODE_AUTO) UPDATE_MODE_AUTO else UPDATE_MODE_MANUAL,
                releaseTag = getString("releaseTag").orEmpty(),
                versionName = getString("versionName").orEmpty(),
                versionCode = getLong("versionCode")?.toInt() ?: 0,
                apkUrl = getString("apkUrl").orEmpty(),
                apkSizeBytes = getLong("apkSizeBytes") ?: 0L,
                title = getString("title").orEmpty(),
                description = getString("description").orEmpty(),
                coverImageUrl = getString("coverImageUrl").orEmpty().ifBlank { DEFAULT_UPDATE_COVER_IMAGE_URL },
                notices = getString("notices").orEmpty(),
                forceUpdate = getBoolean("forceUpdate") ?: false,
                publishedAtMs = getLong("publishedAtMs") ?: 0L,
                publishedBy = getString("publishedBy").orEmpty(),
                isActive = isActive,
            )
        }.getOrNull()
    }
}
