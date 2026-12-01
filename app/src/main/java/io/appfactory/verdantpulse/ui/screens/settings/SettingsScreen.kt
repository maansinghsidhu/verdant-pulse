package io.appfactory.verdantpulse.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.DistributionInfo
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleSouthernHemisphere: (Boolean) -> Unit,
    onSelectSeasonOverride: (Season?) -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: (String) -> Unit,
    onRestoreStarter: () -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    var restoreInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Settings & Herbarium", style = MaterialTheme.typography.headlineMedium)
                uiState.statusMessage?.let { msg ->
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

        item(key = "tier_card") {
            TierPreviewCard(
                uiState = uiState,
                onToggleProPreview = onToggleProPreview,
            )
        }

        item(key = "appearance_card") {
            AppearanceAndClimateCard(
                uiState = uiState,
                onToggleDynamicColor = onToggleDynamicColor,
                onToggleSouthernHemisphere = onToggleSouthernHemisphere,
                onSelectSeasonOverride = onSelectSeasonOverride,
            )
        }

        item(key = "backup_card") {
            BackupRestoreCard(
                lastExportedJson = uiState.lastExportedJson,
                restoreInput = restoreInput,
                onRestoreInputChange = { restoreInput = it },
                onExportJson = onExportJson,
                onRestoreJson = {
                    if (restoreInput.isNotBlank()) {
                        onRestoreJson(restoreInput)
                        restoreInput = ""
                    }
                },
                onRestoreStarter = onRestoreStarter,
            )
        }

        item(key = "distribution_card") {
            DistributionAndAccountCard(
                uiState = uiState,
                onSignIn = { onSignIn(activity) },
                onSignOut = onSignOut,
            )
        }
    }
}

@Composable
private fun TierPreviewCard(uiState: SettingsUiState, onToggleProPreview: (Boolean) -> Unit) {
    HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Free <-> Pro Preview", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Active tier: ${uiState.tier.name} (${uiState.entitlementSource.name})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("tier_status_label"),
                )
            }
            Switch(
                checked = uiState.tier == AppTier.PRO,
                onCheckedChange = onToggleProPreview,
                modifier = Modifier.testTag("switch_pro_preview"),
            )
        }
        Text(
            text =
            "Free: unlimited plants, live Lux/FC meter, 207 species cards, Glance widget, JSON backup.\n" +
                "Pro: Propagation studio, NPK/Repot dormancy planner, Microclimate Matrix, PDF/PNG care sheets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AppearanceAndClimateCard(
    uiState: SettingsUiState,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleSouthernHemisphere: (Boolean) -> Unit,
    onSelectSeasonOverride: (Season?) -> Unit,
) {
    HerbariumCard {
        Text("Appearance & Climate", style = MaterialTheme.typography.titleLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Material You dynamic color", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = uiState.preferences.dynamicColorEnabled,
                onCheckedChange = onToggleDynamicColor,
                modifier = Modifier.testTag("switch_dynamic_color"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Southern Hemisphere seasons", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = uiState.preferences.southernHemisphere,
                onCheckedChange = onToggleSouthernHemisphere,
            )
        }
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
private fun BackupRestoreCard(
    lastExportedJson: String?,
    restoreInput: String,
    onRestoreInputChange: (String) -> Unit,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onRestoreStarter: () -> Unit,
) {
    HerbariumCard {
        Text("Offline JSON Backup & Restore", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onExportJson,
                modifier = Modifier.testTag("btn_export_json"),
            ) {
                Text("Export JSON")
            }
            OutlinedButton(onClick = onRestoreStarter) {
                Text("Restore Sample")
            }
        }
        lastExportedJson?.let { exported ->
            Text(
                text = "Latest export (${exported.length} chars) saved to cache/exports/",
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
        OutlinedButton(onClick = onRestoreJson, enabled = restoreInput.isNotBlank()) {
            Text("Restore Pasted JSON")
        }
    }
}

@Composable
private fun DistributionAndAccountCard(uiState: SettingsUiState, onSignIn: () -> Unit, onSignOut: () -> Unit) {
    HerbariumCard {
        Text("Distribution & Privacy", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Channel: ${DistributionInfo.CHANNEL}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "100% offline-first. Zero mandatory account, zero ads, zero tracking.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (val account = uiState.accountState) {
            AccountState.SignedOut -> {
                OutlinedButton(onClick = onSignIn) {
                    Text(if (DistributionInfo.IS_FOSS) "Enable Local Profile" else "Optional Sign-In Preview")
                }
            }
            is AccountState.SignedIn -> {
                Text(
                    text = "Profile: ${account.displayName} (${account.provider})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedButton(onClick = onSignOut) {
                    Text("Sign Out")
                }
            }
        }
    }
}
