package io.appfactory.verdantpulse.ui.screens.lux

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.domain.model.PlantLightFit
import io.appfactory.verdantpulse.ui.components.BotanicalTextLocalizer
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.components.LuxMeterDial
import io.appfactory.verdantpulse.ui.viewmodel.LuxMeterUiState
import io.appfactory.verdantpulse.ui.viewmodel.OwnedPlantLightMatch
import java.util.Locale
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
                Text(stringResource(R.string.lux_title), style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = stringResource(R.string.lux_subtitle),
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
                Text(stringResource(R.string.lux_owned_spots_header), style = MaterialTheme.typography.titleLarge)
            }
            items(uiState.ownedMatches, key = { it.plant.id }) { match ->
                OwnedPlantLightMatchCard(match = match)
            }
        }
        if (uiState.matchingSpecies.isNotEmpty()) {
            item(key = "species_matches") {
                HerbariumCard {
                    Text(
                        stringResource(R.string.lux_thrives_here_format, stringResource(uiState.zone.labelRes)),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    uiState.matchingSpecies.forEach { sp ->
                        Text(
                            text =
                            stringResource(
                                R.string.lux_species_ideal_fc_format,
                                sp.commonName,
                                sp.idealFootCandles,
                            ),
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
        val safeMinLux = if (uiState.minLux.isFinite() && uiState.minLux >= 0f) uiState.minLux.roundToInt() else 0
        val safeMaxLux = if (uiState.maxLux.isFinite() && uiState.maxLux >= 0f) uiState.maxLux.roundToInt() else 0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.lux_min_format, safeMinLux),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.lux_range_format, uiState.zone.footCandleRangeLabel),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.lux_peak_format, safeMaxLux),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OwnedPlantLightMatchCard(match: OwnedPlantLightMatch) {
    val displayName = BotanicalTextLocalizer.plantNickname(match.plant.id, match.plant.nickname)
    HerbariumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(displayName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text =
                    stringResource(
                        R.string.lux_prefers_format,
                        stringResource(match.plant.idealLightZone.labelRes),
                    ),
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
        Text(stringResource(R.string.lux_controls_title), style = MaterialTheme.typography.titleMedium)
        uiState.feedbackMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("lux_feedback_message"),
            )
        }
        LuxPresetChipsRow(uiState = uiState, onSimulateLux = onSimulateLux)

        val safeCalibration =
            if (uiState.calibrationFactor.isFinite()) uiState.calibrationFactor.coerceIn(0.5f, 2.0f) else 1.0f
        val calText = String.format(Locale.getDefault(), "%.2f", safeCalibration)
        val calibrationSliderCd = stringResource(R.string.lux_cd_calibration_slider)
        Text(
            text = stringResource(R.string.lux_calibration_format, calText),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = safeCalibration,
            onValueChange = onCalibrationChange,
            valueRange = 0.5f..2.0f,
            modifier =
            Modifier
                .semantics { contentDescription = calibrationSliderCd }
                .testTag("slider_lux_calibration"),
        )

        LuxSaveToRoomRow(rooms = uiState.rooms, onSaveToRoom = onSaveToRoom)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LuxPresetChipsRow(uiState: LuxMeterUiState, onSimulateLux: (Float?) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = !uiState.isSimulated,
            onClick = { onSimulateLux(null) },
            label = { Text(stringResource(R.string.lux_preset_live), maxLines = 1) },
            modifier = Modifier.testTag("sim_lux_live"),
        )
        FilterChip(
            selected = uiState.isSimulated && uiState.simulatedPresetLux == 480f,
            onClick = { onSimulateLux(480f) },
            label = { Text(stringResource(R.string.lux_preset_low), maxLines = 1) },
            modifier = Modifier.testTag("sim_lux_low"),
        )
        FilterChip(
            selected = uiState.isSimulated && uiState.simulatedPresetLux == 1_950f,
            onClick = { onSimulateLux(1_950f) },
            label = { Text(stringResource(R.string.lux_preset_medium), maxLines = 1) },
            modifier = Modifier.testTag("sim_lux_medium"),
        )
        FilterChip(
            selected = uiState.isSimulated && uiState.simulatedPresetLux == 4_520f,
            onClick = { onSimulateLux(4_520f) },
            label = { Text(stringResource(R.string.lux_preset_bright), maxLines = 1) },
            modifier = Modifier.testTag("sim_lux_bright"),
        )
        FilterChip(
            selected = uiState.isSimulated && uiState.simulatedPresetLux == 11_840f,
            onClick = { onSimulateLux(11_840f) },
            label = { Text(stringResource(R.string.lux_preset_direct), maxLines = 1) },
            modifier = Modifier.testTag("sim_lux_direct"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LuxSaveToRoomRow(
    rooms: List<io.appfactory.verdantpulse.domain.model.RoomMicroclimate>,
    onSaveToRoom: (String, String) -> Unit,
) {
    if (rooms.isEmpty()) return
    Text(stringResource(R.string.lux_save_to_room_label), style = MaterialTheme.typography.labelMedium)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rooms.forEach { room ->
            val displayRoom = BotanicalTextLocalizer.roomName(room.id, room.name)
            AssistChip(
                onClick = { onSaveToRoom(room.id, displayRoom) },
                label = { Text(displayRoom) },
                modifier = Modifier.testTag("btn_save_lux_${room.id}"),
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
            text = stringResource(fit.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
