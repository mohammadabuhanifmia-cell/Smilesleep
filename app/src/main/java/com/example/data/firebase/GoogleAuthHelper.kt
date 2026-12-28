package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthAttemptResult {
    data class Success(val user: FirebaseUser) : AuthAttemptResult
    data object Cancelled : AuthAttemptResult
    data object NoSavedCredential : AuthAttemptResult
    data class Failure(val message: String) : AuthAttemptResult
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    null -> null
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object GoogleAuthHelper {
    const val PRIMARY_ADMIN_EMAIL = "fatimabegumhanif@gmail.com"

    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    /**
     * Silent auto sign-in attempt using already-authorized Google accounts on device.
     */
    suspend fun attemptAutoSignIn(context: Context): AuthAttemptResult {
        val current = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (current != null) return AuthAttemptResult.Success(current)

        val activity = context.findActivity() ?: return AuthAttemptResult.NoSavedCredential
        val serverClientId = resolveWebClientId(context)
            ?: return AuthAttemptResult.NoSavedCredential

        return try {
            val credentialManager = CredentialManager.create(activity)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(serverClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(activity, request)
            signInWithCredential(response.credential)
        } catch (_: GetCredentialCancellationException) {
            AuthAttemptResult.Cancelled
        } catch (_: NoCredentialException) {
            AuthAttemptResult.NoSavedCredential
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthAttemptResult.NoSavedCredential
        }
    }

    /**
     * Interactive Google Sign-In button flow using GetSignInWithGoogleOption.
     */
    suspend fun signInInteractive(context: Context): AuthAttemptResult {
        val activity = context.findActivity()
            ?: return AuthAttemptResult.Failure("Could not open Google Sign-In dialog from this context.")
        val serverClientId = resolveWebClientId(context)
            ?: return AuthAttemptResult.Failure(
                "Missing Firebase config (app/google-services.json). Rebuild with google-services.json included.",
            )

        return try {
            val credentialManager = CredentialManager.create(activity)
            val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(activity, request)
            signInWithCredential(response.credential)
        } catch (_: GetCredentialCancellationException) {
            AuthAttemptResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            AuthAttemptResult.Failure("No Google account found on this device. Please add a Google account in Android Settings.")
        } catch (e: Exception) {
            AuthAttemptResult.Failure(e.message ?: "Google Sign-In failed. Please try again.")
        }
    }

    private suspend fun signInWithCredential(credential: androidx.credentials.Credential): AuthAttemptResult {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
                ?: return AuthAttemptResult.Failure("Google Sign-In completed without a user profile.")
            return AuthAttemptResult.Success(user)
        }
        return AuthAttemptResult.Failure("Unsupported credential returned by Google.")
    }

    /**
     * Safe sign-out that runs listener/state cleanup in NonCancellable before auth.signOut().
     */
    suspend fun signOut(
        context: Context,
        beforeSignOut: suspend () -> Unit = {},
    ) {
        withContext(NonCancellable) {
            kotlinx.coroutines.withTimeoutOrNull(2_000L) {
                runCatching { beforeSignOut() }
            }
            runCatching { Firebase.auth.signOut() }
            kotlinx.coroutines.withTimeoutOrNull(2_000L) {
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            }
        }
    }

    fun isPrimaryAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true)
    }
}
