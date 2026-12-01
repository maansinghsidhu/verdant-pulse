package io.appfactory.verdantpulse.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class OwnedPlant(
    val id: String,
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
