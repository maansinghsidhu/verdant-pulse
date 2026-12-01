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
    fun toLightZone(raw: String): LightZone = LightZone.valueOf(raw)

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
    fun toPotMaterial(raw: String): PotMaterial = PotMaterial.valueOf(raw)

    @TypeConverter
    fun fromPotSize(value: PotSize): String = value.name

    @TypeConverter
    fun toPotSize(raw: String): PotSize = PotSize.valueOf(raw)

    @TypeConverter
    fun fromSubstrateType(value: SubstrateType): String = value.name

    @TypeConverter
    fun toSubstrateType(raw: String): SubstrateType = SubstrateType.valueOf(raw)
}

class ConservatoryEnumConverters {
    @TypeConverter
    fun fromWindowDirection(value: WindowDirection): String = value.name

    @TypeConverter
    fun toWindowDirection(raw: String): WindowDirection = WindowDirection.valueOf(raw)

    @TypeConverter
    fun fromCareActionType(value: CareActionType): String = value.name

    @TypeConverter
    fun toCareActionType(raw: String): CareActionType = CareActionType.valueOf(raw)

    @TypeConverter
    fun fromPropagationMedium(value: PropagationMedium): String = value.name

    @TypeConverter
    fun toPropagationMedium(raw: String): PropagationMedium = PropagationMedium.valueOf(raw)

    @TypeConverter
    fun fromPropagationStage(value: PropagationStage): String = value.name

    @TypeConverter
    fun toPropagationStage(raw: String): PropagationStage = PropagationStage.valueOf(raw)
}
