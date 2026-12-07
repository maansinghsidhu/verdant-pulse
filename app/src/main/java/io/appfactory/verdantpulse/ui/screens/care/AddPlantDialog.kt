package io.appfactory.verdantpulse.ui.screens.care

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.repository.AddPlantRequest
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.WindowDirection
import io.appfactory.verdantpulse.ui.components.BotanicalTextLocalizer

private fun defaultRoom(): RoomMicroclimate = RoomMicroclimate(
    id = "room-default",
    name = "Living Room",
    windowDirection = WindowDirection.EAST,
    measuredLux = 2_400f,
    measuredFootCandles = 223f,
    humidityPercent = 50,
    tempCelsius = 22f,
    lastMeasuredEpochMillis = 0L,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddPlantDialog(
    rooms: List<RoomMicroclimate>,
    speciesCatalog: List<PlantSpecies>,
    initialSpecies: PlantSpecies?,
    onDismiss: () -> Unit,
    onSave: (AddPlantRequest) -> Unit,
) {
    var selectedSpeciesId by rememberSaveable(initialSpecies?.id) { mutableStateOf(initialSpecies?.id) }
    var nickname by rememberSaveable(initialSpecies?.id) { mutableStateOf(initialSpecies?.commonName.orEmpty()) }
    var selectedRoomId by rememberSaveable { mutableStateOf(rooms.firstOrNull()?.id) }
    var potMaterialName by rememberSaveable { mutableStateOf(PotMaterial.TERRACOTTA.name) }
    var potSizeName by rememberSaveable { mutableStateOf(PotSize.MEDIUM.name) }
    var substrateName by rememberSaveable(initialSpecies?.id) {
        mutableStateOf((initialSpecies?.recommendedSubstrate ?: SubstrateType.ALL_PURPOSE_PEAT).name)
    }
    var baseDays by rememberSaveable(initialSpecies?.id) {
        mutableIntStateOf(initialSpecies?.baseWateringDays ?: 8)
    }
    var mistingEnabled by rememberSaveable(initialSpecies?.id) {
        mutableStateOf(initialSpecies?.mistingBeneficial ?: false)
    }

    val selectedSpecies =
        remember(selectedSpeciesId, speciesCatalog, initialSpecies) {
            findSelectedSpecies(selectedSpeciesId, speciesCatalog, initialSpecies)
        }
    val selectedRoom =
        remember(selectedRoomId, rooms) {
            rooms.firstOrNull { it.id == selectedRoomId } ?: rooms.firstOrNull() ?: defaultRoom()
        }
    val potMaterial = runCatching { PotMaterial.valueOf(potMaterialName) }.getOrDefault(PotMaterial.TERRACOTTA)
    val potSize = runCatching { PotSize.valueOf(potSizeName) }.getOrDefault(PotSize.MEDIUM)
    val substrate = runCatching { SubstrateType.valueOf(substrateName) }.getOrDefault(SubstrateType.ALL_PURPOSE_PEAT)

    AddPlantAlertDialog(
        onDismiss = onDismiss,
        onSave = onSave,
        nickname = nickname,
        onNicknameChange = { nickname = it },
        speciesCatalog = speciesCatalog,
        selectedSpecies = selectedSpecies,
        onSelectSpecies = { sp ->
            selectedSpeciesId = sp.id
            if (nickname.isBlank()) nickname = sp.commonName
            baseDays = sp.baseWateringDays
            substrateName = sp.recommendedSubstrate.name
            mistingEnabled = sp.mistingBeneficial
        },
        rooms = rooms,
        selectedRoom = selectedRoom,
        onSelectRoom = { selectedRoomId = it.id },
        potMaterial = potMaterial,
        onSelectPotMaterial = { potMaterialName = it.name },
        potSize = potSize,
        onSelectPotSize = { potSizeName = it.name },
        substrate = substrate,
        baseDays = baseDays,
        onBaseDaysChange = { baseDays = it.coerceIn(2, 45) },
        mistingEnabled = mistingEnabled,
        onMistingChange = { mistingEnabled = it },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AddPlantAlertDialog(
    onDismiss: () -> Unit,
    onSave: (AddPlantRequest) -> Unit,
    nickname: String,
    onNicknameChange: (String) -> Unit,
    speciesCatalog: List<PlantSpecies>,
    selectedSpecies: PlantSpecies?,
    onSelectSpecies: (PlantSpecies) -> Unit,
    rooms: List<RoomMicroclimate>,
    selectedRoom: RoomMicroclimate,
    onSelectRoom: (RoomMicroclimate) -> Unit,
    potMaterial: PotMaterial,
    onSelectPotMaterial: (PotMaterial) -> Unit,
    potSize: PotSize,
    onSelectPotSize: (PotSize) -> Unit,
    substrate: SubstrateType,
    baseDays: Int,
    onBaseDaysChange: (Int) -> Unit,
    mistingEnabled: Boolean,
    onMistingChange: (Boolean) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_add_plant"),
        title = {
            Text(text = stringResource(R.string.add_plant_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            AddPlantFormBody(
                nickname = nickname,
                onNicknameChange = onNicknameChange,
                speciesCatalog = speciesCatalog,
                selectedSpecies = selectedSpecies,
                onSelectSpecies = onSelectSpecies,
                rooms = rooms,
                selectedRoom = selectedRoom,
                onSelectRoom = onSelectRoom,
                potMaterial = potMaterial,
                onSelectPotMaterial = onSelectPotMaterial,
                potSize = potSize,
                onSelectPotSize = onSelectPotSize,
                baseDays = baseDays,
                onBaseDaysChange = onBaseDaysChange,
                mistingEnabled = mistingEnabled,
                onMistingChange = onMistingChange,
            )
        },
        confirmButton = {
            AddPlantConfirmButton(
                nickname = nickname,
                selectedSpecies = selectedSpecies,
                selectedRoom = selectedRoom,
                potMaterial = potMaterial,
                potSize = potSize,
                substrate = substrate,
                baseDays = baseDays,
                mistingEnabled = mistingEnabled,
                onSave = onSave,
            )
        },
        dismissButton = { AddPlantCancelButton(onDismiss = onDismiss) },
    )
}

private fun findSelectedSpecies(
    selectedSpeciesId: String?,
    speciesCatalog: List<PlantSpecies>,
    initialSpecies: PlantSpecies?,
): PlantSpecies? = selectedSpeciesId?.let { id ->
    speciesCatalog.firstOrNull { it.id == id } ?: initialSpecies?.takeIf { it.id == id }
}

@Composable
private fun AddPlantCancelButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_add_plant")) {
        Text(stringResource(R.string.action_cancel))
    }
}

@Composable
private fun AddPlantConfirmButton(
    nickname: String,
    selectedSpecies: PlantSpecies?,
    selectedRoom: RoomMicroclimate,
    potMaterial: PotMaterial,
    potSize: PotSize,
    substrate: SubstrateType,
    baseDays: Int,
    mistingEnabled: Boolean,
    onSave: (AddPlantRequest) -> Unit,
) {
    val defaultNickname = stringResource(R.string.add_plant_default_nickname)
    Button(
        onClick = {
            onSave(
                AddPlantRequest(
                    nickname = nickname.ifBlank { selectedSpecies?.commonName ?: defaultNickname },
                    species = selectedSpecies,
                    room = selectedRoom,
                    potMaterial = potMaterial,
                    potSize = potSize,
                    substrate = substrate,
                    baseWateringDays = baseDays,
                    mistingEnabled = mistingEnabled,
                ),
            )
        },
        modifier = Modifier.testTag("btn_save_plant"),
    ) {
        Text(stringResource(R.string.add_plant_save))
    }
}

@Composable
private fun AddPlantFormBody(
    nickname: String,
    onNicknameChange: (String) -> Unit,
    speciesCatalog: List<PlantSpecies>,
    selectedSpecies: PlantSpecies?,
    onSelectSpecies: (PlantSpecies) -> Unit,
    rooms: List<RoomMicroclimate>,
    selectedRoom: RoomMicroclimate,
    onSelectRoom: (RoomMicroclimate) -> Unit,
    potMaterial: PotMaterial,
    onSelectPotMaterial: (PotMaterial) -> Unit,
    potSize: PotSize,
    onSelectPotSize: (PotSize) -> Unit,
    baseDays: Int,
    onBaseDaysChange: (Int) -> Unit,
    mistingEnabled: Boolean,
    onMistingChange: (Boolean) -> Unit,
) {
    var speciesQuery by rememberSaveable { mutableStateOf("") }
    val filteredSpecies =
        remember(speciesCatalog, speciesQuery) {
            val q = speciesQuery.trim().lowercase()
            if (q.isEmpty()) {
                speciesCatalog.take(12)
            } else {
                speciesCatalog.filter {
                    it.commonName.lowercase().contains(q) || it.botanicalName.lowercase().contains(q)
                }.take(20)
            }
        }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = nickname,
            onValueChange = onNicknameChange,
            label = { Text(stringResource(R.string.add_plant_nickname_label)) },
            placeholder = { Text(stringResource(R.string.add_plant_nickname_placeholder)) },
            singleLine = true,
            modifier =
            Modifier
                .fillMaxWidth()
                .testTag("input_plant_nickname"),
        )
        if (speciesCatalog.isNotEmpty()) {
            OutlinedTextField(
                value = speciesQuery,
                onValueChange = { speciesQuery = it },
                label = { Text(stringResource(R.string.add_plant_species_filter_label)) },
                placeholder = { Text(stringResource(R.string.add_plant_species_filter_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_add_species_filter"),
            )
        }
        QuickSpeciesPickerRow(filteredSpecies, selectedSpecies, onSelectSpecies)
        RoomSelectorRow(rooms, selectedRoom, onSelectRoom)
        PotMaterialSelectorRow(potMaterial, onSelectPotMaterial)
        PotSizeSelectorRow(potSize, onSelectPotSize)
        WateringDaysRow(baseDays, onBaseDaysChange)
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = mistingEnabled,
                    role = Role.Switch,
                    onValueChange = onMistingChange,
                )
                .testTag("switch_misting_reminders"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.add_plant_misting_reminders),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Switch(checked = mistingEnabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun QuickSpeciesPickerRow(
    speciesCatalog: List<PlantSpecies>,
    selected: PlantSpecies?,
    onSelect: (PlantSpecies) -> Unit,
) {
    if (speciesCatalog.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.add_plant_species_preset_label),
            style = MaterialTheme.typography.labelMedium,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            speciesCatalog.forEach { sp ->
                FilterChip(
                    selected = selected?.id == sp.id,
                    onClick = { onSelect(sp) },
                    label = { Text(sp.commonName) },
                    modifier = Modifier.testTag("chip_add_species_${sp.id}"),
                )
            }
        }
    }
}

@Composable
private fun RoomSelectorRow(
    rooms: List<RoomMicroclimate>,
    selected: RoomMicroclimate,
    onSelect: (RoomMicroclimate) -> Unit,
) {
    if (rooms.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.add_plant_room_label), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            rooms.forEach { room ->
                val displayRoom = BotanicalTextLocalizer.roomName(room.id, room.name)
                FilterChip(
                    selected = selected.id == room.id,
                    onClick = { onSelect(room) },
                    label = { Text(displayRoom) },
                    modifier = Modifier.testTag("chip_add_room_${room.id}"),
                )
            }
        }
    }
}

@Composable
private fun PotMaterialSelectorRow(selected: PotMaterial, onSelect: (PotMaterial) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.add_plant_pot_material_label), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PotMaterial.entries.forEach { mat ->
                FilterChip(
                    selected = selected == mat,
                    onClick = { onSelect(mat) },
                    label = { Text(stringResource(mat.labelRes)) },
                    modifier = Modifier.testTag("chip_add_pot_material_${mat.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun PotSizeSelectorRow(selected: PotSize, onSelect: (PotSize) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.add_plant_pot_size_label), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PotSize.entries.forEach { size ->
                FilterChip(
                    selected = selected == size,
                    onClick = { onSelect(size) },
                    label = {
                        Text(
                            stringResource(
                                R.string.add_plant_pot_size_option_format,
                                stringResource(size.labelRes),
                                size.inchesLabel,
                            ),
                        )
                    },
                    modifier = Modifier.testTag("chip_add_pot_size_${size.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun WateringDaysRow(baseDays: Int, onChange: (Int) -> Unit) {
    val decreaseCd = stringResource(R.string.add_plant_cd_decrease_interval)
    val increaseCd = stringResource(R.string.add_plant_cd_increase_interval)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.add_plant_base_watering_interval),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { onChange(baseDays - 1) },
                modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = decreaseCd }
                    .testTag("btn_decrease_watering_days"),
            ) {
                Text("−")
            }
            Text(
                stringResource(R.string.add_plant_days_short_format, baseDays),
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(
                onClick = { onChange(baseDays + 1) },
                modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = increaseCd }
                    .testTag("btn_increase_watering_days"),
            ) {
                Text("+")
            }
        }
    }
}
