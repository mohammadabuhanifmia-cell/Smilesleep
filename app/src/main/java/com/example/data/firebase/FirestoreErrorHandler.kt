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

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val auth = runCatching { Firebase.auth }.getOrNull()
    val user = auth?.currentUser
    val code = (error as? FirebaseFirestoreException)?.code?.name ?: error::class.java.simpleName
    val message = error.message ?: "Unexpected database error"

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
        else -> message
    }
}
