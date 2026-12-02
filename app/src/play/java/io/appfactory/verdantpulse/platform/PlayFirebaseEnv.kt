package io.appfactory.verdantpulse.platform

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import io.appfactory.verdantpulse.BuildConfig

object PlayFirebaseEnv {
    const val DEFAULT_TENANT_ID = "verdant-pulse-18sp9"
    const val DEFAULT_DATABASE_ID = "verdant-pulse"

    fun configuredTenantId(): String = BuildConfig.FIREBASE_TENANT_ID.trim().ifEmpty { DEFAULT_TENANT_ID }

    fun configuredFirestoreDbId(): String = BuildConfig.FIRESTORE_DATABASE_ID.trim().ifEmpty { DEFAULT_DATABASE_ID }

    fun resolveWebClientId(context: Context): String {
        val fromBuildConfig = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return when {
            fromBuildConfig.isNotEmpty() -> fromBuildConfig
            resId != 0 -> context.getString(resId).trim()
            else -> ""
        }
    }

    fun isFirebaseReady(context: Context): Boolean =
        FirebaseApp.getApps(context).isNotEmpty() && configuredTenantId().isNotEmpty()

    fun isGoogleSignInReady(context: Context): Boolean =
        isFirebaseReady(context) && resolveWebClientId(context).isNotEmpty()

    fun mapFriendlyError(error: Throwable): String = when (error) {
        is IllegalArgumentException -> error.message ?: "Please check the information you entered."
        is FirebaseAuthInvalidUserException -> "No account was found for that email address."
        is FirebaseAuthInvalidCredentialsException ->
            "That email or password didn't match. Please double-check and try again."
        is FirebaseAuthUserCollisionException ->
            "An account already exists with this email. Try signing in instead."
        is FirebaseAuthWeakPasswordException ->
            "Please choose a stronger password with at least 6 characters."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in before deleting your account."
        is FirebaseNetworkException ->
            "You appear to be offline. Check your connection and try again."
        is FirebaseTooManyRequestsException ->
            "Too many attempts right now. Please wait a moment and try again."
        is GetCredentialCancellationException -> "Google sign-in was cancelled."
        is NoCredentialException ->
            "No Google account is available on this device. Try email sign-in or continue offline."
        is GetCredentialException ->
            "Google sign-in couldn't complete right now. Try again or use email sign-in."
        is FirebaseFirestoreException -> mapFirestoreError(error)
        else -> "Unable to reach cloud services right now. Your local conservatory stays safe."
    }

    private fun mapFirestoreError(error: FirebaseFirestoreException): String = when (error.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Cloud sync permission denied. Please sign out and sign back in."
        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
        -> "Cloud sync is temporarily unreachable. Your local data is safe."
        else -> "Cloud sync hit a temporary snag. Please try again shortly."
    }
}
