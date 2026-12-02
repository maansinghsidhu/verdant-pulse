package io.appfactory.verdantpulse.ui.screens.settings

import android.app.Activity
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.BuildConfig
import io.appfactory.verdantpulse.data.export.ExportedArtifact
import io.appfactory.verdantpulse.data.prefs.LightUnit
import io.appfactory.verdantpulse.data.prefs.ThemeMode
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.CloudSyncStatus
import io.appfactory.verdantpulse.platform.DistributionInfo
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onReauthGoogleAndDelete: (Activity?) -> Unit,
    onReauthPasswordAndDelete: (String) -> Unit,
    onDismissReauthForDelete: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectLightUnit: (LightUnit) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSouthernHemisphere: (Boolean) -> Unit,
    onSelectSeasonOverride: (Season?) -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: (String) -> Unit,
    onRestoreStarter: () -> Unit,
    onClearExportCache: () -> Unit,
    onShowStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var restoreInput by rememberSaveable { mutableStateOf("") }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var activeLegalDialog by rememberSaveable { mutableStateOf<LegalDialogKind?>(null) }

    SettingsContentList(
        uiState = uiState,
        restoreInput = restoreInput,
        onRestoreInputChange = { restoreInput = it },
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onSyncNow = onSyncNow,
        onLogoutClick = { showLogoutDialog = true },
        onDeleteAccountClick = { showDeleteDialog = true },
        onToggleProPreview = onToggleProPreview,
        onSelectThemeMode = onSelectThemeMode,
        onToggleDynamicColor = onToggleDynamicColor,
        onSelectLightUnit = onSelectLightUnit,
        onToggleHaptics = onToggleHaptics,
        onToggleSouthernHemisphere = onToggleSouthernHemisphere,
        onSelectSeasonOverride = onSelectSeasonOverride,
        onExportJson = onExportJson,
        onRestoreJson = {
            if (restoreInput.isNotBlank()) {
                onRestoreJson(restoreInput)
                restoreInput = ""
            }
        },
        onRestoreStarter = onRestoreStarter,
        onClearCacheClick = { showClearCacheDialog = true },
        onOpenLegal = { activeLegalDialog = it },
        onShowStatus = onShowStatus,
        modifier = modifier,
    )

    SettingsDialogsHost(
        uiState = uiState,
        showLogoutDialog = showLogoutDialog,
        showDeleteDialog = showDeleteDialog,
        showClearCacheDialog = showClearCacheDialog,
        activeLegalDialog = activeLegalDialog,
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            onSignOut()
        },
        onDismissDelete = { showDeleteDialog = false },
        onConfirmDelete = {
            showDeleteDialog = false
            onRequestDeleteAccount()
        },
        onReauthGoogleAndDelete = onReauthGoogleAndDelete,
        onReauthPasswordAndDelete = onReauthPasswordAndDelete,
        onDismissReauthForDelete = onDismissReauthForDelete,
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            onClearExportCache()
        },
        onDismissLegal = { activeLegalDialog = null },
    )
}

