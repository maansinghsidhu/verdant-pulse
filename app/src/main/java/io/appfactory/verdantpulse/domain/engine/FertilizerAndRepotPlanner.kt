package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.CareUrgency
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.RepotHealthStatus
import io.appfactory.verdantpulse.domain.model.Season
import kotlin.math.roundToInt

enum class FertilizerDilutionKind {
    PAUSED_DORMANT,
    SUMMER_STANDARD,
    SPRING_HALF,
    AUTUMN_TAPER,
    WINTER_GROW_LIGHT,
}

enum class FertilizerAdviceKind {
    OVERDUE_DAMP_SOIL,
    DUE_TODAY_SOAK,
    UPCOMING_DAYS,
    PAUSED_DORMANT,
}

enum class RepotAdviceKind {
    REPOT_DUE,
    CHECK_ROOTS,
    HEALTHY,
}

data class FertilizerPlan(
    val plantId: String,
    val isPausedForDormancy: Boolean,
    val urgency: CareUrgency,
    val nextFeedEpochDay: Long?,
    val daysUntilDue: Long?,
    val recommendedDilution: String,
    val advice: String,
    val dilutionKind: FertilizerDilutionKind = FertilizerDilutionKind.SPRING_HALF,
    val adviceKind: FertilizerAdviceKind = FertilizerAdviceKind.UPCOMING_DAYS,
    val npkRatioHint: String = "",
    val season: Season = Season.SPRING,
)

data class RepotPlan(
    val plantId: String,
    val status: RepotHealthStatus,
    val monthsSinceRepot: Int,
    val recommendedRepotMonths: Int,
    val recommendedNextPotSize: String?,
    val substrateAdvice: String,
    val adviceKind: RepotAdviceKind = RepotAdviceKind.HEALTHY,
    val substrate: io.appfactory.verdantpulse.domain.model.SubstrateType =
        io.appfactory.verdantpulse.domain.model.SubstrateType.ALL_PURPOSE_PEAT,
)

object FertilizerAndRepotPlanner {
    private const val DAYS_PER_MONTH = 30.4375

    fun computeFertilizerPlan(plant: OwnedPlant, season: Season, todayEpochDay: Long): FertilizerPlan {
        if (plant.dormancyAutoPause && season.isDormantPeriod) {
            return FertilizerPlan(
                plantId = plant.id,
                isPausedForDormancy = true,
                urgency = CareUrgency.PAUSED_DORMANT,
                nextFeedEpochDay = null,
                daysUntilDue = null,
                recommendedDilution = "Paused (${season.label} Rest)",
                advice = "Dormancy auto-pause active to protect roots from winter fertilizer salt buildup.",
                dilutionKind = FertilizerDilutionKind.PAUSED_DORMANT,
                adviceKind = FertilizerAdviceKind.PAUSED_DORMANT,
                npkRatioHint = plant.npkRatioHint,
                season = season,
            )
        }

        val seasonMultiplier = seasonMultiplierFor(season)
        val effectiveCycle = (plant.fertilizerCycleDays * seasonMultiplier).roundToInt().coerceAtLeast(10)
        val anchorDay = plant.lastFertilizedEpochDay ?: (todayEpochDay - effectiveCycle)
        val nextFeed = anchorDay + effectiveCycle
        val daysUntil = nextFeed - todayEpochDay
        val urgency = urgencyForDays(daysUntil)
        val dilution = dilutionForSeason(season, plant.npkRatioHint)
        val dilutionKind =
            when (season) {
                Season.SUMMER -> FertilizerDilutionKind.SUMMER_STANDARD
                Season.SPRING -> FertilizerDilutionKind.SPRING_HALF
                Season.AUTUMN -> FertilizerDilutionKind.AUTUMN_TAPER
                Season.WINTER -> FertilizerDilutionKind.WINTER_GROW_LIGHT
            }
        val adviceKind =
            when (urgency) {
                CareUrgency.OVERDUE -> FertilizerAdviceKind.OVERDUE_DAMP_SOIL
                CareUrgency.DUE_TODAY -> FertilizerAdviceKind.DUE_TODAY_SOAK
                else -> FertilizerAdviceKind.UPCOMING_DAYS
            }

        return FertilizerPlan(
            plantId = plant.id,
            isPausedForDormancy = false,
            urgency = urgency,
            nextFeedEpochDay = nextFeed,
            daysUntilDue = daysUntil,
            recommendedDilution = dilution,
            advice = adviceForUrgency(urgency, dilution, daysUntil),
            dilutionKind = dilutionKind,
            adviceKind = adviceKind,
            npkRatioHint = plant.npkRatioHint,
            season = season,
        )
    }

