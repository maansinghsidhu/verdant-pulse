package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.MicroclimateStatus
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PlantLightFit
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import kotlin.math.roundToInt

data class PlantMicroclimateMatch(
    val plantId: String,
    val plantName: String,
    val roomId: String,
    val roomName: String,
    val status: MicroclimateStatus,
    val summaryNote: String,
    val suggestedRoomId: String?,
    val suggestedRoomName: String?,
    val isUnmeasuredRoom: Boolean = false,
    val roomFootCandles: Int = 0,
    val roomHumidityPercent: Int = 0,
    val plantIdealHumidityMin: Int = 0,
    val suggestedRoomFootCandles: Int? = null,
)

data class MicroclimateMatrixSummary(
    val plantMatches: List<PlantMicroclimateMatch>,
    val optimalCount: Int,
    val borderlineCount: Int,
    val mismatchCount: Int,
    val overallHarmonyPercent: Int,
)

object MicroclimateMatrixAnalyzer {
    fun analyzeMatrix(
        plants: List<OwnedPlant>,
        rooms: List<RoomMicroclimate>,
        speciesById: Map<String, PlantSpecies>,
    ): MicroclimateMatrixSummary {
        if (plants.isEmpty()) {
            return MicroclimateMatrixSummary(
                plantMatches = emptyList(),
                optimalCount = 0,
                borderlineCount = 0,
                mismatchCount = 0,
                overallHarmonyPercent = 100,
            )
        }

        val roomMap = rooms.associateBy { it.id }
        val matches =
            plants.map { plant ->
                val room = roomMap[plant.roomId]
                evaluatePlantInRoom(plant, room, rooms, speciesById[plant.speciesId])
            }

        val optimal = matches.count { it.status == MicroclimateStatus.OPTIMAL }
        val borderline = matches.count { it.status == MicroclimateStatus.BORDERLINE }
        val mismatch = matches.size - optimal - borderline
        val weightedScore = (optimal * 100.0 + borderline * 60.0) / matches.size.toDouble()

        return MicroclimateMatrixSummary(
            plantMatches = matches,
            optimalCount = optimal,
            borderlineCount = borderline,
            mismatchCount = mismatch,
            overallHarmonyPercent = weightedScore.roundToInt().coerceIn(0, 100),
        )
    }

    private fun evaluatePlantInRoom(
        plant: OwnedPlant,
        room: RoomMicroclimate?,
        allRooms: List<RoomMicroclimate>,
        species: PlantSpecies?,
    ): PlantMicroclimateMatch {
        if (room == null) {
            return unmeasuredRoomMatch(plant, allRooms)
        }

        val lightFit = resolveLightFit(plant, room.measuredFootCandles, species)
        val humidityGap = plant.idealHumidityMin - room.humidityPercent
        val status = determineStatus(lightFit, humidityGap)
        val betterRoom =
            if (status != MicroclimateStatus.OPTIMAL) {
                findBetterRoom(plant, room.id, allRooms, species)
            } else {
                null
            }

        return PlantMicroclimateMatch(
            plantId = plant.id,
            plantName = plant.nickname,
            roomId = room.id,
            roomName = room.name,
            status = status,
            summaryNote = formatStatusNote(status, room, plant, betterRoom),
            suggestedRoomId = betterRoom?.id,
            suggestedRoomName = betterRoom?.name,
            isUnmeasuredRoom = false,
            roomFootCandles = safeFootCandlesInt(room.measuredFootCandles),
            roomHumidityPercent = room.humidityPercent,
            plantIdealHumidityMin = plant.idealHumidityMin,
            suggestedRoomFootCandles = betterRoom?.let { safeFootCandlesInt(it.measuredFootCandles) },
        )
    }

