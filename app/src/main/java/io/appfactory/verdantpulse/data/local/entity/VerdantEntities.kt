package io.appfactory.verdantpulse.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.appfactory.verdantpulse.domain.model.CareActionType
import io.appfactory.verdantpulse.domain.model.CareLogEntry
import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationProject
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.WindowDirection

@Entity(tableName = "plant_species")
data class PlantSpeciesEntity(
    @PrimaryKey val id: String,
    val commonName: String,
    val botanicalName: String,
    val family: String,
    val idealLightZone: LightZone,
    val acceptedLightZones: List<LightZone>,
    val minFootCandles: Int,
    val idealFootCandles: Int,
    val maxFootCandles: Int,
    val baseWateringDays: Int,
    val soilDrynessRule: String,
    val idealHumidityMin: Int,
    val idealHumidityMax: Int,
    val mistingBeneficial: Boolean,
    val petSafe: Boolean,
    val toxicityNote: String,
    val dormancySensitive: Boolean,
    val recommendedSubstrate: SubstrateType,
    val fertilizerCycleDaysActive: Int,
    val npkRatioHint: String,
    val repotCycleMonths: Int,
    val difficulty: String,
    val careNotes: String,
)

@Entity(tableName = "owned_plants")
data class OwnedPlantEntity(
    @PrimaryKey val id: String,
    val nickname: String,
    val speciesId: String?,
    val commonName: String,
    val botanicalName: String,
    val roomId: String,
    val roomName: String,
    val potMaterial: PotMaterial,
    val potSize: PotSize,
    val substrate: SubstrateType,
    val baseWateringDays: Int,
    val mistingEnabled: Boolean,
    val mistingIntervalDays: Int,
    val idealLightZone: LightZone,
    val idealHumidityMin: Int,
    val petSafe: Boolean,
    val dormancyAutoPause: Boolean,
    val fertilizerCycleDays: Int,
    val npkRatioHint: String,
    val repotCycleMonths: Int,
    val lastWateredEpochDay: Long,
    val lastMistedEpochDay: Long?,
    val lastFertilizedEpochDay: Long?,
    val lastRepottedEpochDay: Long,
    val snoozedUntilEpochDay: Long?,
    val soilDrynessRule: String,
    val customNotes: String,
    val photoUri: String?,
    val createdAtEpochMillis: Long,
)

@Entity(tableName = "room_microclimates")
data class RoomMicroclimateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val windowDirection: WindowDirection,
    val measuredLux: Float,
    val measuredFootCandles: Float,
    val humidityPercent: Int,
    val tempCelsius: Float,
    val lastMeasuredEpochMillis: Long,
)

@Entity(tableName = "care_logs")
data class CareLogEntity(
    @PrimaryKey val id: String,
    val plantId: String,
    val plantName: String,
    val actionType: CareActionType,
    val timestampEpochMillis: Long,
    val epochDay: Long,
    val note: String,
)

@Entity(tableName = "propagation_projects")
data class PropagationProjectEntity(
    @PrimaryKey val id: String,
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

@Entity(tableName = "growth_milestones")
data class GrowthMilestoneEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val recordedEpochDay: Long,
    val stage: PropagationStage,
    val rootLengthMm: Int,
    val leafCount: Int,
    val photoUri: String?,
    val snapshotSeed: Int,
    val caption: String,
)

fun PlantSpeciesEntity.toDomain(): PlantSpecies = PlantSpecies(
    id = id,
    commonName = commonName,
    botanicalName = botanicalName,
    family = family,
    idealLightZone = idealLightZone,
    acceptedLightZones = acceptedLightZones,
    minFootCandles = minFootCandles,
    idealFootCandles = idealFootCandles,
    maxFootCandles = maxFootCandles,
    baseWateringDays = baseWateringDays,
    soilDrynessRule = soilDrynessRule,
    idealHumidityMin = idealHumidityMin,
    idealHumidityMax = idealHumidityMax,
    mistingBeneficial = mistingBeneficial,
    petSafe = petSafe,
    toxicityNote = toxicityNote,
    dormancySensitive = dormancySensitive,
    recommendedSubstrate = recommendedSubstrate,
    fertilizerCycleDaysActive = fertilizerCycleDaysActive,
    npkRatioHint = npkRatioHint,
    repotCycleMonths = repotCycleMonths,
    difficulty = difficulty,
    careNotes = careNotes,
)

fun PlantSpecies.toEntity(): PlantSpeciesEntity = PlantSpeciesEntity(
    id = id,
    commonName = commonName,
    botanicalName = botanicalName,
    family = family,
    idealLightZone = idealLightZone,
    acceptedLightZones = acceptedLightZones,
    minFootCandles = minFootCandles,
    idealFootCandles = idealFootCandles,
    maxFootCandles = maxFootCandles,
    baseWateringDays = baseWateringDays,
    soilDrynessRule = soilDrynessRule,
    idealHumidityMin = idealHumidityMin,
    idealHumidityMax = idealHumidityMax,
    mistingBeneficial = mistingBeneficial,
    petSafe = petSafe,
    toxicityNote = toxicityNote,
    dormancySensitive = dormancySensitive,
    recommendedSubstrate = recommendedSubstrate,
    fertilizerCycleDaysActive = fertilizerCycleDaysActive,
    npkRatioHint = npkRatioHint,
    repotCycleMonths = repotCycleMonths,
    difficulty = difficulty,
    careNotes = careNotes,
)

