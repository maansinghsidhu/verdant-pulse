package io.appfactory.verdantpulse.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.BuildConfig
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.export.ExportedArtifact
import io.appfactory.verdantpulse.data.prefs.LightUnit
import io.appfactory.verdantpulse.data.prefs.ThemeMode
import io.appfactory.verdantpulse.data.repository.BackupRepository
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AppLocaleManager
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.CloudSyncStatus
import io.appfactory.verdantpulse.platform.DistributionInfo
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val MAX_RESTORE_PASTE_CHARS = 512_000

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
    var restoreInput by remember { mutableStateOf("") }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var activeLegalDialog by rememberSaveable { mutableStateOf<LegalDialogKind?>(null) }

    val context = LocalContext.current
    val restoreFileLauncher =
        rememberBackupFilePicker(context = context, onJsonLoaded = onRestoreJson, onError = onShowStatus)

    SettingsContentList(
        uiState = uiState,
        restoreInput = restoreInput,
        onRestoreInputChange = { restoreInput = it.take(MAX_RESTORE_PASTE_CHARS) },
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
        onOpenLanguagePicker = { showLanguageDialog = true },
        onExportJson = onExportJson,
        onRestoreJson = {
            if (restoreInput.isNotBlank()) {
                onRestoreJson(restoreInput)
                restoreInput = ""
            }
        },
        onRestoreFromFile = {
            restoreFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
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
        showLanguageDialog = showLanguageDialog,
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
        onDismissLanguage = { showLanguageDialog = false },
        onDismissLegal = { activeLegalDialog = null },
        onShowStatus = onShowStatus,
    )
}

@Composable
private fun rememberBackupFilePicker(context: Context, onJsonLoaded: (String) -> Unit, onError: (String) -> Unit) =
    rememberCoroutineScope().let { scope ->
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val json = readBackupUriUtf8(context, uri)
                    if (json != null) {
                        onJsonLoaded(json)
                    } else {
                        onError(context.getString(R.string.settings_restore_file_error))
                    }
                }
            }
        }
    }

private suspend fun readBackupUriUtf8(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8_192)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read <= 0) break
                total += read
                if (total > BackupRepository.MAX_BACKUP_BYTES) {
                    return@withContext null
                }
                out.write(buffer, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }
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
    onOpenLanguagePicker: () -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onRestoreFromFile: () -> Unit,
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
                onShowStatus = onShowStatus,
            )
        }
        item(key = "membership_card") {
            MembershipSummaryCard(tier = uiState.tier, onOpenSubscription = onOpenSubscription)
        }
        item(key = "appearance_card") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppPreferencesCard(
                    uiState = uiState,
                    onSelectThemeMode = onSelectThemeMode,
                    onToggleDynamicColor = onToggleDynamicColor,
                    onSelectLightUnit = onSelectLightUnit,
                    onToggleHaptics = onToggleHaptics,
                    onToggleSouthernHemisphere = onToggleSouthernHemisphere,
                    onSelectSeasonOverride = onSelectSeasonOverride,
                )
                LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
            }
        }
        item(key = "data_privacy_card") {
            DataAndPrivacyCard(
                lastExportedJson = uiState.lastExportedJson,
                lastExportedArtifact = uiState.lastExportedArtifact,
                restoreInput = restoreInput,
                onRestoreInputChange = onRestoreInputChange,
                onExportJson = onExportJson,
                onShareExport = { artifact ->
                    val title = context.getString(R.string.settings_backup_share_title)
                    if (!ExternalIntentHelper.shareArtifact(context, artifact, title)) {
                        onShowStatus(context.getString(R.string.settings_error_no_share_app))
                    }
                },
                onRestoreJson = onRestoreJson,
                onRestoreFromFile = onRestoreFromFile,
                onRestoreStarter = onRestoreStarter,
                onClearCacheClick = onClearCacheClick,
                onOpenPrivacy = { onOpenLegal(LegalDialogKind.PRIVACY_POLICY) },
                onOpenTerms = { onOpenLegal(LegalDialogKind.TERMS_OF_SERVICE) },
                onShowStatus = onShowStatus,
            )
        }
        item(key = "about_card") {
            SettingsAboutItem(
                onLicenses = { onOpenLegal(LegalDialogKind.OPEN_SOURCE_LICENSES) },
                onShowStatus = onShowStatus,
            )
        }
        item(key = "developer_preview") {
            CollapsibleDeveloperSection(tier = uiState.tier, onToggleProPreview = onToggleProPreview)
        }
    }
}

