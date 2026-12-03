package io.appfactory.verdantpulse.platform

import android.app.Activity
import androidx.annotation.StringRes
import io.appfactory.verdantpulse.R
import kotlinx.coroutines.flow.StateFlow

enum class AuthProviderKind(val label: String) {
    GOOGLE("Google"),
    EMAIL("Email & Password"),
    LOCAL_PREVIEW("Preview Session"),
    FOSS_LOCAL("Offline Device"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                GOOGLE -> R.string.auth_provider_google
                EMAIL -> R.string.auth_provider_email
                LOCAL_PREVIEW -> R.string.auth_provider_local_preview
                FOSS_LOCAL -> R.string.auth_provider_foss_local
            }
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val providerKind: AuthProviderKind = AuthProviderKind.GOOGLE,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data class RequiresRecentLogin(val providerKind: AuthProviderKind, val email: String, val message: String) :
        DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + Firebase Auth (with preview fallback until configured).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsCloudAccounts: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun signOut()

    suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult
}
