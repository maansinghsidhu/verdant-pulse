package io.appfactory.verdantpulse.ui.screens.studio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.data.export.ExportedArtifact
import io.appfactory.verdantpulse.data.repository.AddMilestoneRequest
import io.appfactory.verdantpulse.data.repository.CreatePropagationRequest
import io.appfactory.verdantpulse.data.repository.PropagationWithProgress
import io.appfactory.verdantpulse.data.repository.UpsertRoomRequest
import io.appfactory.verdantpulse.domain.engine.MicroclimateMatrixSummary
import io.appfactory.verdantpulse.domain.engine.PlantMicroclimateMatch
import io.appfactory.verdantpulse.domain.engine.PlantSitterCareSheet
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.WindowDirection
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.components.PropagationComparisonPlate
import io.appfactory.verdantpulse.ui.components.UrgencyPill
import io.appfactory.verdantpulse.ui.viewmodel.CareSheetDraft
import io.appfactory.verdantpulse.ui.viewmodel.PlantNutrientItem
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
    HerbariumCard {
        Text("Start New Cutting", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = newTitle,
            onValueChange = { newTitle = it },
            label = { Text("Cutting label") },
            placeholder = { Text("e.g. Pothos Vine Node #3") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = newSpecies,
            onValueChange = { newSpecies = it },
            label = { Text("Species") },
            placeholder = { Text("e.g. Epipremnum aureum") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                onCreateProject(
                    CreatePropagationRequest(
                        title = newTitle.ifBlank { "Greenhouse Cutting" },
                        speciesName = newSpecies.ifBlank { "Houseplant Node" },
                        medium = PropagationMedium.SPHAGNUM_MOSS,
                    ),
                )
                newTitle = ""
                newSpecies = ""
            },
            modifier = Modifier.testTag("btn_create_propagation"),
        ) {
            Text("Log New Cutting")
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
            Column(modifier = Modifier.weight(1f)) {
                Text(item.project.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${item.project.speciesName} · ${item.project.medium.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${progress.latestRootLengthMm} mm",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { progress.stageProgressFraction },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text =
            "Day ${progress.daysElapsed} · ${item.project.currentStage.label} · " +
                "${"%.1f".format(progress.rootingVelocityMmPerDay)} mm/day",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val base = progress.comparisonBaseline
        val latest = progress.comparisonLatest
        if (progress.canCompareSideBySide && base != null && latest != null) {
            PropagationComparisonPlate(baseline = base, latest = latest)
        }
        val nextStage = nextPropagationStage(item.project.currentStage)
        OutlinedButton(
            onClick = {
                onAddMilestone(
                    AddMilestoneRequest(
                        projectId = item.project.id,
                        stage = nextStage,
                        rootLengthMm = progress.latestRootLengthMm + 12,
                        leafCount = (latest?.leafCount ?: 1) + 1,
                        caption = "Advanced to ${nextStage.label}",
                    ),
                )
            },
            modifier = Modifier.testTag("btn_advance_prop_${item.project.id}"),
        ) {
            Text("+ Log ${nextStage.label} (+12 mm)")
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
            Text("NPK & Repotting Planner · ${season.label}", style = MaterialTheme.typography.titleLarge)
            Text(
                text =
                if (season.isDormantPeriod) {
                    "Winter dormancy auto-pause active for sensitive species."
                } else {
                    "Active growing season: balanced feeding & spring root-bound checks."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (items.isEmpty()) {
            HerbariumCard {
                Text("No plants in conservatory yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Add a houseplant on the Care tab to generate NPK feeding and repotting schedules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items.forEach { item ->
            HerbariumCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.plant.nickname,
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
                    text = "NPK: ${item.fertilizerPlan.recommendedDilution}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = item.fertilizerPlan.advice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Repot (${item.repotPlan.status.label}): ${item.repotPlan.substrateAdvice}",
                    style = MaterialTheme.typography.bodySmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Button(
                        onClick = { onMarkFertilized(item.plant.id, item.plant.nickname) },
                        enabled = !item.fertilizerPlan.isPausedForDormancy,
                    ) {
                        Text("Mark Fed", maxLines = 1)
                    }
                    OutlinedButton(onClick = { onMarkRepotted(item.plant.id, item.plant.nickname) }) {
                        Text("Mark Repotted", maxLines = 1)
                    }
                }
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
                text = "Conservatory Harmony: ${summary.overallHarmonyPercent}%",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("matrix_harmony_score"),
            )
            Text(
                text =
                "${summary.optimalCount} optimal · ${summary.borderlineCount} borderline · " +
                    "${summary.mismatchCount} mismatched",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        if (summary.plantMatches.isEmpty()) {
            HerbariumCard {
                Text("No plants to evaluate yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Add plants and save room lux measurements to spot light & humidity mismatches.",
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
private fun MicroclimateMatchCard(
    match: PlantMicroclimateMatch,
    suggestedRoom: RoomMicroclimate?,
    onRelocatePlant: (String, RoomMicroclimate) -> Unit,
) {
    HerbariumCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = match.plantName,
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
                    text = match.status.label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Text(
            text = match.summaryNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (suggestedRoom != null) {
            OutlinedButton(
                onClick = { onRelocatePlant(match.plantId, suggestedRoom) },
                modifier = Modifier.testTag("btn_relocate_${match.plantId}"),
            ) {
                Text("Move to ${suggestedRoom.name}")
            }
        }
    }
}

@Composable
private fun RoomsSummaryCard(rooms: List<RoomMicroclimate>, onUpsertRoom: (UpsertRoomRequest) -> Unit) {
    var newRoomName by rememberSaveable { mutableStateOf("") }
    var selectedDirection by rememberSaveable { mutableStateOf(WindowDirection.EAST) }
    HerbariumCard {
        Text("Rooms (${rooms.size})", style = MaterialTheme.typography.titleMedium)
        rooms.forEach { room ->
            Text(
                text =
                "• ${room.name}: ${room.measuredFootCandles.roundToInt()} fc · " +
                    "${room.humidityPercent}% RH (${room.windowDirection.label})",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        OutlinedTextField(
            value = newRoomName,
            onValueChange = { newRoomName = it },
            label = { Text("Add room name") },
            placeholder = { Text("e.g. Sunlit Kitchen Sill") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WindowDirection.entries.forEach { dir ->
                FilterChip(
                    selected = selectedDirection == dir,
                    onClick = { selectedDirection = dir },
                    label = { Text(dir.label, maxLines = 1) },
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
        ) {
            Text("Add Measured Room")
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
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HerbariumCard {
            Text("Plant-Sitter Care Sheet Studio", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onUpdateDraft(draft.copy(title = it)) },
                label = { Text("Guide Title") },
                singleLine = true,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("input_sitter_title"),
            )
            OutlinedTextField(
                value = draft.dateRange,
                onValueChange = { onUpdateDraft(draft.copy(dateRange = it)) },
                label = { Text("Travel Dates") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.ownerNote,
                onValueChange = { onUpdateDraft(draft.copy(ownerNote = it)) },
                label = { Text("Sitter Instructions") },
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(onClick = onExportPdf, modifier = Modifier.testTag("btn_export_pdf")) {
                    Text("Generate PDF", maxLines = 1)
                }
                OutlinedButton(onClick = onExportPng, modifier = Modifier.testTag("btn_export_png")) {
                    Text("Generate PNG Card", maxLines = 1)
                }
                if (lastArtifact != null) {
                    OutlinedButton(
                        onClick = {
                            ExternalIntentHelper.shareArtifact(context, lastArtifact, draft.title)
                        },
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", maxLines = 1)
                    }
                }
            }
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
                Text("Live Printable Preview", style = MaterialTheme.typography.titleMedium)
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