    private fun seasonMultiplierFor(season: Season): Double = when (season) {
        Season.SUMMER -> 0.90
        Season.SPRING -> 1.00
        Season.AUTUMN -> 1.35
        Season.WINTER -> 1.60
    }

    private fun urgencyForDays(daysUntil: Long): CareUrgency = when {
        daysUntil < 0L -> CareUrgency.OVERDUE
        daysUntil == 0L -> CareUrgency.DUE_TODAY
        else -> CareUrgency.UPCOMING
    }

    private fun dilutionForSeason(season: Season, npkRatioHint: String): String = when (season) {
        Season.SUMMER -> "Standard strength ($npkRatioHint)"
        Season.SPRING -> "Half strength ($npkRatioHint)"
        Season.AUTUMN -> "Quarter strength taper"
        Season.WINTER -> "Quarter strength only if under grow lights"
    }

    private fun adviceForUrgency(urgency: CareUrgency, dilution: String, daysUntil: Long): String = when (urgency) {
        CareUrgency.OVERDUE -> "Feed with damp soil only — never apply NPK to bone-dry roots."
        CareUrgency.DUE_TODAY -> "Ready for ${dilution.lowercase()} on next soak."
        else -> "Next feeding scheduled in $daysUntil day${if (daysUntil == 1L) "" else "s"}."
    }

    fun computeRepotPlan(plant: OwnedPlant, todayEpochDay: Long): RepotPlan {
        val elapsedDays = (todayEpochDay - plant.lastRepottedEpochDay).coerceAtLeast(0L)
        val monthsElapsed = (elapsedDays / DAYS_PER_MONTH).roundToInt()
        val thresholdCheck = (plant.repotCycleMonths * 0.80).roundToInt().coerceAtLeast(1)

        val status =
            when {
                monthsElapsed >= plant.repotCycleMonths -> RepotHealthStatus.REPOT_DUE
                monthsElapsed >= thresholdCheck -> RepotHealthStatus.CHECK_ROOTS
                else -> RepotHealthStatus.HEALTHY
            }

        val advice =
            when (status) {
                RepotHealthStatus.REPOT_DUE ->
                    "Refresh ${plant.substrate.label}; step up only if roots circle the drainage holes."
                RepotHealthStatus.CHECK_ROOTS ->
                    "Inspect drainage holes in spring; rootball may appreciate fresh top-dressing."
                RepotHealthStatus.HEALTHY ->
                    "Root zone healthy ($monthsElapsed of ${plant.repotCycleMonths} months elapsed)."
            }

        val adviceKind =
            when (status) {
                RepotHealthStatus.REPOT_DUE -> RepotAdviceKind.REPOT_DUE
                RepotHealthStatus.CHECK_ROOTS -> RepotAdviceKind.CHECK_ROOTS
                RepotHealthStatus.HEALTHY -> RepotAdviceKind.HEALTHY
            }

        return RepotPlan(
            plantId = plant.id,
            status = status,
            monthsSinceRepot = monthsElapsed,
            recommendedRepotMonths = plant.repotCycleMonths,
            recommendedNextPotSize = plant.potSize.nextSizeLabel,
            substrateAdvice = advice,
            adviceKind = adviceKind,
            substrate = plant.substrate,
        )
    }
}
