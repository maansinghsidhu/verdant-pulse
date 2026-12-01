package io.appfactory.verdantpulse.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class RoomMicroclimate(
    val id: String,
    val name: String,
    val windowDirection: WindowDirection,
    val measuredLux: Float,
    val measuredFootCandles: Float,
    val humidityPercent: Int,
    val tempCelsius: Float,
    val lastMeasuredEpochMillis: Long,
)

@Serializable
data class CareLogEntry(
    val id: String,
    val plantId: String,
    val plantName: String,
    val actionType: CareActionType,
    val timestampEpochMillis: Long,
    val epochDay: Long,
    val note: String,
)

@Serializable
data class PropagationProject(
    val id: String,
    val plantId: String?,
    val title: String,
    val speciesName: String,
    val medium: PropagationMedium,
    val startedEpochDay: Long,
    val currentStage: PropagationStage,
    val targetRootLengthMm: Int,
    val isCompleted: Boolean,
    val notes: String,
)

@Serializable
data class GrowthMilestoneEntry(
    val id: String,
    val projectId: String,
    val recordedEpochDay: Long,
    val stage: PropagationStage,
    val rootLengthMm: Int,
    val leafCount: Int,
    val photoUri: String?,
    val snapshotSeed: Int,
    val caption: String,
)

@Serializable
data class VerdantPulseBackup(
    val schemaVersion: Int = 1,
    val exportedAtEpochMillis: Long,
    val plants: List<OwnedPlant>,
    val rooms: List<RoomMicroclimate>,
    val careLogs: List<CareLogEntry>,
    val propagations: List<PropagationProject>,
    val milestones: List<GrowthMilestoneEntry>,
)
