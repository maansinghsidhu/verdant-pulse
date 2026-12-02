package io.appfactory.verdantpulse.ui.screens.lux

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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.domain.model.PlantLightFit
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.components.LuxMeterDial
import io.appfactory.verdantpulse.ui.viewmodel.LuxMeterUiState
import io.appfactory.verdantpulse.ui.viewmodel.OwnedPlantLightMatch
import kotlin.math.roundToInt

@Composable
fun LuxMeterScreen(
    uiState: LuxMeterUiState,
    onSimulateLux: (Float?) -> Unit,
    onCalibrationChange: (Float) -> Unit,
    onSaveToRoom: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ambient Light Meter", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Offline TYPE_LIGHT sensor · Foot-candle botanical zone classifier",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "dial") { LuxDialSummaryCard(uiState = uiState) }
        item(key = "controls") {
            LuxControlCard(
                uiState = uiState,
                onSimulateLux = onSimulateLux,
                onCalibrationChange = onCalibrationChange,
                onSaveToRoom = onSaveToRoom,
            )
        }
        if (uiState.ownedMatches.isNotEmpty()) {
            item(key = "owned_header") {
                Text("Your Plants in This Spot", style = MaterialTheme.typography.titleLarge)
            }
            items(uiState.ownedMatches, key = { it.plant.id }) { match ->
                OwnedPlantLightMatchCard(match = match)
            }
        }
        if (uiState.matchingSpecies.isNotEmpty()) {
            item(key = "species_matches") {
                HerbariumCard {
                    Text("Thrives Here (${uiState.zone.label})", style = MaterialTheme.typography.titleLarge)
                    uiState.matchingSpecies.forEach { sp ->
                        Text(
                            text = "• ${sp.commonName} (${sp.idealFootCandles} fc ideal)",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LuxDialSummaryCard(uiState: LuxMeterUiState) {
    HerbariumCard {
        LuxMeterDial(
            footCandles = uiState.footCandles,
            lux = uiState.lux,
            zone = uiState.zone,
            isSimulated = uiState.isSimulated,
            preferredUnit = uiState.preferredLightUnit,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Text(
                text = "Min ${uiState.minLux.roundToInt()} lx",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Range ${uiState.zone.footCandleRangeLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Peak ${uiState.maxLux.roundToInt()} lx",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OwnedPlantLightMatchCard(match: OwnedPlantLightMatch) {
    HerbariumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(match.plant.nickname, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Prefers ${match.plant.idealLightZone.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FitBadge(fit = match.fit)
        }
    }
}

@Composable
private fun LuxControlCard(
    uiState: LuxMeterUiState,
    onSimulateLux: (Float?) -> Unit,
    onCalibrationChange: (Float) -> Unit,
    onSaveToRoom: (String, String) -> Unit,
) {
    HerbariumCard {
        Text("Sensor Mode & Test Presets", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !uiState.isSimulated,
                onClick = { onSimulateLux(null) },
                label = { Text("Live", maxLines = 1) },
                modifier = Modifier.testTag("sim_lux_live"),
            )
            FilterChip(
                selected = uiState.isSimulated && uiState.simulatedPresetLux == 480f,
                onClick = { onSimulateLux(480f) },
                label = { Text("Low (45 fc)", maxLines = 1) },
                modifier = Modifier.testTag("sim_lux_low"),
            )
            FilterChip(
                selected = uiState.isSimulated && uiState.simulatedPresetLux == 1_950f,
                onClick = { onSimulateLux(1_950f) },
                label = { Text("Medium (180 fc)", maxLines = 1) },
                modifier = Modifier.testTag("sim_lux_medium"),
            )
            FilterChip(
                selected = uiState.isSimulated && uiState.simulatedPresetLux == 4_520f,
                onClick = { onSimulateLux(4_520f) },
                label = { Text("Bright (420 fc)", maxLines = 1) },
                modifier = Modifier.testTag("sim_lux_bright"),
            )
            FilterChip(
                selected = uiState.isSimulated && uiState.simulatedPresetLux == 11_840f,
                onClick = { onSimulateLux(11_840f) },
                label = { Text("Direct (1100 fc)", maxLines = 1) },
                modifier = Modifier.testTag("sim_lux_direct"),
            )
        }

        Text(
            text = "Sensor Calibration: ${"%.2f".format(uiState.calibrationFactor)}x",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = uiState.calibrationFactor,
            onValueChange = onCalibrationChange,
            valueRange = 0.5f..2.0f,
        )

        if (uiState.rooms.isNotEmpty()) {
            Text("Save Reading to Room Microclimate", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.rooms.forEach { room ->
                    AssistChip(
                        onClick = { onSaveToRoom(room.id, room.name) },
                        label = { Text(room.name) },
                        modifier = Modifier.testTag("btn_save_lux_${room.id}"),
                    )
                }
            }
        }

        uiState.feedbackMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun FitBadge(fit: PlantLightFit) {
    val (bg, fg) =
        when (fit) {
            PlantLightFit.IDEAL ->
                MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            PlantLightFit.ACCEPTABLE ->
                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
            PlantLightFit.TOO_DARK, PlantLightFit.TOO_BRIGHT ->
                MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        }
    Surface(color = bg, shape = MaterialTheme.shapes.small) {
        Text(
            text = fit.label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
