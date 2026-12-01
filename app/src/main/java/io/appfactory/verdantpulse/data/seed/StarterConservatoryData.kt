package io.appfactory.verdantpulse.data.seed

import io.appfactory.verdantpulse.domain.model.CareActionType
import io.appfactory.verdantpulse.domain.model.CareLogEntry
import io.appfactory.verdantpulse.domain.model.GrowthMilestoneEntry
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationProject
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.WindowDirection

object StarterConservatoryData {
    fun starterRooms(nowMillis: Long): List<RoomMicroclimate> = listOf(
        RoomMicroclimate(
            id = "room-sunroom",
            name = "South Living Window",
            windowDirection = WindowDirection.SOUTH,
            measuredLux = 4_850f,
            measuredFootCandles = 450.6f,
            humidityPercent = 48,
            tempCelsius = 22.5f,
            lastMeasuredEpochMillis = nowMillis,
        ),
        RoomMicroclimate(
            id = "room-bath",
            name = "East Steam Bath",
            windowDirection = WindowDirection.EAST,
            measuredLux = 2_650f,
            measuredFootCandles = 246.2f,
            humidityPercent = 66,
            tempCelsius = 23.0f,
            lastMeasuredEpochMillis = nowMillis,
        ),
        RoomMicroclimate(
            id = "room-bedroom",
            name = "North Bedroom Shelf",
            windowDirection = WindowDirection.NORTH,
            measuredLux = 720f,
            measuredFootCandles = 66.9f,
            humidityPercent = 44,
            tempCelsius = 20.5f,
            lastMeasuredEpochMillis = nowMillis,
        ),
        RoomMicroclimate(
            id = "room-studio",
            name = "Work Desk Grow Shelf",
            windowDirection = WindowDirection.GROW_LIGHT,
            measuredLux = 3_900f,
            measuredFootCandles = 362.3f,
            humidityPercent = 42,
            tempCelsius = 21.5f,
            lastMeasuredEpochMillis = nowMillis,
        ),
    )

    fun starterPlants(todayEpochDay: Long, nowMillis: Long): List<OwnedPlant> = listOf(
        starterMonstera(todayEpochDay, nowMillis),
        starterCalathea(todayEpochDay, nowMillis),
        starterPothos(todayEpochDay, nowMillis),
    )

    private fun starterMonstera(todayEpochDay: Long, nowMillis: Long): OwnedPlant = OwnedPlant(
        id = "plant-monstera-1",
        nickname = "Conservatory Monstera",
        speciesId = "monstera-deliciosa",
        commonName = "Swiss Cheese Plant",
        botanicalName = "Monstera deliciosa",
        roomId = "room-sunroom",
        roomName = "South Living Window",
        potMaterial = PotMaterial.TERRACOTTA,
        potSize = PotSize.MEDIUM,
        substrate = SubstrateType.CHUNKY_AROID,
        baseWateringDays = 8,
        mistingEnabled = true,
        mistingIntervalDays = 3,
        idealLightZone = LightZone.BRIGHT_INDIRECT,
        idealHumidityMin = 50,
        petSafe = false,
        dormancyAutoPause = true,
        fertilizerCycleDays = 28,
        npkRatioHint = "3-1-2 foliage",
        repotCycleMonths = 18,
        lastWateredEpochDay = todayEpochDay - 6,
        lastMistedEpochDay = todayEpochDay - 3,
        lastFertilizedEpochDay = todayEpochDay - 20,
        lastRepottedEpochDay = todayEpochDay - 240,
        snoozedUntilEpochDay = null,
        soilDrynessRule = "Top 2 inches dry",
        customNotes = "Turn pot quarter turn weekly toward window.",
        photoUri = null,
        createdAtEpochMillis = nowMillis - 3_000L,
    )

    private fun starterCalathea(todayEpochDay: Long, nowMillis: Long): OwnedPlant = OwnedPlant(
        id = "plant-calathea-2",
        nickname = "Velvet Orbifolia",
        speciesId = "calathea-orbifolia",
        commonName = "Orbifolia Prayer Plant",
        botanicalName = "Goeppertia orbifolia",
        roomId = "room-bedroom",
        roomName = "North Bedroom Shelf",
        potMaterial = PotMaterial.CERAMIC_GLAZED,
        potSize = PotSize.SMALL,
        substrate = SubstrateType.MOISTURE_RETENTIVE,
        baseWateringDays = 6,
        mistingEnabled = true,
        mistingIntervalDays = 2,
        idealLightZone = LightZone.BRIGHT_INDIRECT,
        idealHumidityMin = 60,
        petSafe = true,
        dormancyAutoPause = true,
        fertilizerCycleDays = 28,
        npkRatioHint = "3-1-2 half strength",
        repotCycleMonths = 16,
        lastWateredEpochDay = todayEpochDay - 9,
        lastMistedEpochDay = todayEpochDay - 3,
        lastFertilizedEpochDay = todayEpochDay - 32,
        lastRepottedEpochDay = todayEpochDay - 520,
        snoozedUntilEpochDay = null,
        soilDrynessRule = "Top 1 inch lightly moist (filtered water)",
        customNotes = "Sensitive to tap chlorine; prefers bath humidity.",
        photoUri = null,
        createdAtEpochMillis = nowMillis - 2_000L,
    )

