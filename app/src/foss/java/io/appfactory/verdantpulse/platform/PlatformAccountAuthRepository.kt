package io.appfactory.verdantpulse.platform

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS local account repository for F-Droid and GitHub Releases.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = false
    override val supportsCloudAccounts: Boolean = false

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val local =
            AccountState.SignedIn(
                uid = "foss-local",
                displayName = "Local Conservatory",
                email = "offline@local.device",
                provider = "Offline Device",
                providerKind = AuthProviderKind.FOSS_LOCAL,
                isPreviewSession = false,
            )
        _accountState.value = local
        return Result.success(local)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(IllegalStateException("Cloud sign-in is disabled in the 100% offline FOSS edition."))

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(IllegalStateException("Cloud accounts are disabled in the 100% offline FOSS edition."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(IllegalStateException("Cloud accounts are disabled in the 100% offline FOSS edition."))

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Success
    }
}
