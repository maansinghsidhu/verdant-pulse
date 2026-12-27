package io.appfactory.verdantpulse.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import io.appfactory.verdantpulse.domain.engine.LuxSensorReading
import io.appfactory.verdantpulse.domain.engine.LuxSensorSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Ambient light sensor source backed by Android `Sensor.TYPE_LIGHT`.
 * Falls back gracefully to a gentle ambient baseline when no hardware light sensor exists
 * (e.g., certain emulators) and supports deterministic [setSimulatedLux] overrides for calibration & QA.
 */
class AndroidLuxSensorSource(context: Context) : LuxSensorSource {
    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    override val hasHardwareSensor: Boolean = lightSensor != null

    private val simulatedLux = MutableStateFlow<Float?>(null)

    private val hardwareOrFallbackFlow: Flow<Float> =
        if (lightSensor != null && sensorManager != null) {
            callbackFlow {
                trySend(DEFAULT_INDOOR_LUX)
                val listener =
                    object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent?) {
                            val lux = event?.values?.firstOrNull() ?: return
                            if (lux.isFinite() && lux >= 0f) {
                                trySend(lux)
                            }
                        }

                        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                    }
                sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_UI)
                awaitClose { sensorManager.unregisterListener(listener) }
            }
        } else {
            flow {
                emit(DEFAULT_INDOOR_LUX)
                var step = 0
                while (true) {
                    delay(FALLBACK_EMIT_MS)
                    step = (step + 1) % FALLBACK_WAVE.size
                    emit(FALLBACK_WAVE[step])
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val readings: Flow<LuxSensorReading> =
        simulatedLux.flatMapLatest { overrideLux ->
            if (overrideLux != null) {
                flowOf(
                    LuxSensorReading(
                        rawLux = sanitizeLux(overrideLux),
                        isSimulated = true,
                        hasHardwareSensor = hasHardwareSensor,
                        timestampMillis = System.currentTimeMillis(),
                    ),
                )
            } else {
                hardwareOrFallbackFlow.map { liveLux ->
                    LuxSensorReading(
                        rawLux = sanitizeLux(liveLux),
                        isSimulated = !hasHardwareSensor,
                        hasHardwareSensor = hasHardwareSensor,
                        timestampMillis = System.currentTimeMillis(),
                    )
                }
            }
        }

    override fun setSimulatedLux(lux: Float?) {
        simulatedLux.value = lux?.takeIf { it.isFinite() }?.coerceAtLeast(0f)
    }

    private fun sanitizeLux(value: Float): Float = if (value.isFinite() && value >= 0f) value else 0f

    private companion object {
        const val DEFAULT_INDOOR_LUX = 2_850f
        const val FALLBACK_EMIT_MS = 1_200L
        val FALLBACK_WAVE = floatArrayOf(2_850f, 2_910f, 2_880f, 2_820f, 2_870f)
    }
}
