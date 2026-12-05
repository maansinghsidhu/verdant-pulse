package io.appfactory.verdantpulse.data

import io.appfactory.verdantpulse.data.local.ConservatoryEnumConverters
import io.appfactory.verdantpulse.data.local.PlantEnumConverters
import io.appfactory.verdantpulse.domain.model.CareActionType
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.WindowDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class VerdantConvertersTest {
    private val plantConverters = PlantEnumConverters()
    private val conservatoryConverters = ConservatoryEnumConverters()

    @Test
    fun unknownEnumStrings_fallBackSafelyWithoutThrowing() {
        assertEquals(LightZone.MEDIUM, plantConverters.toLightZone("UNKNOWN_ZONE"))
        assertEquals(PotMaterial.TERRACOTTA, plantConverters.toPotMaterial("UNKNOWN_POT"))
        assertEquals(PotSize.MEDIUM, plantConverters.toPotSize("UNKNOWN_SIZE"))
        assertEquals(SubstrateType.ALL_PURPOSE_PEAT, plantConverters.toSubstrateType("UNKNOWN_SUBSTRATE"))
        assertEquals(
            listOf(LightZone.LOW, LightZone.DIRECT),
            plantConverters.toLightZoneList("LOW,INVALID_ENUM,DIRECT"),
        )

        assertEquals(WindowDirection.EAST, conservatoryConverters.toWindowDirection("UNKNOWN_DIR"))
        assertEquals(CareActionType.WATERED, conservatoryConverters.toCareActionType("UNKNOWN_CARE"))
        assertEquals(PropagationMedium.WATER, conservatoryConverters.toPropagationMedium("UNKNOWN_MED"))
        assertEquals(PropagationStage.CUTTING_TAKEN, conservatoryConverters.toPropagationStage("UNKNOWN_STAGE"))
    }
}
