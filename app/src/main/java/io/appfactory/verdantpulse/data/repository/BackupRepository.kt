package io.appfactory.verdantpulse.data.repository

import io.appfactory.verdantpulse.data.local.VerdantPulseDatabase
import io.appfactory.verdantpulse.data.local.entity.toDomain
import io.appfactory.verdantpulse.data.local.entity.toEntity
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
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
        val plants = database.ownedPlantDao().getAllSnapshot().map { it.toDomain() }
        val payload =
            VerdantPulseBackup(
                schemaVersion = 1,
                exportedAtEpochMillis = clockMillis(),
                plants = plants,
                rooms = database.roomMicroclimateDao().getAllSnapshot().map { it.toDomain() },
                careLogs = database.careLogDao().getAllSnapshot().map { it.toDomain() },
                propagations = database.propagationProjectDao().getAllSnapshot().map { it.toDomain() },
                milestones = database.growthMilestoneDao().getAllSnapshot().map { it.toDomain() },
            )
        json.encodeToString(payload) to plants.size
    }

    suspend fun restoreBackupJson(rawJson: String, replaceExisting: Boolean = true): Result<VerdantPulseBackup> =
        withContext(Dispatchers.IO) {
            runCatching {
                val backup = json.decodeFromString<VerdantPulseBackup>(rawJson)
                require(backup.schemaVersion >= 1) { "Unsupported backup schema version: ${backup.schemaVersion}" }
                if (replaceExisting) {
                    database.growthMilestoneDao().deleteAll()
                    database.propagationProjectDao().deleteAll()
                    database.careLogDao().deleteAll()
                    database.ownedPlantDao().deleteAll()
                    database.roomMicroclimateDao().deleteAll()
                }
                database.roomMicroclimateDao().upsertAll(backup.rooms.map { it.toEntity() })
                database.ownedPlantDao().upsertAll(backup.plants.map { it.toEntity() })
                database.careLogDao().insertAll(backup.careLogs.map { it.toEntity() })
                database.propagationProjectDao().upsertAll(backup.propagations.map { it.toEntity() })
                database.growthMilestoneDao().upsertAll(backup.milestones.map { it.toEntity() })
                preferencesRepository.markStarterSeeded(true)
                backup
            }
        }
}
