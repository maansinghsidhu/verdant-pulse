package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.LightZone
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
}
