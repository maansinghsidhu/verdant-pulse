package io.appfactory.verdantpulse.ui.screens.studio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.export.ExportedArtifact
import io.appfactory.verdantpulse.data.repository.AddMilestoneRequest
import io.appfactory.verdantpulse.data.repository.CreatePropagationRequest
import io.appfactory.verdantpulse.data.repository.PropagationWithProgress
import io.appfactory.verdantpulse.data.repository.UpsertRoomRequest
import io.appfactory.verdantpulse.domain.engine.FertilizerAdviceKind
import io.appfactory.verdantpulse.domain.engine.FertilizerDilutionKind
import io.appfactory.verdantpulse.domain.engine.MicroclimateMatrixSummary
import io.appfactory.verdantpulse.domain.engine.PlantMicroclimateMatch
import io.appfactory.verdantpulse.domain.engine.PlantSitterCareSheet
import io.appfactory.verdantpulse.domain.engine.RepotAdviceKind
import io.appfactory.verdantpulse.domain.model.MicroclimateStatus
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.WindowDirection
import io.appfactory.verdantpulse.ui.components.BotanicalTextLocalizer
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.components.PropagationComparisonPlate
import io.appfactory.verdantpulse.ui.components.UrgencyPill
import io.appfactory.verdantpulse.ui.viewmodel.CareSheetDraft
import io.appfactory.verdantpulse.ui.viewmodel.PlantNutrientItem
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PropagationStudioPanel(
    propagations: List<PropagationWithProgress>,
    onCreateProject: (CreatePropagationRequest) -> Unit,
    onAddMilestone: (AddMilestoneRequest) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NewCuttingFormCard(onCreateProject = onCreateProject)
        propagations.forEach { item ->
            PropagationProjectCard(item = item, onAddMilestone = onAddMilestone)
        }
    }
}

