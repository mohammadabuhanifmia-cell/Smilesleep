package com.example.claw

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the user-supplied OpenRouter API key on device using Android Keystore AES-256-GCM
 * and optionally syncs it privately to the signed-in user's own Firestore document at
 * /users/{uid}/private_keys/openrouter (owner-only read/write/delete).
 */
class SmileClawSecureStore(private val context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun db(): FirebaseFirestore? = runCatching {
        val dbId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull()

    private fun currentUid(): String? =
        runCatching { Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } }.getOrNull()

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return keyGen.generateKey()
    }

    private fun encrypt(plain: String): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) to
            Base64.encodeToString(ct, Base64.NO_WRAP)
    }

    private fun decrypt(ivB64: String, ctB64: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = Base64.decode(ivB64, Base64.NO_WRAP)
        val ct = Base64.decode(ctB64, Base64.NO_WRAP)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }.getOrNull()

    fun maskKey(apiKey: String): String {
        val clean = apiKey.trim()
        if (clean.length <= 10) return "••••"
        val prefix = clean.take(6)
        val suffix = clean.takeLast(4)
        return "$prefix••••$suffix"
    }

    fun getLocalApiKey(): String? {
        val iv = prefs.getString(KEY_ENC_IV, null) ?: return null
        val ct = prefs.getString(KEY_ENC_DATA, null) ?: return null
        return decrypt(iv, ct)?.takeIf { it.isNotBlank() }
    }

    fun getLocalKeyInfo(): OpenRouterKeyInfo {
        val raw = getLocalApiKey()
        if (raw.isNullOrBlank()) return OpenRouterKeyInfo()
        return OpenRouterKeyInfo(
            maskedKey = prefs.getString(KEY_MASKED, null).orEmpty().ifBlank { maskKey(raw) },
            label = prefs.getString(KEY_LABEL, null).orEmpty(),
            isVerified = prefs.getBoolean(KEY_VERIFIED, false),
            syncedToAccount = prefs.getBoolean(KEY_SYNCED, false),
            hasKey = true,
            limitRemainingText = prefs.getString(KEY_LIMIT_TEXT, null),
        )
    }

    private fun saveLocalOnly(
        apiKey: String,
        label: String,
        verified: Boolean,
        synced: Boolean,
        limitRemainingText: String?,
    ): OpenRouterKeyInfo {
        val masked = maskKey(apiKey)
        val (iv, ct) = encrypt(apiKey.trim())
        prefs.edit()
            .putString(KEY_ENC_IV, iv)
            .putString(KEY_ENC_DATA, ct)
            .putString(KEY_MASKED, masked)
            .putString(KEY_LABEL, label.take(120))
            .putBoolean(KEY_VERIFIED, verified)
            .putBoolean(KEY_SYNCED, synced)
            .putString(KEY_LIMIT_TEXT, limitRemainingText)
            .apply()
        return OpenRouterKeyInfo(
            maskedKey = masked,
            label = label.take(120),
            isVerified = verified,
            syncedToAccount = synced,
            hasKey = true,
            limitRemainingText = limitRemainingText,
        )
    }

    suspend fun saveAndSyncApiKey(
        apiKey: String,
        label: String,
        verified: Boolean,
        limitRemainingText: String?,
    ): OpenRouterKeyInfo = withContext(Dispatchers.IO) {
        val clean = apiKey.trim()
        val masked = maskKey(clean)
        var synced = false

        val uid = currentUid()
        val firestore = db()
        if (uid != null && firestore != null) {
            val path = "users/$uid/private_keys/openrouter"
            try {
                val payload = mapOf(
                    "apiKey" to clean,
                    "keyHint" to masked,
                    "label" to label.take(120),
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                firestore.document(path).set(payload).await()
                synced = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, path)
                synced = false
            }
        }

        saveLocalOnly(clean, label, verified, synced, limitRemainingText)
    }

    /**
     * Pulls the user's saved OpenRouter key from their Google-authenticated Firestore account
     * if available, updating encrypted local cache.
     */
    suspend fun syncFromAccountIfSignedIn(): OpenRouterKeyInfo = withContext(Dispatchers.IO) {
        val uid = currentUid() ?: return@withContext getLocalKeyInfo()
        val firestore = db() ?: return@withContext getLocalKeyInfo()
        val path = "users/$uid/private_keys/openrouter"
        try {
            val snap = firestore.document(path).get().await()
            val remoteKey = snap.getString("apiKey")?.trim().orEmpty()
            if (remoteKey.length >= 12) {
                val label = snap.getString("label").orEmpty()
                val verified = snap.getBoolean("verified") ?: false
                return@withContext saveLocalOnly(
                    apiKey = remoteKey,
                    label = label,
                    verified = verified,
                    synced = true,
                    limitRemainingText = prefs.getString(KEY_LIMIT_TEXT, null),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
        }
        getLocalKeyInfo()
    }

    suspend fun clearApiKey() = withContext(Dispatchers.IO) {
        prefs.edit()
            .remove(KEY_ENC_IV)
            .remove(KEY_ENC_DATA)
            .remove(KEY_MASKED)
            .remove(KEY_LABEL)
            .remove(KEY_VERIFIED)
            .remove(KEY_SYNCED)
            .remove(KEY_LIMIT_TEXT)
            .apply()

        val uid = currentUid()
        val firestore = db()
        if (uid != null && firestore != null) {
            val path = "users/$uid/private_keys/openrouter"
            try {
                firestore.document(path).delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.DELETE, path)
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "smile_claw_secure_store"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "smile_claw_openrouter_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private const val KEY_ENC_IV = "enc_iv"
        private const val KEY_ENC_DATA = "enc_data"
        private const val KEY_MASKED = "masked"
        private const val KEY_LABEL = "label"
        private const val KEY_VERIFIED = "verified"
        private const val KEY_SYNCED = "synced"
        private const val KEY_LIMIT_TEXT = "limit_text"
    }
}
