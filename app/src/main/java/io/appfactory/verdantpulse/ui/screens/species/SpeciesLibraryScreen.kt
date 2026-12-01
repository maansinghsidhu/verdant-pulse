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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.ui.components.HerbariumCard

@Composable
fun SpeciesLibraryScreen(
    allSpecies: List<PlantSpecies>,
    onAddFromSpecies: (PlantSpecies) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var petSafeOnly by remember { mutableStateOf(false) }
    var selectedZone by remember { mutableStateOf<LightZone?>(null) }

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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Herbarium Library",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "${filtered.size} of ${allSpecies.size} offline houseplant care cards",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("species_count_label"),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Monstera, Calathea, Hoya...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("input_species_search"),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = petSafeOnly,
                        onClick = { petSafeOnly = !petSafeOnly },
                        label = { Text("Pet-Safe") },
                        modifier = Modifier.testTag("chip_pet_safe"),
                    )
                    LightZone.entries.forEach { zone ->
                        FilterChip(
                            selected = selectedZone == zone,
                            onClick = { selectedZone = if (selectedZone == zone) null else zone },
                            label = { Text(zone.label) },
                        )
                    }
                }
            }
        }

        items(items = filtered, key = { it.id }) { species ->
            SpeciesCard(species = species, onAdd = { onAddFromSpecies(species) })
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
            Column(modifier = Modifier.weight(1f)) {
                Text(species.commonName, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${species.botanicalName} · ${species.family}",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(
                onClick = onAdd,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("btn_add_species_${species.id}"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Add", modifier = Modifier.padding(start = 4.dp))
            }
        }
        Text(
            text =
            "${species.idealLightZone.label} (${species.minFootCandles}–${species.maxFootCandles} fc) · " +
                "Water ~${species.baseWateringDays}d · ${species.idealHumidityMin}–${species.idealHumidityMax}% RH",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Soil: ${species.soilDrynessRule} · ${species.toxicityNote}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = species.careNotes,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