    private fun unmeasuredRoomMatch(plant: OwnedPlant, allRooms: List<RoomMicroclimate>): PlantMicroclimateMatch =
        PlantMicroclimateMatch(
            plantId = plant.id,
            plantName = plant.nickname,
            roomId = plant.roomId,
            roomName = plant.roomName,
            status = MicroclimateStatus.BORDERLINE,
            summaryNote = "Assign a measured room to track lux & humidity fit.",
            suggestedRoomId = allRooms.firstOrNull()?.id,
            suggestedRoomName = allRooms.firstOrNull()?.name,
            isUnmeasuredRoom = true,
            suggestedRoomFootCandles = allRooms.firstOrNull()?.let { safeFootCandlesInt(it.measuredFootCandles) },
        )

    private fun resolveLightFit(plant: OwnedPlant, footCandles: Float, species: PlantSpecies?): PlantLightFit =
        if (species != null) {
            LuxMeterEngine.evaluateSpeciesFit(species, footCandles).fit
        } else {
            LuxMeterEngine.evaluateOwnedPlantFit(plant, footCandles)
        }

    private fun determineStatus(lightFit: PlantLightFit, humidityGap: Int): MicroclimateStatus = when {
        lightFit == PlantLightFit.TOO_DARK -> MicroclimateStatus.MISMATCH_TOO_DARK
        lightFit == PlantLightFit.TOO_BRIGHT -> MicroclimateStatus.MISMATCH_TOO_BRIGHT
        humidityGap >= 15 -> MicroclimateStatus.MISMATCH_LOW_HUMIDITY
        lightFit == PlantLightFit.ACCEPTABLE || humidityGap in 5..14 -> MicroclimateStatus.BORDERLINE
        else -> MicroclimateStatus.OPTIMAL
    }

    private fun formatStatusNote(
        status: MicroclimateStatus,
        room: RoomMicroclimate,
        plant: OwnedPlant,
        betterRoom: RoomMicroclimate?,
    ): String {
        val fc = safeFootCandlesInt(room.measuredFootCandles)
        return when (status) {
            MicroclimateStatus.OPTIMAL -> "${room.name} ($fc fc, ${room.humidityPercent}% RH) is ideal."
            MicroclimateStatus.BORDERLINE -> "Manageable spot; watch leaf color and soil dry-down speed."
            MicroclimateStatus.MISMATCH_TOO_DARK -> buildMoveHint("Too dark ($fc fc)", betterRoom)
            MicroclimateStatus.MISMATCH_TOO_BRIGHT -> buildMoveHint("Too bright ($fc fc)", betterRoom)
            MicroclimateStatus.MISMATCH_LOW_HUMIDITY ->
                buildMoveHint("Dry air (${room.humidityPercent}% vs ${plant.idealHumidityMin}% RH)", betterRoom)
        }
    }

    private fun buildMoveHint(problem: String, betterRoom: RoomMicroclimate?): String = if (betterRoom != null) {
        val betterFc = safeFootCandlesInt(betterRoom.measuredFootCandles)
        "$problem — move to ${betterRoom.name} ($betterFc fc)."
    } else {
        "$problem — adjust window distance or add local pebble tray / grow light."
    }

    private fun safeFootCandlesInt(value: Float): Int =
        if (value.isFinite() && value >= 0f) value.roundToInt() else 0

    private fun findBetterRoom(
        plant: OwnedPlant,
        currentRoomId: String,
        allRooms: List<RoomMicroclimate>,
        species: PlantSpecies?,
    ): RoomMicroclimate? = allRooms
        .filter { it.id != currentRoomId }
        .maxByOrNull { candidate ->
            val fit = resolveLightFit(plant, candidate.measuredFootCandles, species)
            val lightPoints =
                when (fit) {
                    PlantLightFit.IDEAL -> 100
                    PlantLightFit.ACCEPTABLE -> 60
                    else -> 0
                }
            val humidityPoints = if (candidate.humidityPercent >= plant.idealHumidityMin) 40 else 0
            lightPoints + humidityPoints
        }
        ?.takeIf { candidate ->
            val fit = resolveLightFit(plant, candidate.measuredFootCandles, species)
            fit == PlantLightFit.IDEAL || fit == PlantLightFit.ACCEPTABLE
        }
}
