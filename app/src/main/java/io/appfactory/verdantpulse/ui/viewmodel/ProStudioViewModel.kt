package io.appfactory.verdantpulse.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.data.export.ExportedArtifact
import io.appfactory.verdantpulse.data.repository.AddMilestoneRequest
import io.appfactory.verdantpulse.data.repository.CreatePropagationRequest
import io.appfactory.verdantpulse.data.repository.PropagationWithProgress
import io.appfactory.verdantpulse.data.repository.RepotPlantRequest
import io.appfactory.verdantpulse.data.repository.UpsertRoomRequest
import io.appfactory.verdantpulse.domain.engine.CareSheetBuilder
import io.appfactory.verdantpulse.domain.engine.CareSheetRequest
import io.appfactory.verdantpulse.domain.engine.EvapotranspirationCalculator
import io.appfactory.verdantpulse.domain.engine.FertilizerAndRepotPlanner
import io.appfactory.verdantpulse.domain.engine.FertilizerPlan
import io.appfactory.verdantpulse.domain.engine.MicroclimateMatrixAnalyzer
import io.appfactory.verdantpulse.domain.engine.MicroclimateMatrixSummary
import io.appfactory.verdantpulse.domain.engine.PlantSitterCareSheet
import io.appfactory.verdantpulse.domain.engine.RepotPlan
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AppTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class PlantNutrientItem(val plant: OwnedPlant, val fertilizerPlan: FertilizerPlan, val repotPlan: RepotPlan)

data class CareSheetDraft(
    val title: String = "Conservatory Plant-Sitter Guide",
    val dateRange: String = "This Week",
    val ownerNote: String = "Watering can is under the kitchen sink. Use filtered water for Calatheas.",
)

data class ProStudioUiState(
    val tier: AppTier = AppTier.FREE,
    val activeSeason: Season = Season.SPRING,
    val propagations: List<PropagationWithProgress> = emptyList(),
    val nutrientItems: List<PlantNutrientItem> = emptyList(),
    val matrixSummary: MicroclimateMatrixSummary = MicroclimateMatrixSummary(emptyList(), 0, 0, 0, 100),
    val rooms: List<RoomMicroclimate> = emptyList(),
    val careSheetDraft: CareSheetDraft = CareSheetDraft(),
    val careSheetPreview: PlantSitterCareSheet? = null,
    val lastArtifact: ExportedArtifact? = null,
    val feedbackMessage: String? = null,
)

class ProStudioViewModel(private val container: AppContainer) : ViewModel() {
    private val draft = MutableStateFlow(CareSheetDraft())
    private val lastArtifact = MutableStateFlow<ExportedArtifact?>(null)
    private val feedback = MutableStateFlow<String?>(null)

    private val repoBundleFlow =
        combine(
            container.conservatoryRepository.plants,
            container.roomRepository.rooms,
            container.speciesRepository.allSpecies,
            container.propagationRepository.propagationsWithProgress,
        ) { plants, rooms, species, props ->
            StudioRepoBundle(plants, rooms, species, props)
        }

    private val metaFlow =
        combine(
            container.entitlementRepository.tier,
            container.userPreferencesRepository.preferences,
            draft,
            lastArtifact,
            feedback,
        ) { tier, prefs, currentDraft, artifact, msg ->
            StudioMetaBundle(tier, prefs, currentDraft, artifact, msg)
        }