fun OwnedPlantEntity.toDomain(): OwnedPlant = OwnedPlant(
    id = id,
    nickname = nickname,
    speciesId = speciesId,
    commonName = commonName,
    botanicalName = botanicalName,
    roomId = roomId,
    roomName = roomName,
    potMaterial = potMaterial,
    potSize = potSize,
    substrate = substrate,
    baseWateringDays = baseWateringDays,
    mistingEnabled = mistingEnabled,
    mistingIntervalDays = mistingIntervalDays,
    idealLightZone = idealLightZone,
    idealHumidityMin = idealHumidityMin,
    petSafe = petSafe,
    dormancyAutoPause = dormancyAutoPause,
    fertilizerCycleDays = fertilizerCycleDays,
    npkRatioHint = npkRatioHint,
    repotCycleMonths = repotCycleMonths,
    lastWateredEpochDay = lastWateredEpochDay,
    lastMistedEpochDay = lastMistedEpochDay,
    lastFertilizedEpochDay = lastFertilizedEpochDay,
    lastRepottedEpochDay = lastRepottedEpochDay,
    snoozedUntilEpochDay = snoozedUntilEpochDay,
    soilDrynessRule = soilDrynessRule,
    customNotes = customNotes,
    photoUri = photoUri,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun OwnedPlant.toEntity(): OwnedPlantEntity = OwnedPlantEntity(
    id = id,
    nickname = nickname,
    speciesId = speciesId,
    commonName = commonName,
    botanicalName = botanicalName,
    roomId = roomId,
    roomName = roomName,
    potMaterial = potMaterial,
    potSize = potSize,
    substrate = substrate,
    baseWateringDays = baseWateringDays,
    mistingEnabled = mistingEnabled,
    mistingIntervalDays = mistingIntervalDays,
    idealLightZone = idealLightZone,
    idealHumidityMin = idealHumidityMin,
    petSafe = petSafe,
    dormancyAutoPause = dormancyAutoPause,
    fertilizerCycleDays = fertilizerCycleDays,
    npkRatioHint = npkRatioHint,
    repotCycleMonths = repotCycleMonths,
    lastWateredEpochDay = lastWateredEpochDay,
    lastMistedEpochDay = lastMistedEpochDay,
    lastFertilizedEpochDay = lastFertilizedEpochDay,
    lastRepottedEpochDay = lastRepottedEpochDay,
    snoozedUntilEpochDay = snoozedUntilEpochDay,
    soilDrynessRule = soilDrynessRule,
    customNotes = customNotes,
    photoUri = photoUri,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun RoomMicroclimateEntity.toDomain(): RoomMicroclimate = RoomMicroclimate(
    id = id,
    name = name,
    windowDirection = windowDirection,
    measuredLux = measuredLux,
    measuredFootCandles = measuredFootCandles,
    humidityPercent = humidityPercent,
    tempCelsius = tempCelsius,
    lastMeasuredEpochMillis = lastMeasuredEpochMillis,
)

fun RoomMicroclimate.toEntity(): RoomMicroclimateEntity = RoomMicroclimateEntity(
    id = id,
    name = name,
    windowDirection = windowDirection,
    measuredLux = measuredLux,
    measuredFootCandles = measuredFootCandles,
    humidityPercent = humidityPercent,
    tempCelsius = tempCelsius,
    lastMeasuredEpochMillis = lastMeasuredEpochMillis,
)

fun CareLogEntity.toDomain(): CareLogEntry = CareLogEntry(
    id = id,
    plantId = plantId,
    plantName = plantName,
    actionType = actionType,
    timestampEpochMillis = timestampEpochMillis,
    epochDay = epochDay,
    note = note,
)

fun CareLogEntry.toEntity(): CareLogEntity = CareLogEntity(
    id = id,
    plantId = plantId,
    plantName = plantName,
    actionType = actionType,
    timestampEpochMillis = timestampEpochMillis,
    epochDay = epochDay,
    note = note,
)

fun PropagationProjectEntity.toDomain(): PropagationProject = PropagationProject(
    id = id,
    plantId = plantId,
    title = title,
    speciesName = speciesName,
    medium = medium,
    startedEpochDay = startedEpochDay,
    currentStage = currentStage,
    targetRootLengthMm = targetRootLengthMm,
    isCompleted = isCompleted,
    notes = notes,
)

fun PropagationProject.toEntity(): PropagationProjectEntity = PropagationProjectEntity(
    id = id,
    plantId = plantId,
    title = title,
    speciesName = speciesName,
    medium = medium,
    startedEpochDay = startedEpochDay,
    currentStage = currentStage,
    targetRootLengthMm = targetRootLengthMm,
    isCompleted = isCompleted,
    notes = notes,
)

fun GrowthMilestoneEntity.toDomain(): GrowthMilestoneEntry = GrowthMilestoneEntry(
    id = id,
    projectId = projectId,
    recordedEpochDay = recordedEpochDay,
    stage = stage,
    rootLengthMm = rootLengthMm,
    leafCount = leafCount,
    photoUri = photoUri,
    snapshotSeed = snapshotSeed,
    caption = caption,
)

fun GrowthMilestoneEntry.toEntity(): GrowthMilestoneEntity = GrowthMilestoneEntity(
    id = id,
    projectId = projectId,
    recordedEpochDay = recordedEpochDay,
    stage = stage,
    rootLengthMm = rootLengthMm,
    leafCount = leafCount,
    photoUri = photoUri,
    snapshotSeed = snapshotSeed,
    caption = caption,
)
