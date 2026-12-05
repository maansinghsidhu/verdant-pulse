package io.appfactory.verdantpulse.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.IOException

private val Context.playPreviewAuthStore by preferencesDataStore(
    name = "play_preview_auth",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Play-flavor Google OAuth (Credential Manager) + Email/Password Firebase Auth repository.
 * Strictly isolated to Identity Platform tenant `BuildConfig.FIREBASE_TENANT_ID` (`verdant-pulse-18sp9`).
 * Automatically falls back to a DataStore-backed Local Preview session when `google-services.json`
 * is not provisioned (e.g., public CI).
 */
class PlatformAccountAuthRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val appContext = context.applicationContext
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    @Volatile
    private var lastVerifiedAtMs: Long = 0L

    override val isFirebaseConfigured: Boolean
        get() = PlayFirebaseEnv.isFirebaseReady(appContext)

    override val supportsCloudAccounts: Boolean = true

    init {
        scope.launch { restoreSession() }
    }

    private fun tenantAuth(): FirebaseAuth {
        val tenantId = PlayFirebaseEnv.configuredTenantId()
        return FirebaseAuth.getInstance().apply {
            if (this.tenantId != tenantId) {
                setTenantId(tenantId)
            }
        }
    }

    private suspend fun restoreSession() {
        try {
            if (PlayFirebaseEnv.isFirebaseReady(appContext)) {
                runCatching { tenantAuth().currentUser }.getOrNull()?.let { user ->
                    _accountState.value = mapFirebaseUser(user)
                }
            } else {
                val prefs =
                    appContext.playPreviewAuthStore.data
                        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                        .first()
                if (prefs[PreviewKeys.SIGNED_IN] == true) {
                    val kind =
                        prefs[PreviewKeys.PROVIDER_KIND]
                            ?.let { raw -> runCatching { AuthProviderKind.valueOf(raw) }.getOrNull() }
                            ?: AuthProviderKind.LOCAL_PREVIEW
                    _accountState.value =
                        AccountState.SignedIn(
                            uid = prefs[PreviewKeys.UID] ?: "preview-user",
                            displayName = prefs[PreviewKeys.DISPLAY_NAME] ?: "Herbarium Preview",
                            email = prefs[PreviewKeys.EMAIL] ?: "preview@verdantpulse.local",
                            provider = "Cloud Preview",
                            providerKind = kind,
                            isPreviewSession = true,
                        )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            _accountState.value = AccountState.SignedOut
        }
    }

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val result: Result<AccountState.SignedIn> =
            if (!PlayFirebaseEnv.isGoogleSignInReady(appContext) || activity == null) {
                activatePreviewSession(
                    displayName = "Google Preview Member",
                    email = "preview@verdantpulse.local",
                    providerKind = AuthProviderKind.GOOGLE,
                )
            } else {
                runCredentialGoogleSignIn(activity)
            }
        return result
    }

    private suspend fun runCredentialGoogleSignIn(activity: Activity): Result<AccountState.SignedIn> = try {
        val googleCred = requestGoogleToken(activity)
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val authResult = tenantAuth().signInWithCredential(firebaseCred).await()
        val user = checkNotNull(authResult.user) { "Sign-in returned an empty account." }
        lastVerifiedAtMs = System.currentTimeMillis()
        val signedIn = mapFirebaseUser(user, fallbackName = googleCred.displayName, fallbackEmail = googleCred.id)
        _accountState.value = signedIn
        Result.success(signedIn)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(IllegalStateException(PlayFirebaseEnv.mapFriendlyError(e), e))
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val validation = validateCredentials(cleanEmail, password, requireLength = false)
        return when {
            validation != null -> Result.failure(IllegalArgumentException(validation))
            !PlayFirebaseEnv.isFirebaseReady(appContext) -> {
                val name = cleanEmail.substringBefore("@").ifBlank { "Herbarium Member" }
                activatePreviewSession(name, cleanEmail, AuthProviderKind.EMAIL)
            }
            else -> runEmailSignIn(cleanEmail, password)
        }
    }

    private suspend fun runEmailSignIn(email: String, password: String): Result<AccountState.SignedIn> = try {
        val authResult = tenantAuth().signInWithEmailAndPassword(email, password).await()
        val user = checkNotNull(authResult.user) { "Sign-in returned an empty account." }
        lastVerifiedAtMs = System.currentTimeMillis()
        val signedIn = mapFirebaseUser(user, fallbackEmail = email)
        _accountState.value = signedIn
        Result.success(signedIn)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(IllegalStateException(PlayFirebaseEnv.mapFriendlyError(e), e))
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(64)
        val validation = validateCredentials(cleanEmail, password, requireLength = true)
        return when {
            validation != null -> Result.failure(IllegalArgumentException(validation))
            !PlayFirebaseEnv.isFirebaseReady(appContext) -> {
                val name = cleanName.ifBlank { cleanEmail.substringBefore("@").ifBlank { "Herbarium Member" } }
                activatePreviewSession(name, cleanEmail, AuthProviderKind.EMAIL)
            }
            else -> runEmailSignUp(cleanName, cleanEmail, password)
        }
    }

    private suspend fun runEmailSignUp(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = try {
        val authResult = tenantAuth().createUserWithEmailAndPassword(email, password).await()
        val user = checkNotNull(authResult.user) { "Account creation returned an empty user." }
        if (displayName.isNotBlank()) {
            val profile = UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
            runCatching { user.updateProfile(profile).await() }
        }
        lastVerifiedAtMs = System.currentTimeMillis()
        val signedIn = mapFirebaseUser(user, fallbackName = displayName.ifBlank { null }, fallbackEmail = email)
        _accountState.value = signedIn
        Result.success(signedIn)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(IllegalStateException(PlayFirebaseEnv.mapFriendlyError(e), e))
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        return when {
            !EMAIL_REGEX.matches(cleanEmail) ->
                Result.failure(IllegalArgumentException("Please enter a valid email address."))
            !PlayFirebaseEnv.isFirebaseReady(appContext) -> Result.success(Unit)
            else ->
                try {
                    tenantAuth().sendPasswordResetEmail(cleanEmail).await()
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Result.failure(IllegalStateException(PlayFirebaseEnv.mapFriendlyError(e), e))
                }
        }
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        return when {
            !PlayFirebaseEnv.isFirebaseReady(appContext) -> {
                lastVerifiedAtMs = System.currentTimeMillis()
                Result.success(Unit)
            }
            !PlayFirebaseEnv.isGoogleSignInReady(appContext) || activity == null ->
                Result.failure(
                    IllegalStateException("Google verification requires an active screen and configured client ID."),
                )
            else ->
                try {
                    val user =
                        tenantAuth().currentUser
                            ?: return Result.failure(IllegalStateException("Please sign in first."))
                    val googleCred = requestGoogleToken(activity)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    user.reauthenticate(firebaseCred).await()
                    lastVerifiedAtMs = System.currentTimeMillis()
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Result.failure(IllegalStateException(PlayFirebaseEnv.mapFriendlyError(e), e))
                }
        }
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        return when {
            password.isBlank() ->
                Result.failure(IllegalArgumentException("Please enter your password to verify."))
            !PlayFirebaseEnv.isFirebaseReady(appContext) -> {
                lastVerifiedAtMs = System.currentTimeMillis()
                Result.success(Unit)
            }
            else ->
                try {
                    val user =
                        tenantAuth().currentUser
                            ?: return Result.failure(IllegalStateException("Please sign in first."))
                    val email =
                        user.email?.takeIf { it.isNotBlank() }
                            ?: return Result.failure(IllegalStateException("No email address on this account."))
                    val cred = EmailAuthProvider.getCredential(email, password)
                    user.reauthenticate(cred).await()
                    lastVerifiedAtMs = System.currentTimeMillis()
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Result.failure(IllegalStateException(PlayFirebaseEnv.mapFriendlyError(e), e))
                }
        }
    }

    override suspend fun signOut() {
        if (PlayFirebaseEnv.isFirebaseReady(appContext)) {
            runCatching { tenantAuth().signOut() }
            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (_: ClearCredentialException) {
                // Non-fatal credential clear error
            }
        }
        clearPreviewStore()
        lastVerifiedAtMs = 0L
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        if (!PlayFirebaseEnv.isFirebaseReady(appContext)) {
            return deletePreviewAccount(beforeAuthDelete)
        }
        val user = tenantAuth().currentUser
        return if (user == null) {
            DeleteAccountResult.Failure("No signed-in cloud account found.")
        } else {
            executeFirebaseDelete(user, beforeAuthDelete)
        }
    }

    private suspend fun executeFirebaseDelete(
        user: FirebaseUser,
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val providerKind = resolveProviderKind(user)
        val email = user.email.orEmpty()
        return if (!hasRecentLogin(user)) {
            DeleteAccountResult.RequiresRecentLogin(
                providerKind = providerKind,
                email = email,
                message = "For your security, please verify your sign-in before deleting cloud data.",
            )
        } else {
            val cloudCleanup = beforeAuthDelete(user.uid)
            if (cloudCleanup.isFailure) {
                val err = cloudCleanup.exceptionOrNull()
                val msg = err?.let { PlayFirebaseEnv.mapFriendlyError(it) } ?: "Couldn't clear cloud data."
                DeleteAccountResult.Failure(msg)
            } else {
                finalizeUserDelete(user, providerKind, email)
            }
        }
    }

    private suspend fun finalizeUserDelete(
        user: FirebaseUser,
        providerKind: AuthProviderKind,
        email: String,
    ): DeleteAccountResult = try {
        user.delete().await()
        signOut()
        DeleteAccountResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
        DeleteAccountResult.RequiresRecentLogin(
            providerKind = providerKind,
            email = email,
            message = "Please verify your sign-in again to permanently delete your account.",
        )
    } catch (e: Throwable) {
        DeleteAccountResult.Failure(PlayFirebaseEnv.mapFriendlyError(e))
    }

    private fun hasRecentLogin(user: FirebaseUser): Boolean {
        val now = System.currentTimeMillis()
        val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
        val verifiedRecently = lastVerifiedAtMs > 0L && (now - lastVerifiedAtMs) <= RECENT_LOGIN_WINDOW_MS
        val signedInRecently = lastSignIn > 0L && (now - lastSignIn) <= RECENT_LOGIN_WINDOW_MS
        return verifiedRecently || signedInRecently
    }

    private suspend fun deletePreviewAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        return if (current == null) {
            DeleteAccountResult.Failure("No signed-in account found.")
        } else {
            val cleanup = beforeAuthDelete(current.uid)
            if (cleanup.isFailure) {
                DeleteAccountResult.Failure("Unable to clear cloud preview data.")
            } else {
                clearPreviewStore()
                lastVerifiedAtMs = 0L
                _accountState.value = AccountState.SignedOut
                DeleteAccountResult.Success
            }
        }
    }

    private suspend fun requestGoogleToken(activity: Activity): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(PlayFirebaseEnv.resolveWebClientId(appContext))
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val response = CredentialManager.create(activity).getCredential(activity, request)
        return GoogleIdTokenCredential.createFrom(response.credential.data)
    }

    private suspend fun activatePreviewSession(
        displayName: String,
        email: String,
        providerKind: AuthProviderKind,
    ): Result<AccountState.SignedIn> {
        val uid = "preview-${email.hashCode().toUInt()}"
        val signedIn =
            AccountState.SignedIn(
                uid = uid,
                displayName = displayName,
                email = email,
                provider = "Cloud Preview",
                providerKind = providerKind,
                isPreviewSession = true,
            )
        appContext.playPreviewAuthStore.edit { prefs ->
            prefs[PreviewKeys.SIGNED_IN] = true
            prefs[PreviewKeys.UID] = uid
            prefs[PreviewKeys.DISPLAY_NAME] = displayName
            prefs[PreviewKeys.EMAIL] = email
            prefs[PreviewKeys.PROVIDER_KIND] = providerKind.name
        }
        lastVerifiedAtMs = System.currentTimeMillis()
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    private suspend fun clearPreviewStore() {
        runCatching { appContext.playPreviewAuthStore.edit { it.clear() } }
    }

    private fun mapFirebaseUser(
        user: FirebaseUser,
        fallbackName: String? = null,
        fallbackEmail: String? = null,
    ): AccountState.SignedIn {
        val kind = resolveProviderKind(user)
        val resolvedEmail = user.email?.takeIf { it.isNotBlank() } ?: fallbackEmail.orEmpty()
        val resolvedName =
            user.displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName?.takeIf { it.isNotBlank() }
                ?: resolvedEmail.substringBefore("@").ifBlank { "Herbarium Member" }
        return AccountState.SignedIn(
            uid = user.uid,
            displayName = resolvedName,
            email = resolvedEmail,
            provider = kind.label,
            providerKind = kind,
            isPreviewSession = false,
        )
    }

    private fun resolveProviderKind(user: FirebaseUser): AuthProviderKind {
        val hasGoogle = user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        return if (hasGoogle) AuthProviderKind.GOOGLE else AuthProviderKind.EMAIL
    }

    private fun validateCredentials(email: String, password: String, requireLength: Boolean): String? = when {
        !EMAIL_REGEX.matches(email) -> "Please enter a valid email address."
        password.isBlank() -> "Please enter your password."
        requireLength && password.length < 6 -> "Password must be at least 6 characters."
        else -> null
    }

    private object PreviewKeys {
        val SIGNED_IN = booleanPreferencesKey("signed_in")
        val UID = stringPreferencesKey("uid")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val EMAIL = stringPreferencesKey("email")
        val PROVIDER_KIND = stringPreferencesKey("provider_kind")
    }

    private companion object {
        const val RECENT_LOGIN_WINDOW_MS = 240_000L
        val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
