package io.appfactory.verdantpulse.ui.screens.care

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.data.repository.AddPlantRequest
import io.appfactory.verdantpulse.data.repository.PlantWithCadence
import io.appfactory.verdantpulse.domain.model.PlantSpecies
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
    var showAddDialog by remember(preselectedSpecies) { mutableStateOf(preselectedSpecies != null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("fab_add_plant"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Plant")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                CareHeaderSection(uiState = uiState)
            }

            if (uiState.careQueue.isEmpty() && !uiState.isLoading) {
                item(key = "empty") {
                    EmptyConservatoryCard(
                        onAddClick = { showAddDialog = true },
                        onRestoreClick = onRestoreStarter,
                    )
                }
            } else {
                items(items = uiState.careQueue, key = { it.plant.id }) { item ->
                    PlantCareCard(
                        item = item,
                        onWater = { onWaterPlant(item.plant.id, item.plant.nickname) },
                        onMist = { onMistPlant(item.plant.id, item.plant.nickname) },
                        onSnooze = { onSnoozePlant(item.plant.id, item.plant.nickname) },
                        onDelete = { onDeletePlant(item.plant.id, item.plant.nickname) },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddPlantDialog(
            rooms = uiState.rooms,
            speciesCatalog = uiState.allSpecies,
            initialSpecies = preselectedSpecies,
            onDismiss = {
                showAddDialog = false
                onClearPreselectedSpecies()
            },
            onSave = { request ->
                onAddPlant(request)
                showAddDialog = false
                onClearPreselectedSpecies()
            },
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
            Column {
                Text(
                    text = "VerdantPulse",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Today's Care Queue · ${uiState.activeSeason.label} Cadence",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = "${uiState.dueCount} due",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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

@Composable
private fun PlantCareCard(
    item: PlantWithCadence,
    onWater: () -> Unit,
    onMist: () -> Unit,
    onSnooze: () -> Unit,
    onDelete: () -> Unit,
) {
    val plant = item.plant
    val cadence = item.cadence

    HerbariumCard(modifier = Modifier.testTag("plant_card_${plant.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plant.nickname,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${plant.botanicalName} · ${plant.roomName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            UrgencyPill(urgency = cadence.urgency, daysUntilDue = cadence.daysUntilDue)
        }

        Text(
            text =
            "Every ${cadence.effectiveIntervalDays}d · ${plant.potSize.label} ${plant.potMaterial.label} · " +
                plant.soilDrynessRule,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val petLabel = if (plant.petSafe) "Pet-safe" else "Toxic to pets"
        Text(
            text = "${plant.idealLightZone.label} · ${plant.idealHumidityMin}%+ RH · $petLabel",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                WaterRippleButton(
                    label = "Water",
                    onClick = onWater,
                    modifier = Modifier.testTag("btn_water_${plant.id}"),
                )
                OutlinedButton(
                    onClick = onSnooze,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_snooze_${plant.id}"),
                ) {
                    Icon(Icons.Outlined.Snooze, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+2d", style = MaterialTheme.typography.labelMedium)
                }
                if (plant.mistingEnabled) {
                    TextButton(
                        onClick = onMist,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(if (cadence.mistingDueToday) "Mist Now" else "Mist")
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${plant.nickname}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyConservatoryCard(onAddClick: () -> Unit, onRestoreClick: () -> Unit) {
    HerbariumCard {
        Icon(
            imageVector = Icons.Outlined.Spa,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Your conservatory is quiet",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = "Add your first houseplant from 207 offline species cards or restore the sample trio.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onAddClick) {
                Text("Add First Plant")
            }
            OutlinedButton(onClick = onRestoreClick) {
                Text("Restore Sample")
            }
        }
    }
}
