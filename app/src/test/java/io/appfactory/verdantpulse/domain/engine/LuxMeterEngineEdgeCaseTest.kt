package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PlantLightFit
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.SubstrateType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LuxMeterEngineEdgeCaseTest {
    @Test
    fun nonFiniteAndExtremeLuxValues_neverProduceNaNOrCrash() {
        assertEquals(0f, LuxMeterEngine.luxToFootCandles(Float.NaN), 0.001f)
        assertEquals(0f, LuxMeterEngine.luxToFootCandles(Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(0f, LuxMeterEngine.luxToFootCandles(Float.NEGATIVE_INFINITY), 0.001f)
        assertEquals(LightZone.LOW, LuxMeterEngine.classifyLightZone(Float.NaN))
        assertEquals(LightZone.DIRECT, LuxMeterEngine.classifyLux(100_000f))
    }

    @Test
    fun sampleAccumulator_clampsCalibrationAndHandlesReset() {
        val acc = LuxMeterSampleAccumulator(windowSize = 3)
        val snapLow = acc.record(rawLux = 1_000f, calibrationFactor = 0.1f)
        assertEquals(500f, snapLow.calibratedLux, 0.1f)

        val snapHigh = acc.record(rawLux = Float.NaN, calibrationFactor = 9.0f)
        assertFalse(snapHigh.smoothedLux.isNaN())
        assertEquals(0f, snapHigh.rawLux, 0.001f)

        acc.reset()
        val afterReset = acc.record(rawLux = 2_000f, calibrationFactor = 1.0f)
        assertEquals(2_000f, afterReset.minRawLux, 0.1f)
        assertEquals(2_000f, afterReset.maxRawLux, 0.1f)
    }

    @Test
    fun evaluateSpeciesFit_sanitizesNaNAndInfinityBeforeRounding() {
        val species =
            PlantSpecies(
                id = "sp-test",
                commonName = "Test Fern",
                botanicalName = "Nephrolepis exaltata",
                family = "Nephrolepidaceae",
                idealLightZone = LightZone.MEDIUM,
                acceptedLightZones = listOf(LightZone.MEDIUM),
                minFootCandles = 80,
                idealFootCandles = 180,
                maxFootCandles = 350,
                baseWateringDays = 5,
                soilDrynessRule = "Top inch moist",
                idealHumidityMin = 50,
                idealHumidityMax = 75,
                mistingBeneficial = true,
                petSafe = true,
                toxicityNote = "Non-toxic",
                dormancySensitive = false,
                recommendedSubstrate = SubstrateType.MOISTURE_RETENTIVE,
                fertilizerCycleDaysActive = 28,
                npkRatioHint = "3-1-2",
                repotCycleMonths = 12,
                difficulty = "Easy",
                careNotes = "Indirect light.",
            )

        val nanEval = LuxMeterEngine.evaluateSpeciesFit(species, Float.NaN)
        assertEquals(PlantLightFit.TOO_DARK, nanEval.fit)
        assertEquals(-80, nanEval.deltaFootCandles)

        val posInfEval = LuxMeterEngine.evaluateSpeciesFit(species, Float.POSITIVE_INFINITY)
        assertEquals(PlantLightFit.TOO_DARK, posInfEval.fit)
        assertEquals(-80, posInfEval.deltaFootCandles)

        val negInfEval = LuxMeterEngine.evaluateSpeciesFit(species, Float.NEGATIVE_INFINITY)
        assertEquals(PlantLightFit.TOO_DARK, negInfEval.fit)
        assertEquals(-80, negInfEval.deltaFootCandles)
    }
}
