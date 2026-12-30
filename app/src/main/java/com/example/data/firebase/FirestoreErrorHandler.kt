package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE,
}

/**
 * Shared circuit-breaker that pauses non-essential background writes whenever Firestore
 * returns RESOURCE_EXHAUSTED (daily/minute quota exceeded) and backs off outbox retries.
 */
object FirestoreQuotaGuard {
    @Volatile
    var cooldownUntilMs: Long = 0L
        private set

    @Volatile
    var consecutiveHits: Int = 0
        private set

    fun isBackedOff(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs < cooldownUntilMs

    fun remainingCooldownMs(nowMs: Long = System.currentTimeMillis()): Long =
        (cooldownUntilMs - nowMs).coerceAtLeast(0L)

    fun markQuotaExceeded(nowMs: Long = System.currentTimeMillis()) {
        val nextHits = (consecutiveHits + 1).coerceAtMost(5)
        consecutiveHits = nextHits
        val backoffMs = when (nextHits) {
            1 -> 45_000L
            2 -> 120_000L
            3 -> 300_000L
            else -> 600_000L
        }
        cooldownUntilMs = maxOf(cooldownUntilMs, nowMs + backoffMs)
    }

    fun markWriteSucceeded() {
        consecutiveHits = 0
        cooldownUntilMs = 0L
    }

    fun isQuotaError(error: Throwable?): Boolean {
        if (error == null) return false
        return generateSequence(error) { it.cause }.any { t ->
            (t is FirebaseFirestoreException && t.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED) ||
                (t.message?.contains("RESOURCE_EXHAUSTED", ignoreCase = true) == true) ||
                (t.message?.contains("Quota exceeded", ignoreCase = true) == true)
        }
    }
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val auth = runCatching { Firebase.auth }.getOrNull()
    val user = auth?.currentUser
    val code = (error as? FirebaseFirestoreException)?.code?.name ?: error::class.java.simpleName
    val message = error.message ?: "Unexpected database error"

    if (FirestoreQuotaGuard.isQuotaError(error)) {
        FirestoreQuotaGuard.markQuotaExceeded()
    }

    val payload = runCatching {
        JSONObject().apply {
            put("operation", operationType.name)
            put("path", path ?: "")
            put("code", code)
            put("error", message)
            put("uid", user?.uid ?: "")
            put("emailVerified", user?.isEmailVerified ?: false)
        }.toString()
    }.getOrDefault("$operationType $path $code: $message")

    Log.e("FirestoreError", payload)

    return when ((error as? FirebaseFirestoreException)?.code) {
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Cloud write limit reached temporarily. Please wait a moment and try again."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied. Make sure you're signed in with the right Google account."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud database is temporarily unavailable. Check your internet connection."
        FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
            "Some track details are invalid. Check links (must use https://) and try again."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "This item could not be found in the cloud database."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Please sign in with Google to continue."
        else -> if (FirestoreQuotaGuard.isQuotaError(error)) {
            "Cloud write limit reached temporarily. Please wait a moment and try again."
        } else {
            message
        }
    }
}
