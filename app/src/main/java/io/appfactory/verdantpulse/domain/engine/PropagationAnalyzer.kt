package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import io.appfactory.verdantpulse.domain.model.PropagationProject
import kotlin.math.max

data class PropagationProgress(
    val projectId: String,
    val daysElapsed: Long,
    val latestRootLengthMm: Int,
    val rootingVelocityMmPerDay: Float,
    val stageProgressFraction: Float,
    val canCompareSideBySide: Boolean,
    val comparisonBaseline: GrowthMilestoneEntry?,
    val comparisonLatest: GrowthMilestoneEntry?,
)

object PropagationAnalyzer {
    fun computeProgress(
        project: PropagationProject,
        milestones: List<GrowthMilestoneEntry>,
        todayEpochDay: Long,
    ): PropagationProgress {
        val sorted = milestones.sortedBy { it.recordedEpochDay }
        val daysElapsed = max(0L, todayEpochDay - project.startedEpochDay)
        val first = sorted.firstOrNull()
        val latest = sorted.lastOrNull()

        val rootLength = latest?.rootLengthMm ?: 0
        val spanDays =
            if (first != null && latest != null) {
                max(1L, latest.recordedEpochDay - first.recordedEpochDay)
            } else {
                max(1L, daysElapsed)
            }
        val deltaRoot =
            if (first != null && latest != null && sorted.size >= 2) {
                (latest.rootLengthMm - first.rootLengthMm).coerceAtLeast(0)
            } else {
                rootLength
            }

        val velocity = deltaRoot.toFloat() / spanDays.toFloat()
        val rootFraction =
            if (project.targetRootLengthMm > 0) {
                (rootLength.toFloat() / project.targetRootLengthMm.toFloat()).coerceIn(0f, 1f)
            } else {
                project.currentStage.progressFraction
            }
        val blendedProgress = max(project.currentStage.progressFraction, rootFraction).coerceIn(0f, 1f)

        return PropagationProgress(
            projectId = project.id,
            daysElapsed = daysElapsed,
            latestRootLengthMm = rootLength,
            rootingVelocityMmPerDay = velocity,
            stageProgressFraction = blendedProgress,
            canCompareSideBySide = sorted.size >= 2,
            comparisonBaseline = first,
            comparisonLatest = latest,
        )
    }
}