    private fun starterPothos(todayEpochDay: Long, nowMillis: Long): OwnedPlant = OwnedPlant(
        id = "plant-pothos-3",
        nickname = "Desk Neon Pothos",
        speciesId = "epipremnum-neon",
        commonName = "Neon Pothos",
        botanicalName = "Epipremnum aureum 'Neon'",
        roomId = "room-studio",
        roomName = "Work Desk Grow Shelf",
        potMaterial = PotMaterial.NURSERY_POT,
        potSize = PotSize.SMALL,
        substrate = SubstrateType.ALL_PURPOSE_PEAT,
        baseWateringDays = 9,
        mistingEnabled = false,
        mistingIntervalDays = 4,
        idealLightZone = LightZone.MEDIUM,
        idealHumidityMin = 40,
        petSafe = false,
        dormancyAutoPause = false,
        fertilizerCycleDays = 30,
        npkRatioHint = "3-1-2 foliage",
        repotCycleMonths = 22,
        lastWateredEpochDay = todayEpochDay - 3,
        lastMistedEpochDay = null,
        lastFertilizedEpochDay = todayEpochDay - 12,
        lastRepottedEpochDay = todayEpochDay - 120,
        snoozedUntilEpochDay = null,
        soilDrynessRule = "Top 2 inches dry",
        customNotes = "Keep away from curious cats.",
        photoUri = null,
        createdAtEpochMillis = nowMillis - 1_000L,
    )

    fun starterCareLogs(todayEpochDay: Long, nowMillis: Long): List<CareLogEntry> = listOf(
        CareLogEntry(
            id = "log-seed-1",
            plantId = "plant-pothos-3",
            plantName = "Desk Neon Pothos",
            actionType = CareActionType.WATERED,
            timestampEpochMillis = nowMillis - 86_400_000L * 3,
            epochDay = todayEpochDay - 3,
            note = "Bottom soaked for 15 minutes.",
        ),
        CareLogEntry(
            id = "log-seed-2",
            plantId = "plant-monstera-1",
            plantName = "Conservatory Monstera",
            actionType = CareActionType.ROTATED,
            timestampEpochMillis = nowMillis - 86_400_000L * 4,
            epochDay = todayEpochDay - 4,
            note = "Quarter turn toward south sash.",
        ),
    )

    fun starterPropagationProject(todayEpochDay: Long): PropagationProject = PropagationProject(
        id = "prop-seed-monstera",
        plantId = "plant-monstera-1",
        title = "Monstera Aerial Node #1",
        speciesName = "Monstera deliciosa",
        medium = PropagationMedium.SPHAGNUM_MOSS,
        startedEpochDay = todayEpochDay - 18,
        currentStage = PropagationStage.SECONDARY_ROOTS,
        targetRootLengthMm = 50,
        isCompleted = false,
        notes = "Damp NZ sphagnum inside clear prop dome on grow shelf.",
    )

    fun starterMilestones(todayEpochDay: Long): List<GrowthMilestoneEntry> = listOf(
        GrowthMilestoneEntry(
            id = "ms-seed-1",
            projectId = "prop-seed-monstera",
            recordedEpochDay = todayEpochDay - 18,
            stage = PropagationStage.CUTTING_TAKEN,
            rootLengthMm = 2,
            leafCount = 1,
            photoUri = null,
            snapshotSeed = 101,
            caption = "Clean single-node cut callused 4 hours.",
        ),
        GrowthMilestoneEntry(
            id = "ms-seed-2",
            projectId = "prop-seed-monstera",
            recordedEpochDay = todayEpochDay - 9,
            stage = PropagationStage.ROOT_NUBS,
            rootLengthMm = 14,
            leafCount = 1,
            photoUri = null,
            snapshotSeed = 204,
            caption = "Fuzzy white root nubs splitting from aerial node.",
        ),
        GrowthMilestoneEntry(
            id = "ms-seed-3",
            projectId = "prop-seed-monstera",
            recordedEpochDay = todayEpochDay - 1,
            stage = PropagationStage.SECONDARY_ROOTS,
            rootLengthMm = 38,
            leafCount = 2,
            photoUri = null,
            snapshotSeed = 309,
            caption = "Secondary feeder roots & baby leaf spike emerging!",
        ),
    )
}
