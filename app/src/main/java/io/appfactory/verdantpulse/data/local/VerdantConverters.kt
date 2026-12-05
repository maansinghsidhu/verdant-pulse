package io.appfactory.verdantpulse.data.local

import androidx.room.TypeConverter
import io.appfactory.verdantpulse.domain.model.CareActionType
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.WindowDirection

class PlantEnumConverters {
    @TypeConverter
    fun fromLightZone(value: LightZone): String = value.name

    @TypeConverter
    fun toLightZone(raw: String): LightZone = runCatching { LightZone.valueOf(raw) }.getOrDefault(LightZone.MEDIUM)

    @TypeConverter
    fun fromLightZoneList(values: List<LightZone>): String = values.joinToString(",") { it.name }

    @TypeConverter
    fun toLightZoneList(raw: String): List<LightZone> = if (raw.isBlank()) {
        emptyList()
    } else {
        raw.split(",").mapNotNull { token -> runCatching { LightZone.valueOf(token) }.getOrNull() }
    }

    @TypeConverter
    fun fromPotMaterial(value: PotMaterial): String = value.name

    @TypeConverter
    fun toPotMaterial(raw: String): PotMaterial =
        runCatching { PotMaterial.valueOf(raw) }.getOrDefault(PotMaterial.TERRACOTTA)

    @TypeConverter
    fun fromPotSize(value: PotSize): String = value.name

    @TypeConverter
    fun toPotSize(raw: String): PotSize = runCatching { PotSize.valueOf(raw) }.getOrDefault(PotSize.MEDIUM)

    @TypeConverter
    fun fromSubstrateType(value: SubstrateType): String = value.name

    @TypeConverter
    fun toSubstrateType(raw: String): SubstrateType =
        runCatching { SubstrateType.valueOf(raw) }.getOrDefault(SubstrateType.ALL_PURPOSE_PEAT)
}

class ConservatoryEnumConverters {
    @TypeConverter
    fun fromWindowDirection(value: WindowDirection): String = value.name

    @TypeConverter
    fun toWindowDirection(raw: String): WindowDirection =
        runCatching { WindowDirection.valueOf(raw) }.getOrDefault(WindowDirection.EAST)

    @TypeConverter
    fun fromCareActionType(value: CareActionType): String = value.name

    @TypeConverter
    fun toCareActionType(raw: String): CareActionType =
        runCatching { CareActionType.valueOf(raw) }.getOrDefault(CareActionType.WATERED)

    @TypeConverter
    fun fromPropagationMedium(value: PropagationMedium): String = value.name

    @TypeConverter
    fun toPropagationMedium(raw: String): PropagationMedium =
        runCatching { PropagationMedium.valueOf(raw) }.getOrDefault(PropagationMedium.WATER)

    @TypeConverter
    fun fromPropagationStage(value: PropagationStage): String = value.name

    @TypeConverter
    fun toPropagationStage(raw: String): PropagationStage =
        runCatching { PropagationStage.valueOf(raw) }.getOrDefault(PropagationStage.CUTTING_TAKEN)
}
