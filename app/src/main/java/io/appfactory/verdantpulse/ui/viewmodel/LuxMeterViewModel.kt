package io.appfactory.verdantpulse.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.prefs.LightUnit
import io.appfactory.verdantpulse.domain.engine.LuxMeterEngine
import io.appfactory.verdantpulse.domain.engine.LuxMeterSampleAccumulator
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PlantLightFit
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class OwnedPlantLightMatch(val plant: OwnedPlant, val fit: PlantLightFit)

data class LuxMeterUiState(
    val lux: Float = 2_850f,
    val footCandles: Float = 264.8f,
    val zone: LightZone = LightZone.BRIGHT_INDIRECT,
    val minLux: Float = 2_850f,
    val maxLux: Float = 2_850f,
    val isSimulated: Boolean = true,
    val simulatedPresetLux: Float? = null,
    val preferredLightUnit: LightUnit = LightUnit.FOOT_CANDLES,
    val hasHardwareSensor: Boolean = false,
    val calibrationFactor: Float = 1.0f,
    val ownedMatches: List<OwnedPlantLightMatch> = emptyList(),
    val matchingSpecies: List<PlantSpecies> = emptyList(),
    val rooms: List<RoomMicroclimate> = emptyList(),
    val feedbackMessage: String? = null,
)

class LuxMeterViewModel(private val container: AppContainer) : ViewModel() {
    private val appContext = container.appContext
    private val accumulator = LuxMeterSampleAccumulator(windowSize = 5)
    private val feedback = MutableStateFlow<String?>(null)
    private val simulatedPreset = MutableStateFlow<Float?>(null)

    private val contextDataFlow =
        combine(
            container.conservatoryRepository.plants,
            container.speciesRepository.allSpecies,
            container.roomRepository.rooms,
        ) { plants, species, rooms ->
            Triple(plants, species, rooms)
        }

    private val calibrationFlow =
        container.userPreferencesRepository.preferences
            .map { it.luxCalibrationFactor }
            .distinctUntilChanged()

    // Only sensor readings and calibration changes feed the rolling accumulator;
    // UI feedback/room/plant emissions must never re-record stale readings.
    private val smoothedReadingFlow =
        combine(container.luxSensorSource.readings, calibrationFlow) { reading, calibration ->
            accumulator.record(reading.rawLux, calibration) to reading
        }

    val uiState: StateFlow<LuxMeterUiState> =
        combine(
            smoothedReadingFlow,
            container.userPreferencesRepository.preferences,
            contextDataFlow,
            combine(feedback, simulatedPreset) { msg, preset -> msg to preset },
        ) { (snapshot, reading), prefs, (plants, species, rooms), (message, preset) ->
            val ownedMatches =
                plants.map { plant ->
                    OwnedPlantLightMatch(
                        plant = plant,
                        fit = LuxMeterEngine.evaluateOwnedPlantFit(plant, snapshot.smoothedFootCandles),
                    )
                }
            val topSpecies =
                species
                    .filter { sp ->
                        LuxMeterEngine.evaluateSpeciesFit(sp, snapshot.smoothedFootCandles).fit == PlantLightFit.IDEAL
                    }.take(8)
            LuxMeterUiState(
                lux = snapshot.smoothedLux,
                footCandles = snapshot.smoothedFootCandles,
                zone = snapshot.zone,
                minLux = snapshot.minRawLux,
                maxLux = snapshot.maxRawLux,
                isSimulated = reading.isSimulated,
                simulatedPresetLux = if (reading.isSimulated) preset else null,
                preferredLightUnit = prefs.preferredLightUnit,
                hasHardwareSensor = reading.hasHardwareSensor,
                calibrationFactor = prefs.luxCalibrationFactor,
                ownedMatches = ownedMatches,
                matchingSpecies = topSpecies,
                rooms = rooms,
                feedbackMessage = message,
            )
        }.catch { err ->
            if (err is CancellationException) throw err
            emit(LuxMeterUiState(hasHardwareSensor = container.luxSensorSource.hasHardwareSensor))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = LuxMeterUiState(hasHardwareSensor = container.luxSensorSource.hasHardwareSensor),
        )

    fun setSimulatedLux(lux: Float?) {
        accumulator.reset()
        val safeLux = lux?.takeIf { it.isFinite() && it >= 0f }
        container.luxSensorSource.setSimulatedLux(safeLux)
        simulatedPreset.value = safeLux
        feedback.value =
            if (safeLux == null) {
                appContext.getString(R.string.lux_feedback_live)
            } else {
                appContext.getString(R.string.lux_feedback_simulated, safeLux.roundToInt())
            }
    }

    fun setCalibrationFactor(factor: Float) {
        viewModelScope.launch {
            try {
                container.userPreferencesRepository.setLuxCalibrationFactor(factor)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                feedback.value = appContext.getString(R.string.lux_error_calibration)
            }
        }
    }

    fun saveReadingToRoom(roomId: String, roomName: String) {
        val rawLux = uiState.value.lux
        val currentLux = if (rawLux.isFinite() && rawLux >= 0f) rawLux else 0f
        viewModelScope.launch {
            try {
                container.roomRepository.updateRoomLux(roomId, currentLux)
                feedback.value =
                    appContext.getString(R.string.lux_feedback_saved_room, currentLux.roundToInt(), roomName)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                feedback.value = appContext.getString(R.string.lux_error_save_room, roomName)
            }
        }
    }

    fun clearFeedback() {
        feedback.value = null
    }
}
