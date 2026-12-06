package io.appfactory.verdantpulse.ui.screens.studio

import androidx.annotation.StringRes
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.repository.AddMilestoneRequest
import io.appfactory.verdantpulse.data.repository.CreatePropagationRequest
import io.appfactory.verdantpulse.data.repository.UpsertRoomRequest
import io.appfactory.verdantpulse.domain.engine.ProFeature
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.ui.components.HerbariumCard
import io.appfactory.verdantpulse.ui.viewmodel.CareSheetDraft
import io.appfactory.verdantpulse.ui.viewmodel.ProStudioUiState

private enum class StudioSection(@StringRes val labelRes: Int, val tag: String) {
    PROPAGATION(R.string.studio_tab_propagation, "studio_tab_propagation"),
    NPK_REPOT(R.string.studio_tab_npk, "studio_tab_npk"),
    MATRIX(R.string.studio_tab_matrix, "studio_tab_matrix"),
    CARE_SHEET(R.string.studio_tab_caresheet, "studio_tab_caresheet"),
}

@Composable
fun ProStudioScreen(
    uiState: ProStudioUiState,
    onViewPlans: () -> Unit,
    onCreatePropagation: (CreatePropagationRequest) -> Unit,
    onAddMilestone: (AddMilestoneRequest) -> Unit,
    onMarkFertilized: (String, String) -> Unit,
    onMarkRepotted: (String, String) -> Unit,
    onRelocatePlant: (String, RoomMicroclimate) -> Unit,
    onUpsertRoom: (UpsertRoomRequest) -> Unit,
    onUpdateDraft: (CareSheetDraft) -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSection by rememberSaveable { mutableStateOf(StudioSection.PROPAGATION) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "studio_header") {
            ProStudioHeader(tier = uiState.tier, feedbackMessage = uiState.feedbackMessage)
        }

        if (uiState.tier == AppTier.FREE) {
            item(key = "locked_gate") {
                ProUpgradeGateCard(onViewPlans = onViewPlans)
            }
        } else {
            item(key = "section_tabs") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioSection.entries.forEach { section ->
                        FilterChip(
                            selected = activeSection == section,
                            onClick = { activeSection = section },
                            label = { Text(stringResource(section.labelRes), maxLines = 1) },
                            modifier = Modifier.testTag(section.tag),
                        )
                    }
                }
            }

            item(key = "section_body") {
                ProStudioActiveSection(
                    activeSection = activeSection,
                    uiState = uiState,
                    onCreatePropagation = onCreatePropagation,
                    onAddMilestone = onAddMilestone,
                    onMarkFertilized = onMarkFertilized,
                    onMarkRepotted = onMarkRepotted,
                    onRelocatePlant = onRelocatePlant,
                    onUpsertRoom = onUpsertRoom,
                    onUpdateDraft = onUpdateDraft,
                    onExportPdf = onExportPdf,
                    onExportPng = onExportPng,
                )
            }
        }
    }
}

@Composable
private fun ProStudioHeader(tier: AppTier, feedbackMessage: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.studio_title),
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Surface(
                color =
                if (tier == AppTier.PRO) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text =
                    stringResource(
                        if (tier == AppTier.PRO) R.string.studio_badge_pro_active else R.string.studio_badge_pro,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    modifier =
                    Modifier
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("studio_tier_badge"),
                )
            }
        }
        feedbackMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier =
                    Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("studio_feedback_banner"),
                )
            }
        }
    }
}

@Composable
private fun ProStudioActiveSection(
    activeSection: StudioSection,
    uiState: ProStudioUiState,
    onCreatePropagation: (CreatePropagationRequest) -> Unit,
    onAddMilestone: (AddMilestoneRequest) -> Unit,
    onMarkFertilized: (String, String) -> Unit,
    onMarkRepotted: (String, String) -> Unit,
    onRelocatePlant: (String, RoomMicroclimate) -> Unit,
    onUpsertRoom: (UpsertRoomRequest) -> Unit,
    onUpdateDraft: (CareSheetDraft) -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
) {
    when (activeSection) {
        StudioSection.PROPAGATION ->
            PropagationStudioPanel(
                propagations = uiState.propagations,
                onCreateProject = onCreatePropagation,
                onAddMilestone = onAddMilestone,
            )
        StudioSection.NPK_REPOT ->
            NpkAndRepotPanel(
                season = uiState.activeSeason,
                items = uiState.nutrientItems,
                onMarkFertilized = onMarkFertilized,
                onMarkRepotted = onMarkRepotted,
            )
        StudioSection.MATRIX ->
            MicroclimateMatrixPanel(
                summary = uiState.matrixSummary,
                rooms = uiState.rooms,
                onRelocatePlant = onRelocatePlant,
                onUpsertRoom = onUpsertRoom,
            )
        StudioSection.CARE_SHEET ->
            CareSheetStudioPanel(
                draft = uiState.careSheetDraft,
                preview = uiState.careSheetPreview,
                lastArtifact = uiState.lastArtifact,
                onUpdateDraft = onUpdateDraft,
                onExportPdf = onExportPdf,
                onExportPng = onExportPng,
            )
    }
}

@Composable
private fun ProUpgradeGateCard(onViewPlans: () -> Unit) {
    HerbariumCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(stringResource(R.string.studio_gate_title), style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = stringResource(R.string.studio_gate_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ProFeature.entries.forEach { feature ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.studio_gate_bullet_format, stringResource(feature.titleRes)),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(feature.summaryRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onViewPlans,
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("btn_unlock_pro_preview"),
        ) {
            Icon(Icons.Outlined.WorkspacePremium, contentDescription = null)
            Text(
                stringResource(R.string.studio_gate_cta),
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
