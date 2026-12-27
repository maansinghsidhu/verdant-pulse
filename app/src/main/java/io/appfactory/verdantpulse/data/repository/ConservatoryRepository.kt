package io.appfactory.verdantpulse.data.repository

import io.appfactory.verdantpulse.data.local.dao.CareLogDao
import io.appfactory.verdantpulse.data.local.dao.OwnedPlantDao
import io.appfactory.verdantpulse.data.local.dao.RoomMicroclimateDao
import io.appfactory.verdantpulse.data.local.entity.toDomain
import io.appfactory.verdantpulse.data.local.entity.toEntity
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.seed.StarterConservatoryData
import io.appfactory.verdantpulse.domain.engine.EvapotranspirationCalculator
import io.appfactory.verdantpulse.domain.engine.LuxMeterEngine
import io.appfactory.verdantpulse.domain.engine.WateringCadencePlan
import io.appfactory.verdantpulse.domain.model.CareLogEntry
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.SubstrateType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

data class PlantWithCadence(val plant: OwnedPlant, val cadence: WateringCadencePlan, val room: RoomMicroclimate?)

data class AddPlantRequest(
    val nickname: String,
    val species: PlantSpecies?,
    val customBotanicalName: String = "",
    val room: RoomMicroclimate,
    val potMaterial: PotMaterial,
    val potSize: PotSize,
    val substrate: SubstrateType,
    val baseWateringDays: Int,
    val mistingEnabled: Boolean,
    val customNotes: String = "",
)

@Suppress("LongParameterList")
class ConservatoryRepository(
    private val plantDao: OwnedPlantDao,
    private val roomDao: RoomMicroclimateDao,
    private val careLogDao: CareLogDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val clockEpochDay: () -> Long = { LocalDate.now().toEpochDay() },
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
) {
    val plants: Flow<List<OwnedPlant>> =
        plantDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    val recentCareLogs: Flow<List<CareLogEntry>> =
        careLogDao.observeRecent().map { entities -> entities.map { it.toDomain() } }

    suspend fun ensureStarterDataIfNeeded() {
        withContext(Dispatchers.IO) {
            val prefs = preferencesRepository.preferences.first()
            if (prefs.starterSeeded) return@withContext
            seedConservatory()
        }
    }

    suspend fun restoreStarterSample() {
        withContext(Dispatchers.IO) {
            seedConservatory()
        }
    }

    private suspend fun seedConservatory() {
        val today = clockEpochDay()
        val now = clockMillis()
        runInTransaction {
            if (roomDao.count() == 0) {
                roomDao.upsertAll(StarterConservatoryData.starterRooms(now).map { it.toEntity() })
            }
            if (plantDao.count() == 0) {
                plantDao.upsertAll(StarterConservatoryData.starterPlants(today, now).map { it.toEntity() })
                careLogDao.insertAll(StarterConservatoryData.starterCareLogs(today, now).map { it.toEntity() })
            }
        }
        preferencesRepository.markStarterSeeded(true)
    }

    fun buildCareQueue(
        plants: List<OwnedPlant>,
        rooms: List<RoomMicroclimate>,
        season: Season,
        todayEpochDay: Long = clockEpochDay(),
    ): List<PlantWithCadence> {
        val roomMap = rooms.associateBy { it.id }
        return plants
            .map { plant ->
                val room = roomMap[plant.roomId]
                val cadence = EvapotranspirationCalculator.computeWateringCadence(plant, season, room, todayEpochDay)
                PlantWithCadence(plant = plant, cadence = cadence, room = room)
            }.sortedWith(
                compareBy<PlantWithCadence> { it.cadence.daysUntilDue }
                    .thenBy { it.plant.nickname },
            )
    }

    suspend fun addPlantFromSpecies(request: AddPlantRequest): OwnedPlant = withContext(Dispatchers.IO) {
        val plant = buildOwnedPlant(request, clockEpochDay(), clockMillis())
        plantDao.upsert(plant.toEntity())
        plant
    }

    private fun buildOwnedPlant(request: AddPlantRequest, today: Long, now: Long): OwnedPlant {
        val sp = request.species
        val cleanNickname = request.nickname.trim().ifBlank { sp?.commonName ?: "New Plant" }
        val roomLightZone = LuxMeterEngine.classifyLightZone(request.room.measuredFootCandles)
        return OwnedPlant(
            id = "plant-${UUID.randomUUID()}",
            nickname = cleanNickname,
            speciesId = sp?.id,
            commonName = sp?.commonName ?: cleanNickname,
            botanicalName = sp?.botanicalName ?: request.customBotanicalName.trim().ifBlank { "Cultivar" },
            roomId = request.room.id,
            roomName = request.room.name,
            potMaterial = request.potMaterial,
            potSize = request.potSize,
            substrate = request.substrate,
            baseWateringDays = request.baseWateringDays.coerceIn(2, 45),
            mistingEnabled = request.mistingEnabled,
            mistingIntervalDays = if (sp?.mistingBeneficial == true) 2 else 4,
            idealLightZone = sp?.idealLightZone ?: roomLightZone,
            idealHumidityMin = sp?.idealHumidityMin ?: 45,
            petSafe = sp?.petSafe ?: true,
            dormancyAutoPause = sp?.dormancySensitive ?: true,
            fertilizerCycleDays = sp?.fertilizerCycleDaysActive ?: 28,
            npkRatioHint = sp?.npkRatioHint ?: "3-1-2 balanced",
            repotCycleMonths = sp?.repotCycleMonths ?: 18,
            lastWateredEpochDay = today,
            lastMistedEpochDay = if (request.mistingEnabled) today else null,
            lastFertilizedEpochDay = today,
            lastRepottedEpochDay = today,
            snoozedUntilEpochDay = null,
            soilDrynessRule = sp?.soilDrynessRule ?: "Top 2 inches dry",
            customNotes = request.customNotes.trim(),
            photoUri = null,
            createdAtEpochMillis = now,
        )
    }

    suspend fun updatePlant(plant: OwnedPlant) {
        withContext(Dispatchers.IO) {
            plantDao.upsert(plant.toEntity())
        }
    }

    suspend fun deletePlant(plantId: String) {
        withContext(Dispatchers.IO) {
            runInTransaction {
                careLogDao.deleteForPlant(plantId)
                plantDao.deleteById(plantId)
            }
        }
    }
}