@Composable
private fun SettingsAboutItem(onLicenses: () -> Unit, onShowStatus: (String) -> Unit) {
    val context = LocalContext.current
    AboutAndGrowthCard(
        onRate = {
            if (!ExternalIntentHelper.openPlayStoreListing(context, DistributionInfo.IS_FOSS)) {
                onShowStatus(context.getString(R.string.settings_error_no_store_page))
            }
        },
        onShare = {
            val text = context.getString(R.string.settings_share_app_text)
            if (!ExternalIntentHelper.shareApp(context, text)) {
                onShowStatus(context.getString(R.string.settings_error_no_share_app))
            }
        },
        onFeedback = {
            if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.GITHUB_ISSUES_URL)) {
                onShowStatus(context.getString(R.string.settings_error_no_browser))
            }
        },
        onLicenses = onLicenses,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SettingsDialogsHost(
    uiState: SettingsUiState,
    showLogoutDialog: Boolean,
    showDeleteDialog: Boolean,
    showClearCacheDialog: Boolean,
    showLanguageDialog: Boolean,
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
    onDismissLanguage: () -> Unit,
    onDismissLegal: () -> Unit,
    onShowStatus: (String) -> Unit,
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
            onShowStatus = onShowStatus,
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
            modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_clear_cache"),
            title = {
                Text(
                    stringResource(R.string.settings_clear_cache_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = { Text(stringResource(R.string.settings_clear_cache_body)) },
            confirmButton = {
                Button(onClick = onConfirmClearCache, modifier = Modifier.testTag("btn_clear_cache_confirm")) {
                    Text(stringResource(R.string.settings_clear_cache_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissClearCache, modifier = Modifier.testTag("btn_clear_cache_cancel")) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    activeLegalDialog?.let { kind ->
        LegalDocumentDialog(
            kind = kind,
            onDismiss = onDismissLegal,
            onShowStatus = onShowStatus,
        )
    }
}

@Composable
private fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    HerbariumCard {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpenLanguagePicker)
                .testTag("btn_language_picker"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_language_picker"),
        title = {
            Text(
                stringResource(R.string.settings_language_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            )
                            .testTag("lang_option_${tag.ifEmpty { "system" }}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_language_cancel"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun SettingsHeader(statusMessage: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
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
    onShowStatus: (String) -> Unit,
) {
    val context = LocalContext.current
    HerbariumCard {
        Text(
            text =
            stringResource(
                if (uiState.supportsCloudAccounts) {
                    R.string.settings_account_title
                } else {
                    R.string.settings_offline_privacy_title
                },
            ),
            style = MaterialTheme.typography.titleLarge,
        )
        if (!uiState.supportsCloudAccounts) {
            Text(
                text = stringResource(R.string.settings_foss_privacy_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.testTag("btn_export_local_backup"),
            ) {
                Text(stringResource(R.string.settings_export_local_backup))
            }
        } else {
            when (val account = uiState.accountState) {
                AccountState.SignedOut -> {
                    Text(
                        text = stringResource(R.string.settings_cloud_signed_out_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onOpenAuth,
                        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
                    ) {
                        Text(
                            stringResource(R.string.settings_sign_in_create_account),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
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
            TextButton(
                onClick = {
                    if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.STUDIO_DELETE_ACCOUNT_URL)) {
                        onShowStatus(context.getString(R.string.settings_error_no_browser))
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_studio_delete_account_link"),
            ) {
                Text(stringResource(R.string.settings_delete_account_web))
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
            CloudSyncStatus.SYNCING -> stringResource(R.string.settings_sync_syncing)
            CloudSyncStatus.ERROR -> uiState.syncState.message ?: stringResource(R.string.settings_sync_needs_attention)
            else ->
                if (lastSyncMs != null && lastSyncMs > 0L) {
                    stringResource(
                        R.string.settings_sync_last_synced_format,
                        DateUtils.getRelativeTimeSpanString(lastSyncMs).toString(),
                    )
                } else {
                    stringResource(R.string.settings_sync_ready)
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
                text =
                stringResource(
                    R.string.settings_sync_provider_format,
                    stringResource(account.providerKind.labelRes),
                    syncLabel,
                ),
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
            Text(stringResource(R.string.settings_sync_now))
        }
        OutlinedButton(onClick = onLogoutClick, modifier = Modifier.testTag("btn_logout")) {
            Text(stringResource(R.string.settings_log_out))
        }
        TextButton(
            onClick = onDeleteAccountClick,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.testTag("btn_delete_account"),
        ) {
            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings_delete_account))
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
                Text(stringResource(R.string.settings_membership_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.settings_membership_pro else R.string.settings_membership_free,
                    ),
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
                    text = stringResource(if (isPro) R.string.settings_badge_pro else R.string.settings_badge_free),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_membership_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onOpenSubscription,
            modifier = Modifier.fillMaxWidth().testTag("btn_open_subscription"),
        ) {
            Text(
                stringResource(R.string.settings_manage_plan_btn),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
        Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.settings_theme_label), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = uiState.preferences.themeMode == mode,
                    onClick = { onSelectThemeMode(mode) },
                    label = { Text(stringResource(mode.labelRes), maxLines = 1) },
                    modifier = Modifier.testTag("chip_theme_${mode.name.lowercase()}"),
                )
            }
        }
        PreferenceSwitchRow(
            label = stringResource(R.string.settings_dynamic_color),
            checked = uiState.preferences.dynamicColorEnabled,
            onCheckedChange = onToggleDynamicColor,
            tag = "switch_dynamic_color",
        )
        Text(stringResource(R.string.settings_light_unit_label), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LightUnit.entries.forEach { unit ->
                FilterChip(
                    selected = uiState.preferences.preferredLightUnit == unit,
                    onClick = { onSelectLightUnit(unit) },
                    label = { Text(stringResource(unit.labelRes), maxLines = 1) },
                    modifier = Modifier.testTag("chip_light_unit_${unit.name.lowercase()}"),
                )
            }
        }
        PreferenceSwitchRow(
            label = stringResource(R.string.settings_haptics_label),
            checked = uiState.preferences.hapticsEnabled,
            onCheckedChange = onToggleHaptics,
            tag = "switch_haptics",
        )
        PreferenceSwitchRow(
            label = stringResource(R.string.settings_southern_hemisphere),
            checked = uiState.preferences.southernHemisphere,
            onCheckedChange = onToggleSouthernHemisphere,
            tag = "switch_southern_hemisphere",
        )
        Text(stringResource(R.string.settings_season_override_label), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = uiState.preferences.seasonOverride == null,
                onClick = { onSelectSeasonOverride(null) },
                label = { Text(stringResource(R.string.settings_season_auto)) },
                modifier = Modifier.testTag("chip_season_auto"),
            )
            Season.entries.forEach { season ->
                FilterChip(
                    selected = uiState.preferences.seasonOverride == season,
                    onClick = { onSelectSeasonOverride(season) },
                    label = { Text(stringResource(season.labelRes)) },
                    modifier = Modifier.testTag("chip_season_${season.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, tag: String) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .testTag(tag),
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
            onCheckedChange = null,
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
    onRestoreFromFile: () -> Unit,
    onRestoreStarter: () -> Unit,
    onClearCacheClick: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onShowStatus: (String) -> Unit,
) {
    val context = LocalContext.current
    HerbariumCard {
        Text(stringResource(R.string.settings_data_privacy_title), style = MaterialTheme.typography.titleLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onExportJson,
                modifier = Modifier.testTag("btn_export_json"),
            ) {
                Text(stringResource(R.string.settings_export_json))
            }
            if (lastExportedArtifact != null) {
                OutlinedButton(
                    onClick = { onShareExport(lastExportedArtifact) },
                    modifier = Modifier.testTag("btn_share_backup_file"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_share_file))
                }
            }
            OutlinedButton(onClick = onRestoreStarter, modifier = Modifier.testTag("btn_restore_sample")) {
                Text(stringResource(R.string.settings_restore_sample))
            }
        }
        lastExportedJson?.let { exported ->
            Text(
                text = stringResource(R.string.settings_latest_backup_format, exported.length),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        OutlinedTextField(
            value = restoreInput,
            onValueChange = onRestoreInputChange,
            label = { Text(stringResource(R.string.settings_paste_json_label)) },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("input_restore_json"),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onRestoreJson,
                enabled = restoreInput.isNotBlank(),
                modifier = Modifier.testTag("btn_restore_pasted_json"),
            ) {
                Text(stringResource(R.string.settings_restore_pasted_json))
            }
            OutlinedButton(onClick = onRestoreFromFile, modifier = Modifier.testTag("btn_import_json_file")) {
                Text(stringResource(R.string.settings_restore_from_file))
            }
            TextButton(onClick = onClearCacheClick, modifier = Modifier.testTag("btn_clear_export_cache")) {
                Text(stringResource(R.string.settings_clear_export_cache))
            }
        }
        DataAndPrivacyLegalLinks(
            onOpenPrivacy = onOpenPrivacy,
            onOpenOnlinePrivacy = {
                if (!ExternalIntentHelper.openUrl(context, ExternalIntentHelper.STUDIO_PRIVACY_POLICY_URL)) {
                    onShowStatus(context.getString(R.string.settings_error_no_browser))
                }
            },
            onOpenTerms = onOpenTerms,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataAndPrivacyLegalLinks(
    onOpenPrivacy: () -> Unit,
    onOpenOnlinePrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onOpenPrivacy, modifier = Modifier.testTag("btn_privacy_policy")) {
            Text(stringResource(R.string.settings_privacy_policy))
        }
        TextButton(
            onClick = onOpenOnlinePrivacy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_studio_privacy_link"),
        ) {
            Text(stringResource(R.string.settings_online_privacy_policy))
        }
        TextButton(onClick = onOpenTerms, modifier = Modifier.testTag("btn_terms_of_service")) {
            Text(stringResource(R.string.settings_terms_of_service))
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
    val channelLabel = stringResource(if (DistributionInfo.IS_FOSS) R.string.channel_foss else R.string.channel_play)
    HerbariumCard {
        Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(R.string.settings_version_channel_format, BuildConfig.VERSION_NAME, channelLabel),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.settings_about_tagline),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onRate, modifier = Modifier.testTag("btn_rate_app")) {
                Text(stringResource(R.string.settings_rate_app))
            }
            TextButton(onClick = onShare, modifier = Modifier.testTag("btn_share_app")) {
                Text(stringResource(R.string.settings_share_app))
            }
            TextButton(onClick = onFeedback, modifier = Modifier.testTag("btn_send_feedback")) {
                Text(stringResource(R.string.settings_send_feedback))
            }
            TextButton(onClick = onLicenses, modifier = Modifier.testTag("btn_open_source_licenses")) {
                Text(stringResource(R.string.settings_open_source_licenses))
            }
        }
    }
}

@Composable
private fun CollapsibleDeveloperSection(tier: AppTier, onToggleProPreview: (Boolean) -> Unit) {
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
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
                Text(stringResource(R.string.settings_dev_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = stringResource(R.string.settings_dev_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription =
                stringResource(
                    if (expanded) R.string.settings_dev_cd_collapse else R.string.settings_dev_cd_expand,
                ),
            )
        }

        if (expanded) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = tier == AppTier.PRO,
                        role = Role.Switch,
                        onValueChange = onToggleProPreview,
                    )
                    .padding(top = 4.dp)
                    .testTag("switch_pro_preview"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        stringResource(R.string.settings_dev_preview_title),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text =
                        stringResource(
                            if (tier == AppTier.PRO) {
                                R.string.settings_dev_preview_pro
                            } else {
                                R.string.settings_dev_preview_free
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = tier == AppTier.PRO,
                    onCheckedChange = null,
                )
            }
        }
    }
}