    val uiState: StateFlow<ProStudioUiState> =
        combine(repoBundleFlow, metaFlow) { repo, meta ->
            val today = LocalDate.now().toEpochDay()
            val season =
                meta.prefs.seasonOverride
                    ?: EvapotranspirationCalculator.seasonForDate(LocalDate.now(), meta.prefs.southernHemisphere)
            val speciesMap = repo.species.associateBy { it.id }
            val queue = container.conservatoryRepository.buildCareQueue(repo.plants, repo.rooms, season, today)
            val cadenceMap = queue.associate { it.plant.id to it.cadence }

            val nutrientItems =
                repo.plants.map { plant ->
                    PlantNutrientItem(
                        plant = plant,
                        fertilizerPlan = FertilizerAndRepotPlanner.computeFertilizerPlan(plant, season, today),
                        repotPlan = FertilizerAndRepotPlanner.computeRepotPlan(plant, today),
                    )
                }
            val matrix = MicroclimateMatrixAnalyzer.analyzeMatrix(repo.plants, repo.rooms, speciesMap)
            val sheet =
                CareSheetBuilder.build(
                    CareSheetRequest(
                        sitterTitle = meta.draft.title,
                        dateRangeLabel = meta.draft.dateRange,
                        ownerNote = meta.draft.ownerNote,
                        plants = repo.plants,
                        cadenceByPlantId = cadenceMap,
                        todayEpochDay = today,
                    ),
                )

            ProStudioUiState(
                tier = meta.tier,
                activeSeason = season,
                propagations = repo.props,
                nutrientItems = nutrientItems,
                matrixSummary = matrix,
                rooms = repo.rooms,
                careSheetDraft = meta.draft,
                careSheetPreview = sheet,
                lastArtifact = meta.artifact,
                feedbackMessage = meta.msg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ProStudioUiState(),
        )

    fun unlockProPreview() {
        launchMutation("Unable to unlock Pro Preview.") {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
            feedback.value = "Pro Preview unlocked locally"
        }
    }

    fun createPropagation(request: CreatePropagationRequest) {
        launchMutation("Unable to start cutting project.") {
            val created = container.propagationRepository.createProject(request)
            feedback.value = "Started ${created.title}"
        }
    }

    fun addMilestone(request: AddMilestoneRequest) {
        launchMutation("Unable to log propagation milestone.") {
            container.propagationRepository.addMilestone(request)
            feedback.value = "Logged ${request.stage.label} (${request.rootLengthMm} mm)"
        }
    }

    fun markFertilized(plantId: String, plantName: String) {
        launchMutation("Unable to log feeding for $plantName.") {
            container.careActionRepository.markFertilized(plantId)
            feedback.value = "Logged NPK feeding for $plantName"
        }
    }

    fun markRepotted(plantId: String, plantName: String) {
        launchMutation("Unable to log repot for $plantName.") {
            container.careActionRepository.markRepotted(RepotPlantRequest(plantId = plantId))
            feedback.value = "Logged repot for $plantName"
        }
    }

    fun relocatePlantToRoom(plantId: String, targetRoom: RoomMicroclimate) {
        launchMutation("Unable to move plant to ${targetRoom.name}.") {
            val plant =
                uiState.value.nutrientItems.firstOrNull { it.plant.id == plantId }?.plant ?: return@launchMutation
            container.conservatoryRepository.updatePlant(
                plant.copy(roomId = targetRoom.id, roomName = targetRoom.name),
            )
            feedback.value = "Moved ${plant.nickname} to ${targetRoom.name}"
        }
    }

    fun upsertRoom(request: UpsertRoomRequest) {
        launchMutation("Unable to save room ${request.name}.") {
            val room = container.roomRepository.upsertRoom(request)
            feedback.value = "Saved room ${room.name}"
        }
    }

    fun updateCareSheetDraft(updated: CareSheetDraft) {
        draft.value = updated
    }

    fun exportCareSheet(asPdf: Boolean) {
        val sheet = uiState.value.careSheetPreview ?: return
        launchMutation("Export failed: unable to save care sheet file.") {
            val result =
                if (asPdf) {
                    container.careSheetExporter.exportCareSheetPdf(sheet)
                } else {
                    container.careSheetExporter.exportCareCardPng(sheet)
                }
            result
                .onSuccess { artifact ->
                    lastArtifact.value = artifact
                    feedback.value = artifact.summary
                }.onFailure {
                    feedback.value = "Export failed: unable to save care sheet file."
                }
        }
    }

    private fun launchMutation(errorMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                feedback.value = errorMessage
            }
        }
    }
}

private data class StudioRepoBundle(
    val plants: List<OwnedPlant>,
    val rooms: List<RoomMicroclimate>,
    val species: List<io.appfactory.verdantpulse.domain.model.PlantSpecies>,
    val props: List<PropagationWithProgress>,
)

private data class StudioMetaBundle(
    val tier: AppTier,
    val prefs: io.appfactory.verdantpulse.data.prefs.UserPreferences,
    val draft: CareSheetDraft,
    val artifact: ExportedArtifact?,
    val msg: String?,
)
