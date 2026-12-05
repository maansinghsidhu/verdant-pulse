package io.appfactory.verdantpulse.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.data.export.ExportedArtifact
import io.appfactory.verdantpulse.data.prefs.LightUnit
import io.appfactory.verdantpulse.data.prefs.ThemeMode
import io.appfactory.verdantpulse.data.prefs.UserPreferences
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.CloudSyncState
import io.appfactory.verdantpulse.platform.DeleteAccountResult
import io.appfactory.verdantpulse.platform.EntitlementSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val supportsCloudAccounts: Boolean = false,
    val syncState: CloudSyncState = CloudSyncState(),
    val lastExportedJson: String? = null,
    val lastExportedArtifact: ExportedArtifact? = null,
    val statusMessage: String? = null,
    val authBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val passwordResetMessage: String? = null,
    val deleteAccountBusy: Boolean = false,
    val pendingReauthForDelete: DeleteAccountResult.RequiresRecentLogin? = null,
)

private data class SettingsMetaState(
    val lastJson: String? = null,
    val lastArtifact: ExportedArtifact? = null,
    val status: String? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val resetMessage: String? = null,
    val deleteBusy: Boolean = false,
    val pendingReauth: DeleteAccountResult.RequiresRecentLogin? = null,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val meta = MutableStateFlow(SettingsMetaState())

    private val platformBundle =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.userPreferencesRepository.preferences,
            container.accountAuthRepository.accountState,
            container.cloudSyncRepository.syncState,
        ) { tier, source, prefs, account, sync ->
            PlatformBundle(tier, source, prefs, account, sync)
        }

    val uiState: StateFlow<SettingsUiState> =
        combine(platformBundle, meta) { platform, m ->
            SettingsUiState(
                tier = platform.tier,
                entitlementSource = platform.source,
                isBillingLive = container.entitlementRepository.isBillingLive,
                preferences = platform.prefs,
                accountState = platform.account,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                supportsCloudAccounts = container.accountAuthRepository.supportsCloudAccounts,
                syncState = platform.sync,
                lastExportedJson = m.lastJson,
                lastExportedArtifact = m.lastArtifact,
                statusMessage = m.status,
                authBusy = m.authBusy,
                authErrorMessage = m.authError,
                passwordResetMessage = m.resetMessage,
                deleteAccountBusy = m.deleteBusy,
                pendingReauthForDelete = m.pendingReauth,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue =
            SettingsUiState(
                isBillingLive = container.entitlementRepository.isBillingLive,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                supportsCloudAccounts = container.accountAuthRepository.supportsCloudAccounts,
            ),
        )

    fun setProPreviewEnabled(enabled: Boolean) {
        launchMutation("Unable to update Pro Preview.") {
            val target = if (enabled) AppTier.PRO else AppTier.FREE
            container.entitlementRepository.setPreviewTier(target)
            meta.value =
                meta.value.copy(
                    status = if (enabled) "Pro Preview enabled" else "Switched to Free plan",
                )
        }
    }

    fun restorePurchases() {
        launchMutation("Unable to refresh purchases.") {
            container.entitlementRepository.refreshEntitlements()
            val activeTier = container.entitlementRepository.tier.value
            val message =
                if (activeTier == AppTier.PRO) {
                    "Pro Conservatory access is active."
                } else if (container.entitlementRepository.isBillingLive) {
                    "No active Play Store Pro purchases were found for this account."
                } else {
                    "Store purchases will restore automatically once Google Play Billing is active."
                }
            meta.value = meta.value.copy(status = message)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        launchMutation("Unable to save theme setting.") {
            container.userPreferencesRepository.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        launchMutation("Unable to save dynamic color setting.") {
            container.userPreferencesRepository.setDynamicColorEnabled(enabled)
        }
    }

    fun setSouthernHemisphere(enabled: Boolean) {
        launchMutation("Unable to save hemisphere setting.") {
            container.userPreferencesRepository.setSouthernHemisphere(enabled)
        }
    }

    fun setSeasonOverride(season: Season?) {
        launchMutation("Unable to save season setting.") {
            container.userPreferencesRepository.setSeasonOverride(season)
            meta.value =
                meta.value.copy(
                    status = season?.let { "Season override: ${it.label}" } ?: "Season set to Auto",
                )
        }
    }

    fun setPreferredLightUnit(unit: LightUnit) {
        launchMutation("Unable to save light unit setting.") {
            container.userPreferencesRepository.setPreferredLightUnit(unit)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        launchMutation("Unable to save haptics setting.") {
            container.userPreferencesRepository.setHapticsEnabled(enabled)
        }
    }

    fun exportBackupJson() {
        launchMutation("Unable to export backup JSON.") {
            val json = container.backupRepository.exportBackupJson()
            container.careSheetExporter
                .exportJsonBackupFile(json)
                .onSuccess { artifact ->
                    meta.value =
                        meta.value.copy(
                            lastJson = json,
                            lastArtifact = artifact,
                            status = artifact.summary,
                        )
                }.onFailure {
                    meta.value =
                        meta.value.copy(
                            lastJson = json,
                            status = "Prepared JSON backup (${json.length} chars)",
                        )
                }
        }
    }

    fun restoreBackupJson(rawJson: String) {
        launchMutation("Restore failed: please paste a valid VerdantPulse JSON backup.") {
            container.backupRepository
                .restoreBackupJson(rawJson, replaceExisting = true)
                .onSuccess { backup ->
                    meta.value =
                        meta.value.copy(
                            status = "Restored ${backup.plants.size} plants & ${backup.rooms.size} rooms",
                        )
                }.onFailure {
                    meta.value =
                        meta.value.copy(
                            status = "Restore failed: please paste a valid VerdantPulse JSON backup.",
                        )
                }
        }
    }

    fun clearExportCache() {
        launchMutation("Unable to clear export cache.") {
            val removed = container.careSheetExporter.clearExportCache()
            meta.value =
                meta.value.copy(
                    lastArtifact = null,
                    status =
                    if (removed == 0) {
                        "Export cache is already clean."
                    } else {
                        "Cleared $removed cached export file(s)."
                    },
                )
        }
    }

    fun signIn(activity: Activity?, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            meta.value = meta.value.copy(authBusy = true, authError = null, resetMessage = null)
            container.accountAuthRepository
                .signIn(activity)
                .onSuccess { signedIn ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            status = "Signed in as ${signedIn.displayName}",
                        )
                    onSuccess?.invoke()
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: "Google sign-in couldn't complete.",
                        )
                }
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            meta.value = meta.value.copy(authBusy = true, authError = null, resetMessage = null)
            container.accountAuthRepository
                .signInWithEmail(email, password)
                .onSuccess { signedIn ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            status = "Welcome back, ${signedIn.displayName}",
                        )
                    onSuccess?.invoke()
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: "Sign-in failed. Please try again.",
                        )
                }
        }
    }

    fun createAccountWithEmail(displayName: String, email: String, password: String, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            meta.value = meta.value.copy(authBusy = true, authError = null, resetMessage = null)
            container.accountAuthRepository
                .createAccountWithEmail(displayName, email, password)
                .onSuccess { signedIn ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            status = "Created account for ${signedIn.displayName}",
                        )
                    onSuccess?.invoke()
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: "Couldn't create account.",
                        )
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            meta.value = meta.value.copy(authBusy = true, authError = null, resetMessage = null)
            container.accountAuthRepository
                .sendPasswordReset(email)
                .onSuccess {
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            resetMessage = "Password reset email sent to ${email.trim()}.",
                        )
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: "Couldn't send password reset email.",
                        )
                }
        }
    }

    fun syncNow() {
        val account = container.accountAuthRepository.accountState.value as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            container.cloudSyncRepository
                .syncNow(account.uid, account.isPreviewSession)
                .onSuccess { syncState ->
                    meta.value = meta.value.copy(status = syncState.message ?: "Cloud sync complete")
                }.onFailure { err ->
                    meta.value = meta.value.copy(status = err.message ?: "Cloud sync failed")
                }
        }
    }

    fun signOut() {
        launchMutation("Unable to sign out right now.") {
            container.accountAuthRepository.signOut()
            container.cloudSyncRepository.clearLocalSyncMetadata()
            meta.value =
                meta.value.copy(
                    pendingReauth = null,
                    status = "Signed out. Local conservatory data stays safe on this device.",
                )
        }
    }

    fun requestDeleteAccount() {
        val account = container.accountAuthRepository.accountState.value as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            meta.value = meta.value.copy(deleteBusy = true, authError = null)
            try {
                val result =
                    container.accountAuthRepository.deleteAccount { uid ->
                        container.cloudSyncRepository.deleteUserCloudData(uid, account.isPreviewSession)
                    }
                handleDeleteAccountResult(result)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                meta.value = meta.value.copy(deleteBusy = false, status = "Unable to delete cloud account right now.")
            }
        }
    }

    fun reauthenticateGoogleAndDelete(activity: Activity?) {
        viewModelScope.launch {
            meta.value = meta.value.copy(deleteBusy = true, authError = null)
            try {
                val reauth = container.accountAuthRepository.reauthenticateWithGoogle(activity)
                if (reauth.isFailure) {
                    meta.value =
                        meta.value.copy(
                            deleteBusy = false,
                            authError = reauth.exceptionOrNull()?.message ?: "Google verification failed.",
                        )
                } else {
                    val account = container.accountAuthRepository.accountState.value as? AccountState.SignedIn
                    val result =
                        container.accountAuthRepository.deleteAccount { uid ->
                            container.cloudSyncRepository.deleteUserCloudData(
                                uid,
                                account?.isPreviewSession ?: false,
                            )
                        }
                    handleDeleteAccountResult(result)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                meta.value = meta.value.copy(deleteBusy = false, authError = "Google verification failed.")
            }
        }
    }

    fun reauthenticatePasswordAndDelete(password: String) {
        viewModelScope.launch {
            meta.value = meta.value.copy(deleteBusy = true, authError = null)
            try {
                val reauth = container.accountAuthRepository.reauthenticateWithPassword(password)
                if (reauth.isFailure) {
                    meta.value =
                        meta.value.copy(
                            deleteBusy = false,
                            authError = reauth.exceptionOrNull()?.message ?: "Password verification failed.",
                        )
                } else {
                    val account = container.accountAuthRepository.accountState.value as? AccountState.SignedIn
                    val result =
                        container.accountAuthRepository.deleteAccount { uid ->
                            container.cloudSyncRepository.deleteUserCloudData(
                                uid,
                                account?.isPreviewSession ?: false,
                            )
                        }
                    handleDeleteAccountResult(result)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                meta.value = meta.value.copy(deleteBusy = false, authError = "Password verification failed.")
            }
        }
    }

    private suspend fun handleDeleteAccountResult(result: DeleteAccountResult) {
        when (result) {
            DeleteAccountResult.Success -> {
                container.cloudSyncRepository.clearLocalSyncMetadata()
                meta.value =
                    meta.value.copy(
                        deleteBusy = false,
                        pendingReauth = null,
                        authError = null,
                        status = "Cloud account deleted. Returned to offline mode.",
                    )
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                meta.value =
                    meta.value.copy(
                        deleteBusy = false,
                        pendingReauth = result,
                    )
            }
            is DeleteAccountResult.Failure -> {
                val hasDialog = meta.value.pendingReauth != null
                meta.value =
                    meta.value.copy(
                        deleteBusy = false,
                        authError = if (hasDialog) result.message else null,
                        status = if (hasDialog) meta.value.status else result.message,
                    )
            }
        }
    }

    fun dismissReauthForDelete() {
        meta.value = meta.value.copy(pendingReauth = null, authError = null)
    }

    fun clearAuthMessages() {
        meta.value = meta.value.copy(authError = null, resetMessage = null)
    }

    fun showStatus(message: String) {
        meta.value = meta.value.copy(status = message)
    }

    fun clearStatusMessage() {
        meta.value = meta.value.copy(status = null)
    }

    private fun launchMutation(errorMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                meta.value = meta.value.copy(status = errorMessage)
            }
        }
    }
}

private data class PlatformBundle(
    val tier: AppTier,
    val source: EntitlementSource,
    val prefs: UserPreferences,
    val account: AccountState,
    val sync: CloudSyncState,
)
