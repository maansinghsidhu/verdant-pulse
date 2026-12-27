package io.appfactory.verdantpulse.data.repository

import androidx.room.withTransaction
import io.appfactory.verdantpulse.data.local.VerdantPulseDatabase
import io.appfactory.verdantpulse.data.local.entity.toDomain
import io.appfactory.verdantpulse.data.local.entity.toEntity
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.domain.engine.LuxMeterEngine
import io.appfactory.verdantpulse.domain.model.CareLogEntry
import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PropagationProject
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.VerdantPulseBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupRepository(
    private val database: VerdantPulseDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    suspend fun exportBackupJson(): String = exportBackupWithCount().first

    suspend fun exportBackupWithCount(): Pair<String, Int> = withContext(Dispatchers.IO) {
        database.withTransaction {
            val plants = database.ownedPlantDao().getAllSnapshot().map { it.toDomain() }
            val payload =
                VerdantPulseBackup(
                    schemaVersion = CURRENT_SCHEMA_VERSION,
                    exportedAtEpochMillis = clockMillis(),
                    plants = plants,
                    rooms = database.roomMicroclimateDao().getAllSnapshot().map { it.toDomain() },
                    careLogs = database.careLogDao().getAllSnapshot().map { it.toDomain() },
                    propagations = database.propagationProjectDao().getAllSnapshot().map { it.toDomain() },
                    milestones = database.growthMilestoneDao().getAllSnapshot().map { it.toDomain() },
                )
            json.encodeToString(payload) to plants.size
        }
    }

    suspend fun restoreBackupJson(rawJson: String, replaceExisting: Boolean = true): Result<VerdantPulseBackup> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(rawJson.isNotBlank()) { "Backup JSON is empty." }
                require(rawJson.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) {
                    "Backup payload exceeds the maximum allowed size."
                }
                val parsed = json.decodeFromString<VerdantPulseBackup>(rawJson)
                require(parsed.schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
                    "Unsupported backup schema version: ${parsed.schemaVersion}"
                }
                val sanitized = sanitizeAndValidate(parsed)

                database.withTransaction {
                    if (replaceExisting) {
                        database.growthMilestoneDao().deleteAll()
                        database.propagationProjectDao().deleteAll()
                        database.careLogDao().deleteAll()
                        database.ownedPlantDao().deleteAll()
                        database.roomMicroclimateDao().deleteAll()
                    }
                    database.roomMicroclimateDao().upsertAll(sanitized.rooms.map { it.toEntity() })
                    database.ownedPlantDao().upsertAll(sanitized.plants.map { it.toEntity() })
                    database.careLogDao().insertAll(sanitized.careLogs.map { it.toEntity() })
                    database.propagationProjectDao().upsertAll(sanitized.propagations.map { it.toEntity() })
                    database.growthMilestoneDao().upsertAll(sanitized.milestones.map { it.toEntity() })
                }
                preferencesRepository.markStarterSeeded(true)
                sanitized
            }
        }

    private fun sanitizeAndValidate(backup: VerdantPulseBackup): VerdantPulseBackup {
        require(backup.rooms.size <= MAX_ITEMS_PER_COLLECTION) { "Too many rooms in backup." }
        require(backup.plants.size <= MAX_ITEMS_PER_COLLECTION) { "Too many plants in backup." }
        require(backup.careLogs.size <= MAX_ITEMS_PER_COLLECTION) { "Too many care logs in backup." }
        require(backup.propagations.size <= MAX_ITEMS_PER_COLLECTION) { "Too many propagations in backup." }
        require(backup.milestones.size <= MAX_ITEMS_PER_COLLECTION) { "Too many milestones in backup." }

        return backup.copy(
            exportedAtEpochMillis = backup.exportedAtEpochMillis.coerceAtLeast(0L),
            rooms = backup.rooms.map(::sanitizeRoom),
            plants = backup.plants.map(::sanitizePlant),
            careLogs = backup.careLogs.map(::sanitizeCareLog),
            propagations = backup.propagations.map(::sanitizePropagation),
            milestones = backup.milestones.map(::sanitizeMilestone),
        )
    }

    private fun sanitizeRoom(room: RoomMicroclimate): RoomMicroclimate {
        val id = room.id.trim()
        require(id.isNotEmpty()) { "Room ID cannot be blank." }
        val safeLux = sanitizeFiniteNonNegative(room.measuredLux, MAX_LUX)
        return room.copy(
            id = id.take(MAX_ID_LEN),
            name = room.name.trim().ifBlank { "Greenhouse Room" }.take(MAX_NAME_LEN),
            measuredLux = safeLux,
            measuredFootCandles = LuxMeterEngine.luxToFootCandles(safeLux),
            humidityPercent = room.humidityPercent.coerceIn(10, 99),
            tempCelsius = sanitizeFiniteRange(room.tempCelsius, 5f, 45f, 22f),
            lastMeasuredEpochMillis = room.lastMeasuredEpochMillis.coerceAtLeast(0L),
        )
    }

    private fun sanitizePlant(plant: OwnedPlant): OwnedPlant {
        val id = plant.id.trim()
        val roomId = plant.roomId.trim()
        require(id.isNotEmpty()) { "Plant ID cannot be blank." }
        require(roomId.isNotEmpty()) { "Plant room ID cannot be blank." }
        return plant.copy(
            id = id.take(MAX_ID_LEN),
            nickname = plant.nickname.trim().ifBlank { "Houseplant" }.take(MAX_NAME_LEN),
            speciesId = plant.speciesId?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_ID_LEN),
            commonName = plant.commonName.trim().ifBlank { "Houseplant" }.take(MAX_NAME_LEN),
            botanicalName = plant.botanicalName.trim().take(120),
            roomId = roomId.take(MAX_ID_LEN),
            roomName = plant.roomName.trim().ifBlank { "Greenhouse" }.take(MAX_NAME_LEN),
            baseWateringDays = plant.baseWateringDays.coerceIn(2, 45),
            mistingIntervalDays = plant.mistingIntervalDays.coerceIn(1, 30),
            idealHumidityMin = plant.idealHumidityMin.coerceIn(10, 95),
            fertilizerCycleDays = plant.fertilizerCycleDays.coerceIn(7, 180),
            npkRatioHint = plant.npkRatioHint.trim().take(40),
            repotCycleMonths = plant.repotCycleMonths.coerceIn(3, 60),
            lastWateredEpochDay = clampEpochDay(plant.lastWateredEpochDay),
            lastMistedEpochDay = plant.lastMistedEpochDay?.let(::clampEpochDay),
            lastFertilizedEpochDay = plant.lastFertilizedEpochDay?.let(::clampEpochDay),
            lastRepottedEpochDay = clampEpochDay(plant.lastRepottedEpochDay),
            snoozedUntilEpochDay = plant.snoozedUntilEpochDay?.let(::clampEpochDay),
            soilDrynessRule = plant.soilDrynessRule.trim().take(120),
            customNotes = plant.customNotes.trim().take(1_000),
            photoUri = sanitizeSafeMediaUri(plant.photoUri),
            createdAtEpochMillis = plant.createdAtEpochMillis.coerceAtLeast(0L),
        )
    }

    private fun sanitizeCareLog(entry: CareLogEntry): CareLogEntry {
        val id = entry.id.trim()
        val plantId = entry.plantId.trim()
        require(id.isNotEmpty()) { "Care log ID cannot be blank." }
        require(plantId.isNotEmpty()) { "Care log plant ID cannot be blank." }
        return entry.copy(
            id = id.take(MAX_ID_LEN),
            plantId = plantId.take(MAX_ID_LEN),
            plantName = entry.plantName.trim().ifBlank { "Houseplant" }.take(MAX_NAME_LEN),
            timestampEpochMillis = entry.timestampEpochMillis.coerceAtLeast(0L),
            epochDay = clampEpochDay(entry.epochDay),
            note = entry.note.trim().take(500),
        )
    }

    private fun sanitizePropagation(project: PropagationProject): PropagationProject {
        val id = project.id.trim()
        require(id.isNotEmpty()) { "Propagation project ID cannot be blank." }
        return project.copy(
            id = id.take(MAX_ID_LEN),
            plantId = project.plantId?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_ID_LEN),
            title = project.title.trim().ifBlank { "Cutting" }.take(MAX_NAME_LEN),
            speciesName = project.speciesName.trim().take(MAX_NAME_LEN),
            startedEpochDay = clampEpochDay(project.startedEpochDay),
            targetRootLengthMm = project.targetRootLengthMm.coerceIn(15, 200),
            notes = project.notes.trim().take(1_000),
        )
    }

    private fun sanitizeMilestone(entry: GrowthMilestoneEntry): GrowthMilestoneEntry {
        val id = entry.id.trim()
        val projectId = entry.projectId.trim()
        require(id.isNotEmpty()) { "Milestone ID cannot be blank." }
        require(projectId.isNotEmpty()) { "Milestone project ID cannot be blank." }
        return entry.copy(
            id = id.take(MAX_ID_LEN),
            projectId = projectId.take(MAX_ID_LEN),
            recordedEpochDay = clampEpochDay(entry.recordedEpochDay),
            rootLengthMm = entry.rootLengthMm.coerceIn(0, 1_000),
            leafCount = entry.leafCount.coerceIn(0, 500),
            photoUri = sanitizeSafeMediaUri(entry.photoUri),
            caption = entry.caption.trim().take(240),
        )
    }

    private fun clampEpochDay(epochDay: Long): Long = epochDay.coerceIn(MIN_EPOCH_DAY, MAX_EPOCH_DAY)

    private fun sanitizeSafeMediaUri(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() }?.take(512) ?: return null
        val lower = trimmed.lowercase()
        return trimmed.takeIf { lower.startsWith("content://") || lower.startsWith("file://") }
    }

    private fun sanitizeFiniteNonNegative(value: Float, max: Float): Float =
        if (value.isFinite() && value >= 0f) value.coerceAtMost(max) else 0f

    private fun sanitizeFiniteRange(value: Float, min: Float, max: Float, fallback: Float): Float =
        if (value.isFinite()) value.coerceIn(min, max) else fallback

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_BACKUP_BYTES = 2 * 1024 * 1024
        const val MAX_ITEMS_PER_COLLECTION = 10_000
        private const val MAX_LUX = 200_000f
        private const val MAX_ID_LEN = 128
        private const val MAX_NAME_LEN = 80
        private const val MIN_EPOCH_DAY = -100_000L
        private const val MAX_EPOCH_DAY = 100_000L
    }
}
