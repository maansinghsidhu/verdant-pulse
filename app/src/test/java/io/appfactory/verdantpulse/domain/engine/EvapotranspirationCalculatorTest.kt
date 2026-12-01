package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.CareUrgency
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.WindowDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EvapotranspirationCalculatorTest {
    private val today = LocalDate.of(2026, 7, 15).toEpochDay()

    private fun samplePlant(baseDays: Int = 10, lastWateredDaysAgo: Long = 0): OwnedPlant = OwnedPlant(
        id = "p-1",
        nickname = "Lobby Monstera",
        speciesId = "monstera-deliciosa",
        commonName = "Monstera",
        botanicalName = "Monstera deliciosa",
        roomId = "room-living",
        roomName = "Living Room",
        potMaterial = PotMaterial.CERAMIC_GLAZED,
        potSize = PotSize.MEDIUM,
        substrate = SubstrateType.ALL_PURPOSE_PEAT,
        baseWateringDays = baseDays,
        mistingEnabled = true,
        mistingIntervalDays = 3,
        idealLightZone = LightZone.BRIGHT_INDIRECT,
        idealHumidityMin = 55,
        petSafe = false,
        dormancyAutoPause = true,
        fertilizerCycleDays = 28,
        npkRatioHint = "3-1-2",
        repotCycleMonths = 18,
        lastWateredEpochDay = today - lastWateredDaysAgo,
        lastMistedEpochDay = today - 4,
        lastFertilizedEpochDay = today - 14,
        lastRepottedEpochDay = today - 200,
        snoozedUntilEpochDay = null,
        soilDrynessRule = "Top 2 inches dry",
        customNotes = "",
        photoUri = null,
        createdAtEpochMillis = 1_000_000L,
    )

    @Test
    fun seasonForDate_handlesNorthernAndSouthernHemispheres() {
        val july = LocalDate.of(2026, 7, 15)
        val january = LocalDate.of(2026, 1, 15)

        assertEquals(Season.SUMMER, EvapotranspirationCalculator.seasonForDate(july, southernHemisphere = false))
        assertEquals(Season.WINTER, EvapotranspirationCalculator.seasonForDate(july, southernHemisphere = true))
        assertEquals(Season.WINTER, EvapotranspirationCalculator.seasonForDate(january, southernHemisphere = false))
        assertEquals(Season.SUMMER, EvapotranspirationCalculator.seasonForDate(january, southernHemisphere = true))
    }

    @Test
    fun terracottaInSummer_shortensIntervalComparedToSelfWateringInWinter() {
        val fastDryPlant =
            samplePlant().copy(
                potMaterial = PotMaterial.TERRACOTTA,
                potSize = PotSize.SMALL,
                substrate = SubstrateType.CHUNKY_AROID,
            )
        val slowDryPlant =
            samplePlant().copy(
                potMaterial = PotMaterial.SELF_WATERING,
                potSize = PotSize.LARGE,
                substrate = SubstrateType.MOISTURE_RETENTIVE,
            )

        val fastSummer =
            EvapotranspirationCalculator.computeWateringCadence(
                plant = fastDryPlant,
                season = Season.SUMMER,
                roomMicroclimate = null,
                todayEpochDay = today,
            )
        val slowWinter =
            EvapotranspirationCalculator.computeWateringCadence(
                plant = slowDryPlant,
                season = Season.WINTER,
                roomMicroclimate = null,
                todayEpochDay = today,
            )

        assertTrue(fastSummer.effectiveIntervalDays < slowWinter.effectiveIntervalDays)
        assertTrue(fastSummer.effectiveIntervalDays in 2..8)
        assertTrue(slowWinter.effectiveIntervalDays in 18..40)
        assertTrue(fastSummer.factorBreakdown.isNotEmpty())
    }

    @Test
    fun urgencyStatus_detectsOverdueDueTodayAndSnoozeOverride() {
        val overduePlant = samplePlant(baseDays = 7, lastWateredDaysAgo = 9)
        val overduePlan =
            EvapotranspirationCalculator.computeWateringCadence(
                plant = overduePlant,
                season = Season.SPRING,
                roomMicroclimate = null,
                todayEpochDay = today,
            )
        assertEquals(CareUrgency.OVERDUE, overduePlan.urgency)
        assertTrue(overduePlan.daysUntilDue < 0)

        val snoozedPlan =
            EvapotranspirationCalculator.computeWateringCadence(
                plant = overduePlant.copy(snoozedUntilEpochDay = today + 2),
                season = Season.SPRING,
                roomMicroclimate = null,
                todayEpochDay = today,
            )
        assertEquals(CareUrgency.UPCOMING, snoozedPlan.urgency)
        assertEquals(2L, snoozedPlan.daysUntilDue)
    }

    @Test
    fun roomMicroclimate_dryBrightRoomAcceleratesWateringVsHumidLowLightRoom() {
        val plant = samplePlant(baseDays = 10)
        val drySunnyRoom =
            RoomMicroclimate(
                id = "r1",
                name = "Sunroom",
                windowDirection = WindowDirection.SOUTH,
                measuredLux = 7500f,
                measuredFootCandles = 696f,
                humidityPercent = 28,
                tempCelsius = 26f,
                lastMeasuredEpochMillis = 100L,
            )
        val humidDimRoom =
            RoomMicroclimate(
                id = "r2",
                name = "Bath",
                windowDirection = WindowDirection.NORTH,
                measuredLux = 550f,
                measuredFootCandles = 51f,
                humidityPercent = 72,
                tempCelsius = 21f,
                lastMeasuredEpochMillis = 100L,
            )

        val dryPlan = EvapotranspirationCalculator.computeWateringCadence(plant, Season.SPRING, drySunnyRoom, today)
        val humidPlan = EvapotranspirationCalculator.computeWateringCadence(plant, Season.SPRING, humidDimRoom, today)

        assertTrue(dryPlan.effectiveIntervalDays < humidPlan.effectiveIntervalDays)
    }
}
