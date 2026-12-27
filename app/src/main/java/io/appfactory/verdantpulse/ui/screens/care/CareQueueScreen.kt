package io.appfactory.verdantpulse.ui.screens.care

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.repository.AddPlantRequest
import io.appfactory.verdantpulse.data.repository.PlantWithCadence
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.ui.components.BotanicalTextLocalizer
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.components.UrgencyPill
import io.appfactory.verdantpulse.ui.components.WaterRippleButton
import io.appfactory.verdantpulse.ui.viewmodel.ConservatoryUiState

@Composable
fun CareQueueScreen(
    uiState: ConservatoryUiState,
    preselectedSpecies: PlantSpecies?,
    onClearPreselectedSpecies: () -> Unit,
    onWaterPlant: (String, String) -> Unit,
    onMistPlant: (String, String) -> Unit,
    onSnoozePlant: (String, String) -> Unit,
    onAddPlant: (AddPlantRequest) -> Unit,
    onDeletePlant: (String, String) -> Unit,
    onRestoreStarter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingDeleteName by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(preselectedSpecies) {
        if (preselectedSpecies != null) {
            showAddDialog = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("fab_add_plant"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.care_cd_add_plant))
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") { CareHeaderSection(uiState = uiState) }

            if (uiState.careQueue.isEmpty() && !uiState.isLoading) {
                item(key = "empty") {
                    EmptyConservatoryCard(
                        onAddClick = { showAddDialog = true },
                        onRestoreClick = onRestoreStarter,
                    )
                }
            } else {
                items(items = uiState.careQueue, key = { it.plant.id }) { item ->
                    val displayName = BotanicalTextLocalizer.plantNickname(item.plant.id, item.plant.nickname)
                    PlantCareCard(
                        item = item,
                        hapticsEnabled = uiState.preferences.hapticsEnabled,
                        onWater = { onWaterPlant(item.plant.id, displayName) },
                        onMist = { onMistPlant(item.plant.id, displayName) },
                        onSnooze = { onSnoozePlant(item.plant.id, displayName) },
                        onDelete = {
                            pendingDeleteId = item.plant.id
                            pendingDeleteName = displayName
                        },
                    )
                }
            }
        }
    }

    CareQueueDialogs(
        showAddDialog = showAddDialog,
        pendingDeleteId = pendingDeleteId,
        pendingDeleteName = pendingDeleteName,
        uiState = uiState,
        preselectedSpecies = preselectedSpecies,
        onDismissAdd = {
            showAddDialog = false
            onClearPreselectedSpecies()
        },
        onSaveAdd = { request ->
            onAddPlant(request)
            showAddDialog = false
            onClearPreselectedSpecies()
        },
        onDismissDelete = { pendingDeleteId = null },
        onConfirmDelete = { id, name ->
            onDeletePlant(id, name)
            pendingDeleteId = null
        },
    )
}

@Composable
private fun CareQueueDialogs(
    showAddDialog: Boolean,
    pendingDeleteId: String?,
    pendingDeleteName: String,
    uiState: ConservatoryUiState,
    preselectedSpecies: PlantSpecies?,
    onDismissAdd: () -> Unit,
    onSaveAdd: (AddPlantRequest) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: (String, String) -> Unit,
) {
    if (showAddDialog) {
        AddPlantDialog(
            rooms = uiState.rooms,
            speciesCatalog = uiState.allSpecies,
            initialSpecies = preselectedSpecies,
            onDismiss = onDismissAdd,
            onSave = onSaveAdd,
        )
    }

    pendingDeleteId?.let { id ->
        DeletePlantConfirmDialog(
            plantName = pendingDeleteName,
            onDismiss = onDismissDelete,
            onConfirm = { onConfirmDelete(id, pendingDeleteName) },
        )
    }
}

@Composable
private fun CareHeaderSection(uiState: ConservatoryUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    stringResource(
                        R.string.care_subtitle_season_cadence,
                        stringResource(uiState.activeSeason.labelRes),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = stringResource(R.string.care_due_count_format, uiState.dueCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                    Modifier
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("care_due_count"),
                )
            }
        }

        uiState.bannerMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlantCareCard(
    item: PlantWithCadence,
    hapticsEnabled: Boolean,
    onWater: () -> Unit,
    onMist: () -> Unit,
    onSnooze: () -> Unit,
    onDelete: () -> Unit,
) {
    val plant = item.plant
    val cadence = item.cadence
    val displayName = BotanicalTextLocalizer.plantNickname(plant.id, plant.nickname)
    val displayRoom = BotanicalTextLocalizer.roomName(plant.roomId, plant.roomName)
    val displaySoilRule = BotanicalTextLocalizer.soilDrynessRule(plant.soilDrynessRule)

    HerbariumCard(modifier = Modifier.testTag("plant_card_${plant.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${plant.botanicalName} · $displayRoom",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            UrgencyPill(urgency = cadence.urgency, daysUntilDue = cadence.daysUntilDue)
        }

        Text(
            text =
            stringResource(
                R.string.care_schedule_line_format,
                cadence.effectiveIntervalDays,
                stringResource(plant.potSize.labelRes),
                stringResource(plant.potMaterial.labelRes),
                displaySoilRule,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val petLabel =
            stringResource(if (plant.petSafe) R.string.care_pet_safe else R.string.care_toxic_to_pets)
        Text(
            text =
            stringResource(
                R.string.care_light_humidity_pet_format,
                stringResource(plant.idealLightZone.labelRes),
                plant.idealHumidityMin,
                petLabel,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        PlantCareActionsRow(
            plantId = plant.id,
            plantNickname = plant.nickname,
            mistingEnabled = plant.mistingEnabled,
            mistingDueToday = cadence.mistingDueToday,
            hapticsEnabled = hapticsEnabled,
            onWater = onWater,
            onSnooze = onSnooze,
            onMist = onMist,
            onDelete = onDelete,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlantCareActionsRow(
    plantId: String,
    plantNickname: String,
    mistingEnabled: Boolean,
    mistingDueToday: Boolean,
    hapticsEnabled: Boolean,
    onWater: () -> Unit,
    onSnooze: () -> Unit,
    onMist: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WaterRippleButton(
                label = stringResource(R.string.care_action_water),
                onClick = onWater,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.testTag("btn_water_$plantId"),
            )
            OutlinedButton(
                onClick = onSnooze,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_snooze_$plantId"),
            ) {
                Icon(Icons.Outlined.Snooze, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.care_action_snooze_2d),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (mistingEnabled) {
                TextButton(
                    onClick = onMist,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_mist_$plantId"),
                ) {
                    Text(
                        text =
                        stringResource(
                            if (mistingDueToday) R.string.care_action_mist_now else R.string.care_action_mist,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.testTag("btn_delete_$plantId")) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.care_cd_remove_plant, plantNickname),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyConservatoryCard(onAddClick: () -> Unit, onRestoreClick: () -> Unit) {
    HerbariumCard {
        Icon(
            imageVector = Icons.Outlined.Spa,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.care_empty_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(R.string.care_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onAddClick,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_empty_add_plant"),
            ) {
                Text(
                    text = stringResource(R.string.care_empty_add_first),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onRestoreClick,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_empty_restore_sample"),
            ) {
                Text(
                    text = stringResource(R.string.care_empty_restore_sample),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeletePlantConfirmDialog(plantName: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_delete_plant"),
        title = {
            Text(
                text = stringResource(R.string.care_delete_dialog_title, plantName),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.care_delete_dialog_body, plantName),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("btn_confirm_delete_plant"),
            ) {
                Text(stringResource(R.string.action_remove))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_delete_plant")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
