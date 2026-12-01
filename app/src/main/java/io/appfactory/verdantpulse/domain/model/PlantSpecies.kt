package io.appfactory.verdantpulse.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PlantSpecies(
    val id: String,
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
