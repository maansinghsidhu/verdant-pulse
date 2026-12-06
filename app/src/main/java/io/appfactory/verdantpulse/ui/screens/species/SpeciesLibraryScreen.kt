package io.appfactory.verdantpulse.ui.screens.species

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.ui.components.HerbariumCard

@Composable
fun SpeciesLibraryScreen(
    allSpecies: List<PlantSpecies>,
    onAddFromSpecies: (PlantSpecies) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var petSafeOnly by rememberSaveable { mutableStateOf(false) }
    var selectedZoneName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedZone = selectedZoneName?.let { name -> runCatching { LightZone.valueOf(name) }.getOrNull() }

    val filtered =
        remember(allSpecies, query, petSafeOnly, selectedZone) {
            val q = query.trim().lowercase()
            allSpecies.filter { sp ->
                val matchesQ =
                    q.isEmpty() ||
                        sp.commonName.lowercase().contains(q) ||
                        sp.botanicalName.lowercase().contains(q) ||
                        sp.family.lowercase().contains(q)
                val matchesPet = !petSafeOnly || sp.petSafe
                val matchesZone =
                    selectedZone == null ||
                        sp.idealLightZone == selectedZone ||
                        selectedZone in sp.acceptedLightZones
                matchesQ && matchesPet && matchesZone
            }
        }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            SpeciesFilterHeader(
                filteredCount = filtered.size,
                totalCount = allSpecies.size,
                query = query,
                onQueryChange = { query = it },
                petSafeOnly = petSafeOnly,
                onTogglePetSafe = { petSafeOnly = !petSafeOnly },
                selectedZone = selectedZone,
                onSelectZone = { zone ->
                    selectedZoneName = if (selectedZone == zone) null else zone.name
                },
            )
        }

        if (filtered.isEmpty()) {
            item(key = "empty_species") {
                SpeciesEmptyFilterCard(
                    totalCount = allSpecies.size,
                    onClear = {
                        query = ""
                        petSafeOnly = false
                        selectedZoneName = null
                    },
                )
            }
        } else {
            items(items = filtered, key = { it.id }) { species ->
                SpeciesCard(species = species, onAdd = { onAddFromSpecies(species) })
            }
        }
    }
}

@Composable
private fun SpeciesFilterHeader(
    filteredCount: Int,
    totalCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    petSafeOnly: Boolean,
    onTogglePetSafe: () -> Unit,
    selectedZone: LightZone?,
    onSelectZone: (LightZone) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(R.string.species_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = stringResource(R.string.species_count_format, filteredCount, totalCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("species_count_label"),
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.species_search_placeholder)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_species_search"),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = petSafeOnly,
                onClick = onTogglePetSafe,
                label = { Text(stringResource(R.string.species_filter_pet_safe)) },
                modifier = Modifier.testTag("chip_pet_safe"),
            )
            LightZone.entries.forEach { zone ->
                FilterChip(
                    selected = selectedZone == zone,
                    onClick = { onSelectZone(zone) },
                    label = { Text(stringResource(zone.labelRes), maxLines = 1) },
                    modifier = Modifier.testTag("chip_light_zone_${zone.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun SpeciesEmptyFilterCard(totalCount: Int, onClear: () -> Unit) {
    HerbariumCard {
        Text(stringResource(R.string.species_empty_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.species_empty_body, totalCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onClear, modifier = Modifier.testTag("btn_clear_species_filters")) {
            Text(stringResource(R.string.species_clear_filters))
        }
    }
}

@Composable
private fun SpeciesCard(species: PlantSpecies, onAdd: () -> Unit) {
    HerbariumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = species.commonName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${species.botanicalName} · ${species.family}",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalButton(
                onClick = onAdd,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("btn_add_species_${species.id}"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text(stringResource(R.string.action_add), modifier = Modifier.padding(start = 4.dp))
            }
        }
        Text(
            text =
            stringResource(
                R.string.species_meta_format,
                stringResource(species.idealLightZone.labelRes),
                species.minFootCandles,
                species.maxFootCandles,
                species.baseWateringDays,
                species.idealHumidityMin,
                species.idealHumidityMax,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text =
            stringResource(
                R.string.species_soil_toxicity_format,
                species.soilDrynessRule,
                species.toxicityNote,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = species.careNotes,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
