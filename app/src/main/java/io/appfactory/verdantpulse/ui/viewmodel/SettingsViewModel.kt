package io.appfactory.verdantpulse.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.data.prefs.UserPreferences
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.EntitlementSource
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
    val lastExportedJson: String? = null,
    val statusMessage: String? = null,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val lastJson = MutableStateFlow<String?>(null)
    private val status = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.userPreferencesRepository.preferences,
            container.accountAuthRepository.accountState,
            combine(lastJson, status) { json, msg -> json to msg },
        ) { tier, source, prefs, account, (json, msg) ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                isBillingLive = container.entitlementRepository.isBillingLive,
                preferences = prefs,
                accountState = account,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                lastExportedJson = json,
                statusMessage = msg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SettingsUiState(),
        )

    fun setProPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val target = if (enabled) AppTier.PRO else AppTier.FREE
            container.entitlementRepository.setPreviewTier(target)
            status.value = if (enabled) "Pro Preview enabled" else "Switched to Free tier"
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            container.userPreferencesRepository.setDynamicColorEnabled(enabled)
        }
    }

    fun setSouthernHemisphere(enabled: Boolean) {
        viewModelScope.launch {
            container.userPreferencesRepository.setSouthernHemisphere(enabled)
        }
    }

    fun setSeasonOverride(season: Season?) {
        viewModelScope.launch {
            container.userPreferencesRepository.setSeasonOverride(season)
            status.value = season?.let { "Season override: ${it.label}" } ?: "Season set to Auto"
        }
    }

    fun exportBackupJson() {
        viewModelScope.launch {
            val json = container.backupRepository.exportBackupJson()
            lastJson.value = json
            container.careSheetExporter
                .exportJsonBackupFile(json)
                .onSuccess { artifact -> status.value = artifact.summary }
                .onFailure { status.value = "Prepared JSON (${json.length} chars)" }
        }
    }

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            container.backupRepository
                .restoreBackupJson(rawJson, replaceExisting = true)
                .onSuccess { backup ->
                    status.value = "Restored ${backup.plants.size} plants & ${backup.rooms.size} rooms"
                }.onFailure { err ->
                    status.value = "Restore failed: ${err.message}"
                }
        }
    }

    fun signIn(activity: Activity?) {
        viewModelScope.launch {
            container.accountAuthRepository
                .signIn(activity)
                .onSuccess { status.value = "Signed in (${it.provider})" }
                .onFailure { status.value = "Sign-in unavailable: ${it.message}" }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            status.value = "Signed out (offline mode)"
        }
    }
}
