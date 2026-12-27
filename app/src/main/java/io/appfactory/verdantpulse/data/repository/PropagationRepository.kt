package io.appfactory.verdantpulse.data.repository

import io.appfactory.verdantpulse.data.local.dao.GrowthMilestoneDao
import io.appfactory.verdantpulse.data.local.dao.PropagationProjectDao
import io.appfactory.verdantpulse.data.local.entity.toDomain
import io.appfactory.verdantpulse.data.local.entity.toEntity
import io.appfactory.verdantpulse.data.seed.StarterConservatoryData
import io.appfactory.verdantpulse.domain.engine.PropagationAnalyzer
import io.appfactory.verdantpulse.domain.engine.PropagationProgress
import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationProject
import io.appfactory.verdantpulse.domain.model.PropagationStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

data class PropagationWithProgress(
    val project: PropagationProject,
    val milestones: List<GrowthMilestoneEntry>,
    val progress: PropagationProgress,
)

data class CreatePropagationRequest(
    val title: String,
    val speciesName: String,
    val medium: PropagationMedium,
    val plantId: String? = null,
    val targetRootLengthMm: Int = 50,
    val notes: String = "",
)

data class AddMilestoneRequest(
    val projectId: String,
    val stage: PropagationStage,
    val rootLengthMm: Int,
    val leafCount: Int,
    val caption: String,
    val photoUri: String? = null,
)

class PropagationRepository(
    private val projectDao: PropagationProjectDao,
    private val milestoneDao: GrowthMilestoneDao,
    private val clockEpochDay: () -> Long = { LocalDate.now().toEpochDay() },
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
) {
    val propagationsWithProgress: Flow<List<PropagationWithProgress>> =
        combine(
            projectDao.observeAll(),
            milestoneDao.observeAll(),
        ) { projectEntities, milestoneEntities ->
            val today = clockEpochDay()
            val byProject = milestoneEntities.map { it.toDomain() }.groupBy { it.projectId }
            projectEntities.map { entity ->
                val project = entity.toDomain()
                val milestones = byProject[project.id].orEmpty()
                PropagationWithProgress(
                    project = project,
                    milestones = milestones,
                    progress = PropagationAnalyzer.computeProgress(project, milestones, today),
                )
            }
        }

    suspend fun ensureStarterPropagationIfEmpty() {
        withContext(Dispatchers.IO) {
            runInTransaction {
                if (projectDao.getAllSnapshot().isNotEmpty()) return@runInTransaction
                val today = clockEpochDay()
                val starterProject = StarterConservatoryData.starterPropagationProject(today)
                val starterMilestones = StarterConservatoryData.starterMilestones(today)
                projectDao.upsert(starterProject.toEntity())
                milestoneDao.upsertAll(starterMilestones.map { it.toEntity() })
            }
        }
    }

    suspend fun createProject(request: CreatePropagationRequest): PropagationProject = withContext(Dispatchers.IO) {
        val today = clockEpochDay()
        val projectId = "prop-${UUID.randomUUID()}"
        val project =
            PropagationProject(
                id = projectId,
                plantId = request.plantId,
                title = request.title.trim().ifBlank { "${request.speciesName} Cutting" },
                speciesName = request.speciesName.trim().ifBlank { "Houseplant Cutting" },
                medium = request.medium,
                startedEpochDay = today,
                currentStage = PropagationStage.CUTTING_TAKEN,
                targetRootLengthMm = request.targetRootLengthMm.coerceIn(15, 200),
                isCompleted = false,
                notes = request.notes.trim(),
            )
        val initialMilestone =
            GrowthMilestoneEntry(
                id = "ms-${UUID.randomUUID()}",
                projectId = projectId,
                recordedEpochDay = today,
                stage = PropagationStage.CUTTING_TAKEN,
                rootLengthMm = 0,
                leafCount = 1,
                photoUri = null,
                snapshotSeed = projectId.hashCode(),
                caption = "Cutting logged in ${request.medium.label}.",
            )
        runInTransaction {
            projectDao.upsert(project.toEntity())
            milestoneDao.upsert(initialMilestone.toEntity())
        }
        project
    }

    suspend fun addMilestone(request: AddMilestoneRequest) {
        withContext(Dispatchers.IO) {
            runInTransaction {
                val today = clockEpochDay()
                val project = projectDao.getAllSnapshot().firstOrNull { it.id == request.projectId }
                    ?: return@runInTransaction
                val milestone =
                    GrowthMilestoneEntry(
                        id = "ms-${UUID.randomUUID()}",
                        projectId = request.projectId,
                        recordedEpochDay = today,
                        stage = request.stage,
                        rootLengthMm = request.rootLengthMm.coerceAtLeast(0),
                        leafCount = request.leafCount.coerceAtLeast(0),
                        photoUri = request.photoUri,
                        snapshotSeed = (request.projectId + today + request.rootLengthMm).hashCode(),
                        caption = request.caption.trim().ifBlank { request.stage.label },
                    )
                milestoneDao.upsert(milestone.toEntity())
                projectDao.upsert(
                    project.copy(
                        currentStage = request.stage,
                        isCompleted = request.stage == PropagationStage.POTTED_UP,
                    ),
                )
            }
        }
    }

    suspend fun deleteProject(projectId: String) {
        withContext(Dispatchers.IO) {
            runInTransaction {
                milestoneDao.deleteForProject(projectId)
                projectDao.deleteById(projectId)
            }
        }
    }
}
