package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PlantLightFit
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import kotlinx.coroutines.flow.Flow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class LuxSensorReading(
    val rawLux: Float,
    val isSimulated: Boolean,
    val hasHardwareSensor: Boolean,
    val timestampMillis: Long,
)

interface LuxSensorSource {
    val readings: Flow<LuxSensorReading>
    val hasHardwareSensor: Boolean

    fun setSimulatedLux(lux: Float?)
}

data class SpeciesLightEvaluation(
    val speciesId: String,
    val fit: PlantLightFit,
    val advice: String,
    val deltaFootCandles: Int,
)

data class LuxSampleSnapshot(
    val rawLux: Float,
    val calibratedLux: Float,
    val smoothedLux: Float,
    val smoothedFootCandles: Float,
    val zone: LightZone,
    val minRawLux: Float,
    val maxRawLux: Float,
)

class LuxMeterSampleAccumulator(private val windowSize: Int = 6) {
    private val recentCalibrated = ArrayDeque<Float>()
    private var minRaw = Float.POSITIVE_INFINITY
    private var maxRaw = 0f

    @Synchronized
    fun record(rawLux: Float, calibrationFactor: Float = 1.0f): LuxSampleSnapshot {
        val safeRaw = if (rawLux.isFinite() && rawLux >= 0f) rawLux else 0f
        val safeFactor = if (calibrationFactor.isFinite()) calibrationFactor else 1.0f
        val clampedCalibration = safeFactor.coerceIn(0.5f, 2.0f)
        val calibrated = safeRaw * clampedCalibration

        minRaw = min(minRaw, safeRaw)
        maxRaw = max(maxRaw, safeRaw)

        if (recentCalibrated.size >= windowSize) {
            recentCalibrated.removeFirst()
        }
        recentCalibrated.addLast(calibrated)

        val smoothedLux = recentCalibrated.average().toFloat()
        val smoothedFc = LuxMeterEngine.luxToFootCandles(smoothedLux)
        return LuxSampleSnapshot(
            rawLux = safeRaw,
            calibratedLux = calibrated,
            smoothedLux = smoothedLux,
            smoothedFootCandles = smoothedFc,
            zone = LuxMeterEngine.classifyLightZone(smoothedFc),
            minRawLux = if (minRaw.isInfinite()) safeRaw else minRaw,
            maxRawLux = maxRaw,
        )
    }

    @Synchronized
    fun reset() {
        recentCalibrated.clear()
        minRaw = Float.POSITIVE_INFINITY
        maxRaw = 0f
    }
}

object LuxMeterEngine {
    const val LUX_PER_FOOT_CANDLE = 10.7639104f

    private fun sanitize(value: Float): Float = if (value.isFinite() && value >= 0f) value else 0f

    fun luxToFootCandles(lux: Float): Float = sanitize(lux) / LUX_PER_FOOT_CANDLE

    fun footCandlesToLux(footCandles: Float): Float = sanitize(footCandles) * LUX_PER_FOOT_CANDLE

    fun classifyLux(lux: Float): LightZone = classifyLightZone(luxToFootCandles(lux))

    fun classifyLightZone(footCandles: Float): LightZone {
        val fc = sanitize(footCandles)
        return when {
            fc < 75f -> LightZone.LOW
            fc < 250f -> LightZone.MEDIUM
            fc < 800f -> LightZone.BRIGHT_INDIRECT
            else -> LightZone.DIRECT
        }
    }

    fun evaluateSpeciesFit(species: PlantSpecies, measuredFootCandles: Float): SpeciesLightEvaluation {
        val safeFc = sanitize(measuredFootCandles)
        val fc = safeFc.roundToInt()
        val zone = classifyLightZone(safeFc)
        val idealLow = (species.idealFootCandles * 0.68f).roundToInt().coerceAtLeast(species.minFootCandles)
        val idealHigh = (species.idealFootCandles * 1.35f).roundToInt().coerceAtMost(species.maxFootCandles)

        return when {
            fc < species.minFootCandles -> {
                val deficit = species.minFootCandles - fc
                SpeciesLightEvaluation(
                    speciesId = species.id,
                    fit = PlantLightFit.TOO_DARK,
                    advice = "Move to a brighter spot (+$deficit fc needed for minimum growth).",
                    deltaFootCandles = -deficit,
                )
            }
            fc > species.maxFootCandles -> {
                val excess = fc - species.maxFootCandles
                SpeciesLightEvaluation(
                    speciesId = species.id,
                    fit = PlantLightFit.TOO_BRIGHT,
                    advice = "Add a sheer curtain or step back 1 m (-$excess fc avoids leaf scorch).",
                    deltaFootCandles = excess,
                )
            }
            fc in idealLow..idealHigh || zone == species.idealLightZone -> {
                SpeciesLightEvaluation(
                    speciesId = species.id,
                    fit = PlantLightFit.IDEAL,
                    advice = "Sweet spot for ${species.commonName} (${zone.label}).",
                    deltaFootCandles = fc - species.idealFootCandles,
                )
            }
            else -> {
                SpeciesLightEvaluation(
                    speciesId = species.id,
                    fit = PlantLightFit.ACCEPTABLE,
                    advice = "Within safe range (${species.minFootCandles}–${species.maxFootCandles} fc).",
                    deltaFootCandles = fc - species.idealFootCandles,
                )
            }
        }
    }

    fun evaluateOwnedPlantFit(plant: OwnedPlant, measuredFootCandles: Float): PlantLightFit {
        val measuredZone = classifyLightZone(measuredFootCandles)
        if (measuredZone == plant.idealLightZone) return PlantLightFit.IDEAL
        val diff = measuredZone.ordinal - plant.idealLightZone.ordinal
        return when {
            diff == -1 -> PlantLightFit.ACCEPTABLE
            diff <= -2 -> PlantLightFit.TOO_DARK
            diff == 1 -> PlantLightFit.ACCEPTABLE
            else -> PlantLightFit.TOO_BRIGHT
        }
    }
}