@Composable
private fun SettingsContentList(
    uiState: SettingsUiState,
    restoreInput: String,
    onRestoreInputChange: (String) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSyncNow: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectLightUnit: (LightUnit) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSouthernHemisphere: (Boolean) -> Unit,
    onSelectSeasonOverride: (Season?) -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onRestoreStarter: () -> Unit,
    onClearCacheClick: () -> Unit,
    onOpenLegal: (LegalDialogKind) -> Unit,
    onShowStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") { SettingsHeader(statusMessage = uiState.statusMessage) }
        item(key = "account_card") {
            AccountAndSyncCard(
                uiState = uiState,
                onOpenAuth = onOpenAuth,
                onSyncNow = onSyncNow,
                onLogoutClick = onLogoutClick,
                onDeleteAccountClick = onDeleteAccountClick,
                onExportJson = onExportJson,
            )
        }
        item(key = "membership_card") {
            MembershipSummaryCard(tier = uiState.tier, onOpenSubscription = onOpenSubscription)
        }
        item(key = "appearance_card") {
            AppPreferencesCard(
                uiState = uiState,
                onSelectThemeMode = onSelectThemeMode,
                onToggleDynamicColor = onToggleDynamicColor,
                onSelectLightUnit = onSelectLightUnit,
                onToggleHaptics = onToggleHaptics,
                onToggleSouthernHemisphere = onToggleSouthernHemisphere,
                onSelectSeasonOverride = onSelectSeasonOverride,
            )
        }
        item(key = "data_privacy_card") {
            DataAndPrivacyCard(
                lastExportedJson = uiState.lastExportedJson,
                lastExportedArtifact = uiState.lastExportedArtifact,
                restoreInput = restoreInput,
                onRestoreInputChange = onRestoreInputChange,
                onExportJson = onExportJson,
                onShareExport = { artifact ->
                    if (!ExternalIntentHelper.shareArtifact(context, artifact, "VerdantPulse Backup")) {
                        onShowStatus("No sharing app available on this device.")
                    }
                },
                onRestoreJson = onRestoreJson,
                onRestoreStarter = onRestoreStarter,
                onClearCacheClick = onClearCacheClick,
                onOpenPrivacy = { onOpenLegal(LegalDialogKind.PRIVACY_POLICY) },
                onOpenTerms = { onOpenLegal(LegalDialogKind.TERMS_OF_SERVICE) },
            )
        }
        item(key = "about_card") {
            AboutAndGrowthCard(
                onRate = {
                    if (!ExternalIntentHelper.openPlayStoreListing(context, DistributionInfo.IS_FOSS)) {
                        onShowStatus("Store page unavailable on this device.")
                    }
                },
                onShare = {
                    val text = "Track watering rhythm & measure plant light offline with VerdantPulse!"
                    if (!ExternalIntentHelper.shareApp(context, text)) {
                        onShowStatus("No sharing app available on this device.")
                    }
                },
                onFeedback = {
                    if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.GITHUB_ISSUES_URL)) {
                        onShowStatus("Browser unavailable on this device.")
                    }
                },
                onLicenses = { onOpenLegal(LegalDialogKind.OPEN_SOURCE_LICENSES) },
            )
        }
        item(key = "developer_preview") {
            CollapsibleDeveloperSection(tier = uiState.tier, onToggleProPreview = onToggleProPreview)
        }
    }
}

@Composable
private fun SettingsDialogsHost(
    uiState: SettingsUiState,
    showLogoutDialog: Boolean,
    showDeleteDialog: Boolean,
    showClearCacheDialog: Boolean,
    activeLegalDialog: LegalDialogKind?,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onReauthGoogleAndDelete: (Activity?) -> Unit,
    onReauthPasswordAndDelete: (String) -> Unit,
    onDismissReauthForDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLegal: () -> Unit,
) {
    val activity = LocalContext.current as? Activity
    if (showLogoutDialog) {
        LogoutConfirmDialog(onDismiss = onDismissLogout, onConfirmLogout = onConfirmLogout)
    }
    if (showDeleteDialog) {
        val accountEmail = (uiState.accountState as? AccountState.SignedIn)?.email.orEmpty()
        DeleteAccountTwoStepDialog(
            email = accountEmail,
            isBusy = uiState.deleteAccountBusy,
            onDismiss = onDismissDelete,
            onConfirmPermanentDelete = onConfirmDelete,
        )
    }
    uiState.pendingReauthForDelete?.let { pending ->
        ReauthForDeleteDialog(
            pending = pending,
            activity = activity,
            isBusy = uiState.deleteAccountBusy,
            errorMessage = uiState.authErrorMessage,
            onDismiss = onDismissReauthForDelete,
            onReauthGoogle = onReauthGoogleAndDelete,
            onReauthPassword = onReauthPasswordAndDelete,
        )
    }
    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearCache,
            title = { Text("Clear Export Cache?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("Removes temporary exported PDF, PNG, and JSON files from app cache.") },
            confirmButton = { Button(onClick = onConfirmClearCache) { Text("Clear Cache") } },
            dismissButton = { TextButton(onClick = onDismissClearCache) { Text("Cancel") } },
        )
    }
    activeLegalDialog?.let { kind -> LegalDocumentDialog(kind = kind, onDismiss = onDismissLegal) }
}

