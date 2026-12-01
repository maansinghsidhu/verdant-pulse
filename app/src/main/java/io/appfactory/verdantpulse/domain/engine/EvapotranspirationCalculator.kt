package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.CareUrgency
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import java.time.LocalDate
import java.time.Month
import kotlin.math.roundToInt

data class CadenceFactor(val label: String, val percentDelta: Int)

data class WateringCadencePlan(
    val plantId: String,
    val effectiveIntervalDays: Int,
    val nextDueEpochDay: Long,
    val daysUntilDue: Long,
    val urgency: CareUrgency,
    val evapotranspirationIndex: Double,
    val factorBreakdown: List<CadenceFactor>,
    val mistingDueToday: Boolean,
    val nextMistingEpochDay: Long?,
)

object EvapotranspirationCalculator {
    private const val MIN_INTERVAL_DAYS = 2
    private const val MAX_INTERVAL_DAYS = 60

    fun seasonForDate(date: LocalDate, southernHemisphere: Boolean = false): Season {
        val northSeason =
            when (date.month) {
                Month.MARCH, Month.APRIL, Month.MAY -> Season.SPRING
                Month.JUNE, Month.JULY, Month.AUGUST -> Season.SUMMER
                Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER -> Season.AUTUMN
                Month.DECEMBER, Month.JANUARY, Month.FEBRUARY -> Season.WINTER
            }
        if (!southernHemisphere) return northSeason
        return when (northSeason) {
            Season.SPRING -> Season.AUTUMN
            Season.SUMMER -> Season.WINTER
            Season.AUTUMN -> Season.SPRING
            Season.WINTER -> Season.SUMMER
        }
    }

    fun computeWateringCadence(
        plant: OwnedPlant,
        season: Season,
        roomMicroclimate: RoomMicroclimate?,
        todayEpochDay: Long,
    ): WateringCadencePlan {
        val microclimateMultiplier = computeMicroclimateMultiplier(roomMicroclimate)
        val combinedMultiplier =
            plant.potMaterial.multiplier *
                plant.potSize.multiplier *
                plant.substrate.multiplier *
                season.wateringMultiplier *
                microclimateMultiplier

        val effectiveInterval =
            (plant.baseWateringDays * combinedMultiplier)
                .roundToInt()
                .coerceIn(MIN_INTERVAL_DAYS, MAX_INTERVAL_DAYS)

        val baseNextDue = plant.lastWateredEpochDay + effectiveInterval
        val snoozedDay = plant.snoozedUntilEpochDay
        val nextDue =
            if (snoozedDay != null && snoozedDay > baseNextDue) {
                snoozedDay
            } else {
                baseNextDue
            }

        val daysUntilDue = nextDue - todayEpochDay
        val urgency =
            when {
                daysUntilDue < 0L -> CareUrgency.OVERDUE
                daysUntilDue == 0L -> CareUrgency.DUE_TODAY
                else -> CareUrgency.UPCOMING
            }

        val mistNext =
            if (plant.mistingEnabled) {
                (plant.lastMistedEpochDay ?: (todayEpochDay - plant.mistingIntervalDays)) +
                    plant.mistingIntervalDays.coerceAtLeast(1)
            } else {
                null
            }
        val mistDueToday = mistNext != null && mistNext <= todayEpochDay

        return WateringCadencePlan(
            plantId = plant.id,
            effectiveIntervalDays = effectiveInterval,
            nextDueEpochDay = nextDue,
            daysUntilDue = daysUntilDue,
            urgency = urgency,
            evapotranspirationIndex = (1.0 / combinedMultiplier).coerceIn(0.45, 2.1),
            factorBreakdown = buildFactors(plant, season, microclimateMultiplier),
            mistingDueToday = mistDueToday,
            nextMistingEpochDay = mistNext,
        )
    }

    private fun computeMicroclimateMultiplier(room: RoomMicroclimate?): Double {
        if (room == null) return 1.0
        val humidityFactor =
            when {
                room.humidityPercent <= 30 -> 0.90
                room.humidityPercent >= 70 -> 1.12
                else -> {
                    val t = (room.humidityPercent - 30).toDouble() / 40.0
                    0.90 + t * 0.22
                }
            }
        val lightFactor =
            when {
                room.measuredFootCandles >= 600f -> 0.92
                room.measuredFootCandles <= 80f -> 1.10
                else -> 1.0
            }
        return (humidityFactor * lightFactor).coerceIn(0.80, 1.22)
    }

    private fun buildFactors(plant: OwnedPlant, season: Season, microclimateMultiplier: Double): List<CadenceFactor> =
        buildList {
            add(factor(plant.potMaterial.label, plant.potMaterial.multiplier))
            add(factor("${plant.potSize.label} Pot", plant.potSize.multiplier))
            add(factor(plant.substrate.label, plant.substrate.multiplier))
            add(factor(season.label, season.wateringMultiplier))
            if (microclimateMultiplier != 1.0) {
                add(factor("Room Microclimate", microclimateMultiplier))
            }
        }

    private fun factor(label: String, multiplier: Double): CadenceFactor {
        val delta = ((multiplier - 1.0) * 100.0).roundToInt()
        return CadenceFactor(label = label, percentDelta = delta)
    }
}
