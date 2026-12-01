package io.appfactory.verdantpulse.domain.engine

import io.appfactory.verdantpulse.domain.model.CareUrgency
import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.MicroclimateStatus
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationProject
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.RepotHealthStatus
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.WindowDirection
import io.appfactory.verdantpulse.platform.AppTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProEnginesTest {
    private val today = 20_500L

    private fun testPlant(id: String = "p1", roomId: String = "r-dark", lastRepottedDaysAgo: Long = 600): OwnedPlant =
        OwnedPlant(
            id = id,
            nickname = "Velvet Calathea",
            speciesId = "calathea-orbifolia",
            commonName = "Prayer Plant",
            botanicalName = "Goeppertia orbifolia",
            roomId = roomId,
            roomName = "Hallway",
            potMaterial = PotMaterial.CERAMIC_GLAZED,
            potSize = PotSize.MEDIUM,
            substrate = SubstrateType.ALL_PURPOSE_PEAT,
            baseWateringDays = 6,
            mistingEnabled = true,
            mistingIntervalDays = 2,
            idealLightZone = LightZone.BRIGHT_INDIRECT,
            idealHumidityMin = 60,
            petSafe = true,
            dormancyAutoPause = true,
            fertilizerCycleDays = 21,
            npkRatioHint = "3-1-2 liquid kelp",
            repotCycleMonths = 14,
            lastWateredEpochDay = today - 6,
            lastMistedEpochDay = today - 3,
            lastFertilizedEpochDay = today - 25,
            lastRepottedEpochDay = today - lastRepottedDaysAgo,
            snoozedUntilEpochDay = null,
            soilDrynessRule = "Keep lightly moist",
            customNotes = "Use filtered water",
            photoUri = null,
            createdAtEpochMillis = 100L,
        )

    @Test
    fun fertilizerAndRepotPlanner_autoPausesDormancyInWinterAndFlagsRepotDue() {
        val plant = testPlant(lastRepottedDaysAgo = 500)

        val winterPlan = FertilizerAndRepotPlanner.computeFertilizerPlan(plant, Season.WINTER, today)
        assertTrue(winterPlan.isPausedForDormancy)
        assertEquals(CareUrgency.PAUSED_DORMANT, winterPlan.urgency)

        val summerPlan = FertilizerAndRepotPlanner.computeFertilizerPlan(plant, Season.SUMMER, today)
        assertFalse(summerPlan.isPausedForDormancy)
        assertEquals(CareUrgency.OVERDUE, summerPlan.urgency)

        val repotPlan = FertilizerAndRepotPlanner.computeRepotPlan(plant, today)
        assertEquals(RepotHealthStatus.REPOT_DUE, repotPlan.status)
        assertEquals("Large (9–12 in)", repotPlan.recommendedNextPotSize)
    }

    @Test
    fun microclimateMatrixAnalyzer_detectsMismatchAndSuggestsBetterRoom() {
        val hallway =
            RoomMicroclimate(
                id = "r-dark",
                name = "Hallway",
                windowDirection = WindowDirection.INTERIOR,
                measuredLux = 250f,
                measuredFootCandles = 23f,
                humidityPercent = 38,
                tempCelsius = 21f,
                lastMeasuredEpochMillis = 100L,
            )
        val bath =
            RoomMicroclimate(
                id = "r-bath",
                name = "Bright Bathroom",
                windowDirection = WindowDirection.EAST,
                measuredLux = 3800f,
                measuredFootCandles = 353f,
                humidityPercent = 68,
                tempCelsius = 23f,
                lastMeasuredEpochMillis = 100L,
            )
        val species =
            PlantSpecies(
                id = "calathea-orbifolia",
                commonName = "Orbifolia Calathea",
                botanicalName = "Goeppertia orbifolia",
                family = "Marantaceae",
                idealLightZone = LightZone.BRIGHT_INDIRECT,
                acceptedLightZones = listOf(LightZone.MEDIUM, LightZone.BRIGHT_INDIRECT),
                minFootCandles = 120,
                idealFootCandles = 300,
                maxFootCandles = 650,
                baseWateringDays = 6,
                soilDrynessRule = "Keep lightly moist",
                idealHumidityMin = 60,
                idealHumidityMax = 80,
                mistingBeneficial = true,
                petSafe = true,
                toxicityNote = "Non-toxic",
                dormancySensitive = true,
                recommendedSubstrate = SubstrateType.MOISTURE_RETENTIVE,
                fertilizerCycleDaysActive = 21,
                npkRatioHint = "3-1-2",
                repotCycleMonths = 14,
                difficulty = "Moderate",
                careNotes = "Loves humidity.",
            )

        val summary =
            MicroclimateMatrixAnalyzer.analyzeMatrix(
                plants = listOf(testPlant(roomId = "r-dark")),
                rooms = listOf(hallway, bath),
                speciesById = mapOf(species.id to species),
            )

        assertEquals(1, summary.mismatchCount)
        val match = summary.plantMatches.first()
        assertEquals(MicroclimateStatus.MISMATCH_TOO_DARK, match.status)
        assertEquals("Bright Bathroom", match.suggestedRoomName)
        assertTrue(summary.overallHarmonyPercent < 50)
    }

    @Test
    fun propagationAnalyzer_computesVelocityAndComparisonPair() {
        val project =
            PropagationProject(
                id = "prop-1",
                plantId = "p1",
                title = "Albo Node #2",
                speciesName = "Monstera deliciosa",
                medium = PropagationMedium.SPHAGNUM_MOSS,
                startedEpochDay = today - 20,
                currentStage = PropagationStage.SECONDARY_ROOTS,
                targetRootLengthMm = 50,
                isCompleted = false,
                notes = "Keep moss airy",
            )
        val milestones =
            listOf(
                GrowthMilestoneEntry(
                    id = "m1",
                    projectId = "prop-1",
                    recordedEpochDay = today - 20,
                    stage = PropagationStage.CUTTING_TAKEN,
                    rootLengthMm = 0,
                    leafCount = 1,
                    photoUri = null,
                    snapshotSeed = 1,
                    caption = "Cut",
                ),
                GrowthMilestoneEntry(
                    id = "m2",
                    projectId = "prop-1",
                    recordedEpochDay = today - 10,
                    stage = PropagationStage.ROOT_NUBS,
                    rootLengthMm = 12,
                    leafCount = 1,
                    photoUri = null,
                    snapshotSeed = 2,
                    caption = "Nub",
                ),
                GrowthMilestoneEntry(
                    id = "m3",
                    projectId = "prop-1",
                    recordedEpochDay = today,
                    stage = PropagationStage.SECONDARY_ROOTS,
                    rootLengthMm = 40,
                    leafCount = 2,
                    photoUri = null,
                    snapshotSeed = 3,
                    caption = "Rooting",
                ),
            )

        val progress = PropagationAnalyzer.computeProgress(project, milestones, today)
        assertEquals(20L, progress.daysElapsed)
        assertEquals(40, progress.latestRootLengthMm)
        assertEquals(2.0f, progress.rootingVelocityMmPerDay, 0.01f)
        assertTrue(progress.canCompareSideBySide)
        assertEquals("m1", progress.comparisonBaseline?.id)
        assertEquals("m3", progress.comparisonLatest?.id)
    }

    @Test
    fun careSheetBuilder_andEntitlementGate_workCleanlyForFreeAndPro() {
        assertFalse(EntitlementFeatureGate.isUnlocked(ProFeature.PROPAGATION_STUDIO, AppTier.FREE))
        assertTrue(EntitlementFeatureGate.isUnlocked(ProFeature.PROPAGATION_STUDIO, AppTier.PRO))
        assertTrue(EntitlementFeatureGate.isUnlocked(ProFeature.PLANT_SITTER_CARE_SHEET, AppTier.PRO))

        val plant = testPlant()
        val cadence =
            EvapotranspirationCalculator.computeWateringCadence(plant, Season.SPRING, null, today)
        val sheet =
            CareSheetBuilder.build(
                CareSheetRequest(
                    sitterTitle = "Weekend Sitter Guide",
                    dateRangeLabel = "Jul 18 – Jul 21",
                    ownerNote = "Keys are on the entry hook.",
                    plants = listOf(plant),
                    cadenceByPlantId = mapOf(plant.id to cadence),
                    todayEpochDay = today,
                ),
            )

        val markdown = sheet.toMarkdown()
        assertTrue(markdown.contains("Weekend Sitter Guide"))
        assertTrue(markdown.contains("Velvet Calathea"))
        assertTrue(markdown.contains("Pet-safe"))
    }
}
