package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PlantLightFit
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.SubstrateType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LuxMeterEngineTest {
    private val monstera =
        PlantSpecies(
            id = "monstera-deliciosa",
            commonName = "Swiss Cheese Plant",
            botanicalName = "Monstera deliciosa",
            family = "Araceae",
            idealLightZone = LightZone.BRIGHT_INDIRECT,
            acceptedLightZones = listOf(LightZone.MEDIUM, LightZone.BRIGHT_INDIRECT),
            minFootCandles = 100,
            idealFootCandles = 400,
            maxFootCandles = 750,
            baseWateringDays = 8,
            soilDrynessRule = "Top 2 inches dry",
            idealHumidityMin = 50,
            idealHumidityMax = 75,
            mistingBeneficial = true,
            petSafe = false,
            toxicityNote = "Toxic to cats and dogs",
            dormancySensitive = true,
            recommendedSubstrate = SubstrateType.CHUNKY_AROID,
            fertilizerCycleDaysActive = 28,
            npkRatioHint = "3-1-2 foliage",
            repotCycleMonths = 18,
            difficulty = "Easy",
            careNotes = "Bright filtered light preserves fenestrations.",
        )

    @Test
    fun luxToFootCandles_convertsAccuratelyAndClampsNegatives() {
        assertEquals(0f, LuxMeterEngine.luxToFootCandles(-15f), 0.001f)
        assertEquals(100f, LuxMeterEngine.luxToFootCandles(1076.391f), 0.1f)
        assertEquals(1076.391f, LuxMeterEngine.footCandlesToLux(100f), 0.5f)
    }

    @Test
    fun classifyLightZone_respectsHorticulturalThresholds() {
        assertEquals(LightZone.LOW, LuxMeterEngine.classifyLightZone(0f))
        assertEquals(LightZone.LOW, LuxMeterEngine.classifyLightZone(74.9f))
        assertEquals(LightZone.MEDIUM, LuxMeterEngine.classifyLightZone(75f))
        assertEquals(LightZone.MEDIUM, LuxMeterEngine.classifyLightZone(249.9f))
        assertEquals(LightZone.BRIGHT_INDIRECT, LuxMeterEngine.classifyLightZone(250f))
        assertEquals(LightZone.BRIGHT_INDIRECT, LuxMeterEngine.classifyLightZone(799.9f))
        assertEquals(LightZone.DIRECT, LuxMeterEngine.classifyLightZone(800f))
        assertEquals(LightZone.DIRECT, LuxMeterEngine.classifyLightZone(5000f))
    }

    @Test
    fun evaluateSpeciesFit_identifiesIdealAcceptableTooDarkAndTooBright() {
        val ideal = LuxMeterEngine.evaluateSpeciesFit(monstera, 420f)
        assertEquals(PlantLightFit.IDEAL, ideal.fit)

        val acceptable = LuxMeterEngine.evaluateSpeciesFit(monstera, 150f)
        assertEquals(PlantLightFit.ACCEPTABLE, acceptable.fit)

        val tooDark = LuxMeterEngine.evaluateSpeciesFit(monstera, 35f)
        assertEquals(PlantLightFit.TOO_DARK, tooDark.fit)
        assertTrue(tooDark.advice.contains("brighter", ignoreCase = true))

        val tooBright = LuxMeterEngine.evaluateSpeciesFit(monstera, 1200f)
        assertEquals(PlantLightFit.TOO_BRIGHT, tooBright.fit)
        assertTrue(
            tooBright.advice.contains("sheer", ignoreCase = true) ||
                tooBright.advice.contains("scorch", ignoreCase = true),
        )
    }

    @Test
    fun sampleAccumulator_smoothsReadingsAppliesCalibrationAndTracksMinMax() {
        val accumulator = LuxMeterSampleAccumulator(windowSize = 4)
        accumulator.record(rawLux = 500f, calibrationFactor = 1.0f)
        accumulator.record(rawLux = 700f, calibrationFactor = 1.0f)
        val snapshot = accumulator.record(rawLux = 600f, calibrationFactor = 1.2f)

        assertEquals(720f, snapshot.calibratedLux, 0.1f)
        assertEquals(500f, snapshot.minRawLux, 0.1f)
        assertEquals(700f, snapshot.maxRawLux, 0.1f)
        assertTrue(snapshot.smoothedLux > 500f)
    }
}
