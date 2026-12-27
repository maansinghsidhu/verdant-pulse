package io.appfactory.verdantpulse.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.R
import io.appfactory.verdantpulse.data.prefs.UserPreferences
import io.appfactory.verdantpulse.data.repository.AddPlantRequest
import io.appfactory.verdantpulse.data.repository.PlantWithCadence
import io.appfactory.verdantpulse.domain.engine.EvapotranspirationCalculator
import io.appfactory.verdantpulse.domain.model.CareLogEntry
import io.appfactory.verdantpulse.domain.model.CareUrgency
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AppTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ConservatoryUiState(
    val isLoading: Boolean = true,
    val careQueue: List<PlantWithCadence> = emptyList(),
    val dueCount: Int = 0,
    val rooms: List<RoomMicroclimate> = emptyList(),
    val allSpecies: List<PlantSpecies> = emptyList(),
    val recentLogs: List<CareLogEntry> = emptyList(),
    val activeSeason: Season = Season.SPRING,
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val bannerMessage: String? = null,
)

class ConservatoryViewModel(private val container: AppContainer) : ViewModel() {
    private val appContext = container.appContext
    private val bannerMessage = MutableStateFlow<String?>(null)
    private val inFlightKeys = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            try {
                container.warmUpOfflineData()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                bannerMessage.value = appContext.getString(R.string.care_error_init)
            }
        }
    }

    private val coreDataFlow =
        combine(
            container.conservatoryRepository.plants,
            container.roomRepository.rooms,
            container.speciesRepository.allSpecies,
            container.conservatoryRepository.recentCareLogs,
        ) { plants, rooms, species, logs ->
            CoreConservatoryBundle(plants, rooms, species, logs)
        }

    val uiState: StateFlow<ConservatoryUiState> =
        combine(
            coreDataFlow,
            container.userPreferencesRepository.preferences,
            container.entitlementRepository.tier,
            bannerMessage,
        ) { core, prefs, tier, message ->
            val season =
                prefs.seasonOverride
                    ?: EvapotranspirationCalculator.seasonForDate(LocalDate.now(), prefs.southernHemisphere)
            val queue = container.conservatoryRepository.buildCareQueue(core.plants, core.rooms, season)
            val due =
                queue.count {
                    it.cadence.urgency == CareUrgency.OVERDUE || it.cadence.urgency == CareUrgency.DUE_TODAY
                }
            ConservatoryUiState(
                isLoading = false,
                careQueue = queue,
                dueCount = due,
                rooms = core.rooms,
                allSpecies = core.species,
                recentLogs = core.logs,
                activeSeason = season,
                preferences = prefs,
                tier = tier,
                bannerMessage = message,
            )
        }.catch { err ->
            if (err is CancellationException) throw err
            emit(ConservatoryUiState(isLoading = false, bannerMessage = appContext.getString(R.string.care_error_init)))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ConservatoryUiState(),
        )

    fun markWatered(plantId: String, plantName: String) {
        launchMutation("water:$plantId", appContext.getString(R.string.care_error_water, plantName)) {
            container.careActionRepository.markWatered(plantId)
            bannerMessage.value = appContext.getString(R.string.care_banner_watered, plantName)
        }
    }

    fun markMisted(plantId: String, plantName: String) {
        launchMutation("mist:$plantId", appContext.getString(R.string.care_error_mist, plantName)) {
            container.careActionRepository.markMisted(plantId)
            bannerMessage.value = appContext.getString(R.string.care_banner_misted, plantName)
        }
    }

    fun snoozePlant(plantId: String, plantName: String, days: Int = 2) {
        launchMutation("snooze:$plantId", appContext.getString(R.string.care_error_snooze, plantName)) {
            container.careActionRepository.snoozePlant(plantId, days)
            bannerMessage.value = appContext.getString(R.string.care_banner_snoozed, plantName, days)
        }
    }

    fun addPlant(request: AddPlantRequest) {
        launchMutation("add_plant", appContext.getString(R.string.care_error_add)) {
            val saved = container.conservatoryRepository.addPlantFromSpecies(request)
            bannerMessage.value = appContext.getString(R.string.care_banner_added, saved.nickname)
        }
    }

    fun deletePlant(plantId: String, plantName: String) {
        launchMutation("delete:$plantId", appContext.getString(R.string.care_error_remove, plantName)) {
            container.conservatoryRepository.deletePlant(plantId)
            bannerMessage.value = appContext.getString(R.string.care_banner_removed, plantName)
        }
    }

    fun restoreStarterSample() {
        launchMutation("restore_starter", appContext.getString(R.string.care_error_restore)) {
            container.conservatoryRepository.restoreStarterSample()
            bannerMessage.value = appContext.getString(R.string.care_banner_restored)
        }
    }

    fun clearBanner() {
        bannerMessage.value = null
    }

    private fun launchMutation(key: String, errorMessage: String, block: suspend () -> Unit) {
        if (!inFlightKeys.add(key)) return
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                bannerMessage.value = errorMessage
            } finally {
                inFlightKeys.remove(key)
            }
        }
    }
}

private data class CoreConservatoryBundle(
    val plants: List<io.appfactory.verdantpulse.domain.model.OwnedPlant>,
    val rooms: List<RoomMicroclimate>,
    val species: List<PlantSpecies>,
    val logs: List<CareLogEntry>,
)
