package io.appfactory.verdantpulse.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.export.ExportedArtifact
import io.appfactory.verdantpulse.data.prefs.LightUnit
import io.appfactory.verdantpulse.data.prefs.ThemeMode
import io.appfactory.verdantpulse.data.prefs.UserPreferences
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.BillingCatalogState
import io.appfactory.verdantpulse.platform.BillingPlanOption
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
    val selectedBillingPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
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
    private val appContext = container.appContext
    private val meta = MutableStateFlow(SettingsMetaState())

    private val billingBundle =
        combine(
            container.entitlementRepository.selectedPlan,
            container.entitlementRepository.billingCatalog,
        ) { selectedPlan, billingCatalog ->
            selectedPlan to billingCatalog
        }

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
        combine(platformBundle, billingBundle, meta) { platform, (selectedPlan, billingCatalog), m ->
            SettingsUiState(
                tier = platform.tier,
                entitlementSource = platform.source,
                selectedBillingPlan = selectedPlan,
                billingCatalog = billingCatalog,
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
        launchMutation(appContext.getString(R.string.settings_error_pro_preview)) {
            val target = if (enabled) AppTier.PRO else AppTier.FREE
            container.entitlementRepository.setPreviewTier(target)
            meta.value =
                meta.value.copy(
                    status =
                    appContext.getString(
                        if (enabled) R.string.settings_status_pro_enabled else R.string.settings_status_pro_disabled,
                    ),
                )
        }
    }

    fun selectBillingPlan(plan: BillingPlanOption) {
        launchMutation(appContext.getString(R.string.settings_error_purchases)) {
            container.entitlementRepository.selectPlan(plan)
        }
    }

    fun refreshBilling() {
        launchMutation(appContext.getString(R.string.settings_error_purchases)) {
            container.entitlementRepository.refreshEntitlements()
        }
    }

    fun upgradePlan(plan: BillingPlanOption, activity: Activity?) {
        launchMutation(appContext.getString(R.string.settings_error_purchases)) {
            container.entitlementRepository
                .purchaseOrPreviewUpgrade(plan, activity)
                .onSuccess { activeTier ->
                    if (activeTier == AppTier.PRO) {
                        meta.value = meta.value.copy(status = appContext.getString(R.string.settings_status_pro_active))
                    }
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            status = err.message ?: appContext.getString(R.string.settings_error_purchases),
                        )
                }
        }
    }

    fun restorePurchases() {
        launchMutation(appContext.getString(R.string.settings_error_purchases)) {
            val result = container.entitlementRepository.restorePurchases()
            val activeTier = result.getOrElse { container.entitlementRepository.tier.value }
            val message =
                when {
                    result.isFailure ->
                        result.exceptionOrNull()?.message ?: appContext.getString(R.string.settings_error_purchases)
                    activeTier == AppTier.PRO -> appContext.getString(R.string.settings_status_pro_active)
                    container.entitlementRepository.isBillingLive ->
                        appContext.getString(R.string.settings_status_no_purchases)
                    else -> appContext.getString(R.string.settings_status_billing_inactive)
                }
            meta.value = meta.value.copy(status = message)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        launchMutation(appContext.getString(R.string.settings_error_theme)) {
            container.userPreferencesRepository.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        launchMutation(appContext.getString(R.string.settings_error_dynamic_color)) {
            container.userPreferencesRepository.setDynamicColorEnabled(enabled)
        }
    }

    fun setSouthernHemisphere(enabled: Boolean) {
        launchMutation(appContext.getString(R.string.settings_error_hemisphere)) {
            container.userPreferencesRepository.setSouthernHemisphere(enabled)
        }
    }

    fun setSeasonOverride(season: Season?) {
        launchMutation(appContext.getString(R.string.settings_error_season)) {
            container.userPreferencesRepository.setSeasonOverride(season)
            meta.value =
                meta.value.copy(
                    status =
                    if (season != null) {
                        appContext.getString(
                            R.string.settings_status_season_override,
                            appContext.getString(season.labelRes),
                        )
                    } else {
                        appContext.getString(R.string.settings_status_season_auto)
                    },
                )
        }
    }

    fun setPreferredLightUnit(unit: LightUnit) {
        launchMutation(appContext.getString(R.string.settings_error_light_unit)) {
            container.userPreferencesRepository.setPreferredLightUnit(unit)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        launchMutation(appContext.getString(R.string.settings_error_haptics)) {
            container.userPreferencesRepository.setHapticsEnabled(enabled)
        }
    }

    fun exportBackupJson() {
        launchMutation(appContext.getString(R.string.settings_error_export_json)) {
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
                            status = appContext.getString(R.string.settings_status_prepared_json, json.length),
                        )
                }
        }
    }

    fun restoreBackupJson(rawJson: String) {
        launchMutation(appContext.getString(R.string.settings_error_restore_json)) {
            container.backupRepository
                .restoreBackupJson(rawJson, replaceExisting = true)
                .onSuccess { backup ->
                    meta.value =
                        meta.value.copy(
                            status =
                            appContext.getString(
                                R.string.settings_status_restored_backup,
                                backup.plants.size,
                                backup.rooms.size,
                            ),
                        )
                }.onFailure {
                    meta.value =
                        meta.value.copy(
                            status = appContext.getString(R.string.settings_error_restore_json),
                        )
                }
        }
    }

    fun clearExportCache() {
        launchMutation(appContext.getString(R.string.settings_error_clear_cache)) {
            val removed = container.careSheetExporter.clearExportCache()
            meta.value =
                meta.value.copy(
                    lastArtifact = null,
                    status =
                    if (removed == 0) {
                        appContext.getString(R.string.settings_status_cache_clean)
                    } else {
                        appContext.getString(R.string.settings_status_cache_cleared, removed)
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
                            status = appContext.getString(R.string.settings_status_signed_in, signedIn.displayName),
                        )
                    onSuccess?.invoke()
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: appContext.getString(R.string.settings_error_google_signin),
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
                            status =
                            appContext.getString(R.string.settings_status_welcome_back, signedIn.displayName),
                        )
                    onSuccess?.invoke()
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: appContext.getString(R.string.settings_error_email_signin),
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
                            status =
                            appContext.getString(R.string.settings_status_account_created, signedIn.displayName),
                        )
                    onSuccess?.invoke()
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: appContext.getString(R.string.settings_error_create_account),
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
                            resetMessage = appContext.getString(R.string.settings_status_reset_sent, email.trim()),
                        )
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            authBusy = false,
                            authError = err.message ?: appContext.getString(R.string.settings_error_reset),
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
                    meta.value =
                        meta.value.copy(
                            status = syncState.message ?: appContext.getString(R.string.settings_status_sync_complete),
                        )
                }.onFailure { err ->
                    meta.value =
                        meta.value.copy(
                            status = err.message ?: appContext.getString(R.string.settings_error_sync_failed),
                        )
                }
        }
    }

    fun signOut() {
        launchMutation(appContext.getString(R.string.settings_error_signout)) {
            container.accountAuthRepository.signOut()
            container.cloudSyncRepository.clearLocalSyncMetadata()
            meta.value =
                meta.value.copy(
                    pendingReauth = null,
                    status = appContext.getString(R.string.settings_status_signed_out),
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
                meta.value =
                    meta.value.copy(
                        deleteBusy = false,
                        status = appContext.getString(R.string.settings_error_delete_account),
                    )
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
                            authError =
                            reauth.exceptionOrNull()?.message
                                ?: appContext.getString(R.string.settings_error_reauth_google),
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
                meta.value =
                    meta.value.copy(
                        deleteBusy = false,
                        authError = appContext.getString(R.string.settings_error_reauth_google),
                    )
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
                            authError =
                            reauth.exceptionOrNull()?.message
                                ?: appContext.getString(R.string.settings_error_reauth_password),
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
                meta.value =
                    meta.value.copy(
                        deleteBusy = false,
                        authError = appContext.getString(R.string.settings_error_reauth_password),
                    )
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
                        status = appContext.getString(R.string.settings_status_account_deleted),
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