@Composable
private fun NewCuttingFormCard(onCreateProject: (CreatePropagationRequest) -> Unit) {
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newSpecies by rememberSaveable { mutableStateOf("") }
    var selectedMedium by rememberSaveable { mutableStateOf(PropagationMedium.SPHAGNUM_MOSS) }
    val defaultTitle = stringResource(R.string.studio_prop_default_title)
    val defaultSpecies = stringResource(R.string.studio_prop_default_species)
    HerbariumCard {
        Text(stringResource(R.string.studio_prop_start_title), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = newTitle,
            onValueChange = { newTitle = it },
            label = { Text(stringResource(R.string.studio_prop_label_hint)) },
            placeholder = { Text(stringResource(R.string.studio_prop_label_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_prop_title"),
        )
        OutlinedTextField(
            value = newSpecies,
            onValueChange = { newSpecies = it },
            label = { Text(stringResource(R.string.studio_prop_species_hint)) },
            placeholder = { Text(stringResource(R.string.studio_prop_species_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_prop_species"),
        )
        Text(stringResource(R.string.studio_prop_medium_label), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PropagationMedium.entries.forEach { medium ->
                FilterChip(
                    selected = selectedMedium == medium,
                    onClick = { selectedMedium = medium },
                    label = { Text(stringResource(medium.labelRes), maxLines = 1) },
                    modifier = Modifier.testTag("chip_prop_medium_${medium.name.lowercase()}"),
                )
            }
        }
        Button(
            onClick = {
                onCreateProject(
                    CreatePropagationRequest(
                        title = newTitle.ifBlank { defaultTitle },
                        speciesName = newSpecies.ifBlank { defaultSpecies },
                        medium = selectedMedium,
                    ),
                )
                newTitle = ""
                newSpecies = ""
            },
            modifier = Modifier.testTag("btn_create_propagation"),
        ) {
            Text(stringResource(R.string.studio_prop_log_new_btn))
        }
    }
}

@Composable
private fun PropagationProjectCard(item: PropagationWithProgress, onAddMilestone: (AddMilestoneRequest) -> Unit) {
    val progress = item.progress
    HerbariumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(item.project.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text =
                    stringResource(
                        R.string.studio_prop_meta_format,
                        item.project.speciesName,
                        stringResource(item.project.medium.labelRes),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.studio_prop_root_mm_format, progress.latestRootLengthMm),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { progress.stageProgressFraction },
            modifier = Modifier.fillMaxWidth(),
        )
        val velocityStr = String.format(Locale.getDefault(), "%.1f", progress.rootingVelocityMmPerDay)
        Text(
            text =
            stringResource(
                R.string.studio_prop_progress_format,
                progress.daysElapsed,
                stringResource(item.project.currentStage.labelRes),
                velocityStr,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val base = progress.comparisonBaseline
        val latest = progress.comparisonLatest
        if (progress.canCompareSideBySide && base != null && latest != null) {
            PropagationComparisonPlate(baseline = base, latest = latest)
        }
        val nextStage = nextPropagationStage(item.project.currentStage)
        val nextStageLabel = stringResource(nextStage.labelRes)
        val milestoneCaption = stringResource(R.string.studio_prop_milestone_caption, nextStageLabel)
        OutlinedButton(
            onClick = {
                onAddMilestone(
                    AddMilestoneRequest(
                        projectId = item.project.id,
                        stage = nextStage,
                        rootLengthMm = progress.latestRootLengthMm + 12,
                        leafCount = (latest?.leafCount ?: 1) + 1,
                        caption = milestoneCaption,
                    ),
                )
            },
            modifier = Modifier.testTag("btn_advance_prop_${item.project.id}"),
        ) {
            Text(stringResource(R.string.studio_prop_advance_btn_format, nextStageLabel))
        }
    }
}

private fun nextPropagationStage(current: PropagationStage): PropagationStage {
    val entries = PropagationStage.entries
    val nextIdx = (current.ordinal + 1).coerceAtMost(entries.lastIndex)
    return entries[nextIdx]
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NpkAndRepotPanel(
    season: Season,
    items: List<PlantNutrientItem>,
    onMarkFertilized: (String, String) -> Unit,
    onMarkRepotted: (String, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
            Text(
                stringResource(R.string.studio_npk_title_format, stringResource(season.labelRes)),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text =
                stringResource(
                    if (season.isDormantPeriod) {
                        R.string.studio_npk_dormancy_active
                    } else {
                        R.string.studio_npk_growing_active
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (items.isEmpty()) {
            HerbariumCard {
                Text(stringResource(R.string.studio_npk_empty_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.studio_npk_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items.forEach { item ->
            NpkAndRepotItemCard(
                item = item,
                onMarkFertilized = onMarkFertilized,
                onMarkRepotted = onMarkRepotted,
            )
        }
    }
}

@Composable
private fun localizedDilutionText(plan: io.appfactory.verdantpulse.domain.engine.FertilizerPlan): String {
    val seasonLabel = stringResource(plan.season.labelRes)
    return when (plan.dilutionKind) {
        FertilizerDilutionKind.PAUSED_DORMANT -> stringResource(R.string.studio_npk_paused_dilution, seasonLabel)
        FertilizerDilutionKind.SUMMER_STANDARD ->
            stringResource(R.string.studio_npk_dilution_summer, plan.npkRatioHint)
        FertilizerDilutionKind.SPRING_HALF -> stringResource(R.string.studio_npk_dilution_spring, plan.npkRatioHint)
        FertilizerDilutionKind.AUTUMN_TAPER -> stringResource(R.string.studio_npk_dilution_autumn)
        FertilizerDilutionKind.WINTER_GROW_LIGHT -> stringResource(R.string.studio_npk_dilution_winter)
    }
}

@Composable
private fun localizedFertilizerAdviceText(
    plan: io.appfactory.verdantpulse.domain.engine.FertilizerPlan,
    dilutionText: String,
): String = when (plan.adviceKind) {
    FertilizerAdviceKind.PAUSED_DORMANT -> stringResource(R.string.studio_npk_paused_advice)
    FertilizerAdviceKind.OVERDUE_DAMP_SOIL -> stringResource(R.string.studio_npk_advice_overdue)
    FertilizerAdviceKind.DUE_TODAY_SOAK ->
        stringResource(R.string.studio_npk_advice_due_today, dilutionText.lowercase())
    FertilizerAdviceKind.UPCOMING_DAYS ->
        stringResource(R.string.studio_npk_advice_upcoming, plan.daysUntilDue ?: 0L)
}

@Composable
private fun localizedRepotAdviceText(plan: io.appfactory.verdantpulse.domain.engine.RepotPlan): String =
    when (plan.adviceKind) {
        RepotAdviceKind.REPOT_DUE ->
            stringResource(R.string.studio_repot_advice_due, stringResource(plan.substrate.labelRes))
        RepotAdviceKind.CHECK_ROOTS -> stringResource(R.string.studio_repot_advice_check)
        RepotAdviceKind.HEALTHY ->
            stringResource(R.string.studio_repot_advice_healthy, plan.monthsSinceRepot, plan.recommendedRepotMonths)
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NpkAndRepotItemCard(
    item: PlantNutrientItem,
    onMarkFertilized: (String, String) -> Unit,
    onMarkRepotted: (String, String) -> Unit,
) {
    val displayName = BotanicalTextLocalizer.plantNickname(item.plant.id, item.plant.nickname)
    val localizedDilution = localizedDilutionText(item.fertilizerPlan)
    val localizedFertilizerAdvice = localizedFertilizerAdviceText(item.fertilizerPlan, localizedDilution)
    val localizedRepotAdvice = localizedRepotAdviceText(item.repotPlan)

    HerbariumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            UrgencyPill(
                urgency = item.fertilizerPlan.urgency,
                daysUntilDue = item.fertilizerPlan.daysUntilDue ?: 0L,
            )
        }
        Text(
            text = stringResource(R.string.studio_npk_ratio_format, localizedDilution),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = localizedFertilizerAdvice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text =
            stringResource(
                R.string.studio_repot_advice_format,
                stringResource(item.repotPlan.status.labelRes),
                localizedRepotAdvice,
            ),
            style = MaterialTheme.typography.bodySmall,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Button(
                onClick = { onMarkFertilized(item.plant.id, displayName) },
                enabled = !item.fertilizerPlan.isPausedForDormancy,
                modifier = Modifier.testTag("btn_mark_fed_${item.plant.id}"),
            ) {
                Text(stringResource(R.string.studio_mark_fed), maxLines = 1)
            }
            OutlinedButton(
                onClick = { onMarkRepotted(item.plant.id, displayName) },
                modifier = Modifier.testTag("btn_mark_repotted_${item.plant.id}"),
            ) {
                Text(stringResource(R.string.studio_mark_repotted), maxLines = 1)
            }
        }
    }
}

@Composable
fun MicroclimateMatrixPanel(
    summary: MicroclimateMatrixSummary,
    rooms: List<RoomMicroclimate>,
    onRelocatePlant: (String, RoomMicroclimate) -> Unit,
    onUpsertRoom: (UpsertRoomRequest) -> Unit,
) {
    val roomById = remember(rooms) { rooms.associateBy { it.id } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HerbariumCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Text(
                text = stringResource(R.string.studio_matrix_harmony_format, summary.overallHarmonyPercent),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("matrix_harmony_score"),
            )
            Text(
                text =
                stringResource(
                    R.string.studio_matrix_counts_format,
                    summary.optimalCount,
                    summary.borderlineCount,
                    summary.mismatchCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        if (summary.plantMatches.isEmpty()) {
            HerbariumCard {
                Text(stringResource(R.string.studio_matrix_empty_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.studio_matrix_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        summary.plantMatches.forEach { match ->
            MicroclimateMatchCard(
                match = match,
                suggestedRoom = match.suggestedRoomId?.let { roomById[it] },
                onRelocatePlant = onRelocatePlant,
            )
        }
        RoomsSummaryCard(rooms = rooms, onUpsertRoom = onUpsertRoom)
    }
}

@Composable
private fun localizedMicroclimateNote(
    match: PlantMicroclimateMatch,
    displayRoomName: String,
    suggestedRoom: RoomMicroclimate?,
    displaySuggestedRoomName: String?,
): String = when {
    match.isUnmeasuredRoom -> stringResource(R.string.studio_matrix_note_unmeasured)
    match.status == MicroclimateStatus.OPTIMAL ->
        stringResource(
            R.string.studio_matrix_note_optimal,
            displayRoomName,
            match.roomFootCandles,
            match.roomHumidityPercent,
        )
    match.status == MicroclimateStatus.BORDERLINE ->
        stringResource(R.string.studio_matrix_note_borderline)
    else -> {
        val problem =
            when (match.status) {
                MicroclimateStatus.MISMATCH_TOO_DARK ->
                    stringResource(R.string.studio_matrix_problem_dark, match.roomFootCandles)
                MicroclimateStatus.MISMATCH_TOO_BRIGHT ->
                    stringResource(R.string.studio_matrix_problem_bright, match.roomFootCandles)
                else ->
                    stringResource(
                        R.string.studio_matrix_problem_humidity,
                        match.roomHumidityPercent,
                        match.plantIdealHumidityMin,
                    )
            }
        if (suggestedRoom != null && displaySuggestedRoomName != null) {
            val safeSuggestedFc =
                if (suggestedRoom.measuredFootCandles.isFinite() && suggestedRoom.measuredFootCandles >= 0f) {
                    suggestedRoom.measuredFootCandles.roundToInt()
                } else {
                    0
                }
            stringResource(
                R.string.studio_matrix_move_hint,
                problem,
                displaySuggestedRoomName,
                safeSuggestedFc,
            )
        } else {
            stringResource(R.string.studio_matrix_adjust_hint, problem)
        }
    }
}

@Composable
private fun MicroclimateMatchCard(
    match: PlantMicroclimateMatch,
    suggestedRoom: RoomMicroclimate?,
    onRelocatePlant: (String, RoomMicroclimate) -> Unit,
) {
    val displayPlantName = BotanicalTextLocalizer.plantNickname(match.plantId, match.plantName)
    val displayRoomName = BotanicalTextLocalizer.roomName(match.roomId, match.roomName)
    val displaySuggestedRoomName =
        suggestedRoom?.let { BotanicalTextLocalizer.roomName(it.id, it.name) }
    val localizedNote =
        localizedMicroclimateNote(
            match = match,
            displayRoomName = displayRoomName,
            suggestedRoom = suggestedRoom,
            displaySuggestedRoomName = displaySuggestedRoomName,
        )

    HerbariumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = displayPlantName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = stringResource(match.status.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Text(
            text = localizedNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (suggestedRoom != null && displaySuggestedRoomName != null) {
            OutlinedButton(
                onClick = { onRelocatePlant(match.plantId, suggestedRoom.copy(name = displaySuggestedRoomName)) },
                modifier = Modifier.testTag("btn_relocate_${match.plantId}"),
            ) {
                Text(
                    stringResource(R.string.studio_matrix_move_to_format, displaySuggestedRoomName),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RoomsSummaryCard(rooms: List<RoomMicroclimate>, onUpsertRoom: (UpsertRoomRequest) -> Unit) {
    var newRoomName by rememberSaveable { mutableStateOf("") }
    var selectedDirection by rememberSaveable { mutableStateOf(WindowDirection.EAST) }
    HerbariumCard {
        Text(
            stringResource(R.string.studio_rooms_count_format, rooms.size),
            style = MaterialTheme.typography.titleMedium,
        )
        rooms.forEach { room ->
            val safeFc =
                if (room.measuredFootCandles.isFinite() && room.measuredFootCandles >= 0f) {
                    room.measuredFootCandles.roundToInt()
                } else {
                    0
                }
            val displayRoom = BotanicalTextLocalizer.roomName(room.id, room.name)
            Text(
                text =
                stringResource(
                    R.string.studio_room_line_format,
                    displayRoom,
                    safeFc,
                    room.humidityPercent,
                    stringResource(room.windowDirection.labelRes),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        OutlinedTextField(
            value = newRoomName,
            onValueChange = { newRoomName = it },
            label = { Text(stringResource(R.string.studio_room_add_label)) },
            placeholder = { Text(stringResource(R.string.studio_room_add_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_new_room_name"),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WindowDirection.entries.forEach { dir ->
                FilterChip(
                    selected = selectedDirection == dir,
                    onClick = { selectedDirection = dir },
                    label = { Text(stringResource(dir.labelRes), maxLines = 1) },
                    modifier = Modifier.testTag("chip_window_dir_${dir.name.lowercase()}"),
                )
            }
        }
        OutlinedButton(
            onClick = {
                if (newRoomName.isNotBlank()) {
                    onUpsertRoom(
                        UpsertRoomRequest(
                            name = newRoomName,
                            windowDirection = selectedDirection,
                            measuredLux = 3_200f,
                            humidityPercent = 52,
                        ),
                    )
                    newRoomName = ""
                }
            },
            enabled = newRoomName.isNotBlank(),
            modifier = Modifier.testTag("btn_add_room"),
        ) {
            Text(stringResource(R.string.studio_room_add_btn))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CareSheetStudioPanel(
    draft: CareSheetDraft,
    preview: PlantSitterCareSheet?,
    lastArtifact: ExportedArtifact?,
    onUpdateDraft: (CareSheetDraft) -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HerbariumCard {
            Text(stringResource(R.string.studio_caresheet_title), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onUpdateDraft(draft.copy(title = it)) },
                label = { Text(stringResource(R.string.studio_caresheet_guide_title_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_sitter_title"),
            )
            OutlinedTextField(
                value = draft.dateRange,
                onValueChange = { onUpdateDraft(draft.copy(dateRange = it)) },
                label = { Text(stringResource(R.string.studio_caresheet_travel_dates_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_sitter_dates"),
            )
            OutlinedTextField(
                value = draft.ownerNote,
                onValueChange = { onUpdateDraft(draft.copy(ownerNote = it)) },
                label = { Text(stringResource(R.string.studio_caresheet_instructions_label)) },
                modifier = Modifier.fillMaxWidth().testTag("input_sitter_notes"),
            )
            CareSheetActionsRow(
                draftTitle = draft.title,
                lastArtifact = lastArtifact,
                onExportPdf = onExportPdf,
                onExportPng = onExportPng,
            )
            lastArtifact?.summary?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("care_sheet_export_status"),
                )
            }
        }
        if (preview != null) {
            HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Text(
                    stringResource(R.string.studio_caresheet_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = preview.toMarkdown(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("care_sheet_markdown_preview"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CareSheetActionsRow(
    draftTitle: String,
    lastArtifact: ExportedArtifact?,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
) {
    val context = LocalContext.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Button(
            onClick = onExportPdf,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_pdf"),
        ) {
            Text(
                stringResource(R.string.studio_caresheet_export_pdf),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onExportPng,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_png"),
        ) {
            Text(
                stringResource(R.string.studio_caresheet_export_png),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (lastArtifact != null) {
            OutlinedButton(
                onClick = { ExternalIntentHelper.shareArtifact(context, lastArtifact, draftTitle) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_share_caresheet"),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.action_share),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