@Composable
private fun SettingsHeader(statusMessage: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Settings & Herbarium", style = MaterialTheme.typography.headlineMedium)
        statusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountAndSyncCard(
    uiState: SettingsUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
    onExportJson: () -> Unit,
) {
    HerbariumCard {
        Text(
            text = if (uiState.supportsCloudAccounts) "Account & Cloud Sync" else "Offline-First Privacy",
            style = MaterialTheme.typography.titleLarge,
        )
        if (!uiState.supportsCloudAccounts) {
            Text(
                text =
                "FOSS edition runs 100% offline with zero trackers or network access. " +
                    "Use Local JSON Export below to move your conservatory between devices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onExportJson) {
                Text("Export Local Backup")
            }
        } else {
            when (val account = uiState.accountState) {
                AccountState.SignedOut -> {
                    Text(
                        text =
                        "Back up your plants, rooms, and propagation milestones across devices. " +
                            "100% optional — your conservatory always works offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onOpenAuth,
                        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
                    ) {
                        Text("Sign In / Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                is AccountState.SignedIn -> {
                    SignedInAccountBody(
                        account = account,
                        uiState = uiState,
                        onSyncNow = onSyncNow,
                        onLogoutClick = onLogoutClick,
                        onDeleteAccountClick = onDeleteAccountClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignedInAccountBody(
    account: AccountState.SignedIn,
    uiState: SettingsUiState,
    onSyncNow: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
) {
    val lastSyncMs = uiState.syncState.lastSyncedAtMs ?: uiState.preferences.lastCloudSyncEpochMillis
    val syncLabel =
        when (uiState.syncState.status) {
            CloudSyncStatus.SYNCING -> "Syncing conservatory..."
            CloudSyncStatus.ERROR -> uiState.syncState.message ?: "Sync needs attention"
            else ->
                if (lastSyncMs != null && lastSyncMs > 0L) {
                    "Last synced ${DateUtils.getRelativeTimeSpanString(lastSyncMs)}"
                } else {
                    "Ready to sync"
                }
        }

    SignedInProfileRow(account = account, syncLabel = syncLabel)
    SignedInActionsRow(
        isSyncing = uiState.syncState.status == CloudSyncStatus.SYNCING,
        hasSyncedBefore = lastSyncMs != null,
        onSyncNow = onSyncNow,
        onLogoutClick = onLogoutClick,
        onDeleteAccountClick = onDeleteAccountClick,
    )
}

@Composable
private fun SignedInProfileRow(account: AccountState.SignedIn, syncLabel: String) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "VP" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(46.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = account.email.ifBlank { account.provider },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${account.providerKind.label} · $syncLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInActionsRow(
    isSyncing: Boolean,
    hasSyncedBefore: Boolean,
    onSyncNow: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteAccountClick: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onSyncNow,
            enabled = !isSyncing,
            modifier = Modifier.testTag("btn_sync_now"),
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    imageVector = if (hasSyncedBefore) Icons.Outlined.CloudDone else Icons.Outlined.Sync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text("Sync Now")
        }
        OutlinedButton(onClick = onLogoutClick, modifier = Modifier.testTag("btn_logout")) {
            Text("Log Out")
        }
        TextButton(
            onClick = onDeleteAccountClick,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("btn_delete_account"),
        ) {
            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Delete Account")
        }
    }
}

@Composable
private fun MembershipSummaryCard(tier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = tier == AppTier.PRO
    HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Plan & Membership", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (isPro) "Active plan: Pro Conservatory" else "Active plan: Free Forever",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("tier_status_label"),
                )
            }
            Surface(
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = if (isPro) "PRO" else "FREE",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Text(
            text =
            "Free includes unlimited plants, live Lux/FC meter, 207+ species cards & JSON backup. " +
                "Pro unlocks Propagation Studio, NPK Planner, Microclimate Matrix & Care Sheets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onOpenSubscription,
            modifier = Modifier.fillMaxWidth().testTag("btn_open_subscription"),
        ) {
            Text("Manage Plan & Compare Features", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AppPreferencesCard(
    uiState: SettingsUiState,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectLightUnit: (LightUnit) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSouthernHemisphere: (Boolean) -> Unit,
    onSelectSeasonOverride: (Season?) -> Unit,
) {
    HerbariumCard {
        Text("App Preferences", style = MaterialTheme.typography.titleLarge)
        Text("Theme", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = uiState.preferences.themeMode == mode,
                    onClick = { onSelectThemeMode(mode) },
                    label = { Text(mode.label, maxLines = 1) },
                    modifier = Modifier.testTag("chip_theme_${mode.name.lowercase()}"),
                )
            }
        }
        PreferenceSwitchRow(
            label = "Material You dynamic color",
            checked = uiState.preferences.dynamicColorEnabled,
            onCheckedChange = onToggleDynamicColor,
            tag = "switch_dynamic_color",
        )
        Text("Light Meter Primary Unit", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LightUnit.entries.forEach { unit ->
                FilterChip(
                    selected = uiState.preferences.preferredLightUnit == unit,
                    onClick = { onSelectLightUnit(unit) },
                    label = { Text(unit.label, maxLines = 1) },
                )
            }
        }
        PreferenceSwitchRow(
            label = "Watering haptic feedback",
            checked = uiState.preferences.hapticsEnabled,
            onCheckedChange = onToggleHaptics,
            tag = "switch_haptics",
        )
        PreferenceSwitchRow(
            label = "Southern Hemisphere seasons",
            checked = uiState.preferences.southernHemisphere,
            onCheckedChange = onToggleSouthernHemisphere,
            tag = "switch_southern_hemisphere",
        )
        Text("Seasonal Evapotranspiration Override", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = uiState.preferences.seasonOverride == null,
                onClick = { onSelectSeasonOverride(null) },
                label = { Text("Auto") },
            )
            Season.entries.forEach { season ->
                FilterChip(
                    selected = uiState.preferences.seasonOverride == season,
                    onClick = { onSelectSeasonOverride(season) },
                    label = { Text(season.label) },
                )
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, tag: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataAndPrivacyCard(
    lastExportedJson: String?,
    lastExportedArtifact: ExportedArtifact?,
    restoreInput: String,
    onRestoreInputChange: (String) -> Unit,
    onExportJson: () -> Unit,
    onShareExport: (ExportedArtifact) -> Unit,
    onRestoreJson: () -> Unit,
    onRestoreStarter: () -> Unit,
    onClearCacheClick: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    HerbariumCard {
        Text("Data & Privacy", style = MaterialTheme.typography.titleLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onExportJson,
                modifier = Modifier.testTag("btn_export_json"),
            ) {
                Text("Export JSON")
            }
            if (lastExportedArtifact != null) {
                OutlinedButton(onClick = { onShareExport(lastExportedArtifact) }) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share File")
                }
            }
            OutlinedButton(onClick = onRestoreStarter) {
                Text("Restore Sample")
            }
        }
        lastExportedJson?.let { exported ->
            Text(
                text = "Latest backup (${exported.length} chars) saved locally",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        OutlinedTextField(
            value = restoreInput,
            onValueChange = onRestoreInputChange,
            label = { Text("Paste backup JSON to restore") },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onRestoreJson, enabled = restoreInput.isNotBlank()) {
                Text("Restore Pasted JSON")
            }
            TextButton(onClick = onClearCacheClick) {
                Text("Clear Export Cache")
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("btn_privacy_policy")) {
                Text("Privacy Policy")
            }
            TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_terms_of_service")) {
                Text("Terms of Service")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutAndGrowthCard(
    onRate: () -> Unit,
    onShare: () -> Unit,
    onFeedback: () -> Unit,
    onLicenses: () -> Unit,
) {
    HerbariumCard {
        Text("About & Growth", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "VerdantPulse v${BuildConfig.VERSION_NAME} · ${DistributionInfo.CHANNEL}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "Zero ads, zero tracking. Crafted for calm indoor plant care.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onRate) { Text("Rate App") }
            TextButton(onClick = onShare) { Text("Share App") }
            TextButton(onClick = onFeedback) { Text("Send Feedback") }
            TextButton(onClick = onLicenses) { Text("Open-Source Licenses") }
        }
    }
}

@Composable
private fun CollapsibleDeveloperSection(tier: AppTier, onToggleProPreview: (Boolean) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp)
                .testTag("section_developer_preview"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Developer & Preview", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Test Free & Pro Conservatory modes locally",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse developer options" else "Expand developer options",
            )
        }

        if (expanded) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { onToggleProPreview(tier != AppTier.PRO) }
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Pro Feature Preview", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (tier == AppTier.PRO) "Previewing Pro Conservatory" else "Standard Free mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = tier == AppTier.PRO,
                    onCheckedChange = onToggleProPreview,
                    modifier = Modifier.testTag("switch_pro_preview"),
                )
            }
        }
    }
}
