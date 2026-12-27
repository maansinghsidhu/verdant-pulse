package io.appfactory.verdantpulse.data.repository

import io.appfactory.verdantpulse.data.local.dao.CareLogDao
import io.appfactory.verdantpulse.data.local.dao.OwnedPlantDao
import io.appfactory.verdantpulse.data.local.entity.toEntity
import io.appfactory.verdantpulse.domain.model.CareActionType
import io.appfactory.verdantpulse.domain.model.CareLogEntry
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.SubstrateType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

data class RepotPlantRequest(
    val plantId: String,
    val newPotSize: PotSize? = null,
    val newPotMaterial: PotMaterial? = null,
    val newSubstrate: SubstrateType? = null,
)

class CareActionRepository(
    private val plantDao: OwnedPlantDao,
    private val careLogDao: CareLogDao,
    private val clockEpochDay: () -> Long = { LocalDate.now().toEpochDay() },
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
) {
    suspend fun markWatered(plantId: String, note: String = "Watered cleanly") {
        withContext(Dispatchers.IO) {
            runInTransaction {
                val entity = plantDao.getById(plantId) ?: return@runInTransaction
                val today = clockEpochDay()
                val updated =
                    entity.copy(
                        lastWateredEpochDay = today,
                        snoozedUntilEpochDay = null,
                    )
                plantDao.upsert(updated)
                logCareAction(updated.id, updated.nickname, CareActionType.WATERED, today, note)
            }
        }
    }

    suspend fun markMisted(plantId: String) {
        withContext(Dispatchers.IO) {
            runInTransaction {
                val entity = plantDao.getById(plantId) ?: return@runInTransaction
                val today = clockEpochDay()
                plantDao.upsert(entity.copy(lastMistedEpochDay = today))
                logCareAction(entity.id, entity.nickname, CareActionType.MISTED, today, "Foliage misted")
            }
        }
    }

    suspend fun markFertilized(plantId: String, note: String = "Applied balanced NPK") {
        withContext(Dispatchers.IO) {
            runInTransaction {
                val entity = plantDao.getById(plantId) ?: return@runInTransaction
                val today = clockEpochDay()
                plantDao.upsert(entity.copy(lastFertilizedEpochDay = today))
                logCareAction(entity.id, entity.nickname, CareActionType.FERTILIZED, today, note)
            }
        }
    }

    suspend fun markRepotted(request: RepotPlantRequest) {
        withContext(Dispatchers.IO) {
            runInTransaction {
                val entity = plantDao.getById(request.plantId) ?: return@runInTransaction
                val today = clockEpochDay()
                val updated =
                    entity.copy(
                        lastRepottedEpochDay = today,
                        potSize = request.newPotSize ?: entity.potSize,
                        potMaterial = request.newPotMaterial ?: entity.potMaterial,
                        substrate = request.newSubstrate ?: entity.substrate,
                    )
                plantDao.upsert(updated)
                logCareAction(
                    updated.id,
                    updated.nickname,
                    CareActionType.REPOTTED,
                    today,
                    "Repotted into ${updated.potSize.label} ${updated.potMaterial.label}",
                )
            }
        }
    }

    suspend fun snoozePlant(plantId: String, extraDays: Int = 2) {
        withContext(Dispatchers.IO) {
            runInTransaction {
                val entity = plantDao.getById(plantId) ?: return@runInTransaction
                val today = clockEpochDay()
                val snoozeTarget = today + extraDays.coerceIn(1, 14)
                plantDao.upsert(entity.copy(snoozedUntilEpochDay = snoozeTarget))
                logCareAction(
                    entity.id,
                    entity.nickname,
                    CareActionType.SNOOZED,
                    today,
                    "Snoozed +${extraDays}d (soil still damp)",
                )
            }
        }
    }

    private suspend fun logCareAction(
        plantId: String,
        plantName: String,
        actionType: CareActionType,
        epochDay: Long,
        note: String,
    ) {
        careLogDao.insert(
            CareLogEntry(
                id = "log-${UUID.randomUUID()}",
                plantId = plantId,
                plantName = plantName,
                actionType = actionType,
                timestampEpochMillis = clockMillis(),
                epochDay = epochDay,
                note = note,
            ).toEntity(),
        )
    }
}
