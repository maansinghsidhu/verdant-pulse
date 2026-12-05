package io.appfactory.verdantpulse.data.repository

import io.appfactory.verdantpulse.data.local.dao.RoomMicroclimateDao
import io.appfactory.verdantpulse.data.local.entity.toDomain
import io.appfactory.verdantpulse.data.local.entity.toEntity
import io.appfactory.verdantpulse.domain.engine.LuxMeterEngine
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.WindowDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class UpsertRoomRequest(
    val id: String? = null,
    val name: String,
    val windowDirection: WindowDirection,
    val measuredLux: Float,
    val humidityPercent: Int,
    val tempCelsius: Float = 22.0f,
)

class RoomRepository(
    private val roomDao: RoomMicroclimateDao,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) {
    val rooms: Flow<List<RoomMicroclimate>> =
        roomDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun upsertRoom(request: UpsertRoomRequest): RoomMicroclimate = withContext(Dispatchers.IO) {
        val safeLux = sanitizeNonNegativeLux(request.measuredLux)
        val room =
            RoomMicroclimate(
                id = request.id ?: "room-${UUID.randomUUID()}",
                name = request.name.trim().ifBlank { "Greenhouse Corner" },
                windowDirection = request.windowDirection,
                measuredLux = safeLux,
                measuredFootCandles = LuxMeterEngine.luxToFootCandles(safeLux),
                humidityPercent = request.humidityPercent.coerceIn(10, 99),
                tempCelsius = sanitizeTempCelsius(request.tempCelsius),
                lastMeasuredEpochMillis = clockMillis(),
            )
        roomDao.upsert(room.toEntity())
        room
    }

    suspend fun updateRoomLux(roomId: String, measuredLux: Float) {
        withContext(Dispatchers.IO) {
            val existing = roomDao.getById(roomId) ?: return@withContext
            val safeLux = sanitizeNonNegativeLux(measuredLux)
            roomDao.upsert(
                existing.copy(
                    measuredLux = safeLux,
                    measuredFootCandles = LuxMeterEngine.luxToFootCandles(safeLux),
                    lastMeasuredEpochMillis = clockMillis(),
                ),
            )
        }
    }

    suspend fun deleteRoom(roomId: String) {
        withContext(Dispatchers.IO) {
            roomDao.deleteById(roomId)
        }
    }

    private fun sanitizeNonNegativeLux(value: Float): Float =
        if (value.isFinite() && value >= 0f) value.coerceAtMost(200_000f) else 0f

    private fun sanitizeTempCelsius(value: Float): Float = if (value.isFinite()) value.coerceIn(5f, 45f) else 22.0f
}
