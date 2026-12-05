package io.appfactory.verdantpulse.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.appfactory.verdantpulse.data.export.CareSheetExporter
import io.appfactory.verdantpulse.data.local.VerdantPulseDatabase
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.repository.BackupRepository
import io.appfactory.verdantpulse.data.repository.ConservatoryRepository
import io.appfactory.verdantpulse.domain.engine.CareSheetBuilder
import io.appfactory.verdantpulse.domain.engine.CareSheetRequest
import io.appfactory.verdantpulse.domain.engine.EntitlementFeatureGate
import io.appfactory.verdantpulse.domain.engine.ProFeature
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.OwnedPlant
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.RoomMicroclimate
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.domain.model.VerdantPulseBackup
import io.appfactory.verdantpulse.domain.model.WindowDirection
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BackupAndExporterQaTest {
    private lateinit var context: Context
    private lateinit var database: VerdantPulseDatabase
    private lateinit var tempDir: File
    private lateinit var prefsRepo: UserPreferencesRepository
    private lateinit var conservatoryRepo: ConservatoryRepository
    private lateinit var backupRepo: BackupRepository
    private lateinit var exporter: CareSheetExporter

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = VerdantPulseDatabase.createInMemory(context)
        tempDir = Files.createTempDirectory("vp_qa_test").toFile()
        val scope = TestScope(UnconfinedTestDispatcher() + Job())
        val ds =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "qa_prefs.preferences_pb")
            }
        prefsRepo = UserPreferencesRepository(ds)
        conservatoryRepo =
            ConservatoryRepository(
                plantDao = database.ownedPlantDao(),
                roomDao = database.roomMicroclimateDao(),
                careLogDao = database.careLogDao(),
                preferencesRepository = prefsRepo,
                clockEpochDay = { 20_650L },
                clockMillis = { 1_750_000_000_000L },
            )
        backupRepo = BackupRepository(database = database, preferencesRepository = prefsRepo)
        exporter = CareSheetExporter(context)
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun corruptedBackupJson_failsGracefullyWithoutDeletingExistingPlants() = runTest {
        conservatoryRepo.ensureStarterDataIfNeeded()
        assertEquals(3, conservatoryRepo.plants.first().size)

        val result = backupRepo.restoreBackupJson("{not valid json!!!", replaceExisting = true)
        assertTrue(result.isFailure)
        assertEquals(3, conservatoryRepo.plants.first().size)
    }

    @Test
    fun proToFreeDowngrade_immediatelyLocksAllProFeatures() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher() + Job())
        val ds =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "entitlement_qa.preferences_pb")
            }
        val entitlements = LocalPreviewEntitlementRepository(dataStore = ds, scope = scope)

        entitlements.setPreviewTier(AppTier.PRO)
        assertEquals(
            ProFeature.entries.size,
            EntitlementFeatureGate.availableFeatures(entitlements.tier.value).size,
        )

        entitlements.setPreviewTier(AppTier.FREE)
        assertTrue(EntitlementFeatureGate.availableFeatures(entitlements.tier.value).isEmpty())
        assertFalse(EntitlementFeatureGate.isUnlocked(ProFeature.PLANT_SITTER_CARE_SHEET, entitlements.tier.value))
    }

    @Test
    fun careSheetExporter_writesNonEmptyPngCardAndJsonBackupFiles() = runTest {
        conservatoryRepo.ensureStarterDataIfNeeded()
        val plants = conservatoryRepo.plants.first()
        val rooms = database.roomMicroclimateDao().getAllSnapshot().map {
            io.appfactory.verdantpulse.domain.model.RoomMicroclimate(
                it.id,
                it.name,
                it.windowDirection,
                it.measuredLux,
                it.measuredFootCandles,
                it.humidityPercent,
                it.tempCelsius,
                it.lastMeasuredEpochMillis,
            )
        }
        val queue = conservatoryRepo.buildCareQueue(plants, rooms, Season.SPRING, 20_650L)
        val sheet =
            CareSheetBuilder.build(
                CareSheetRequest(
                    sitterTitle = "QA Travel Guide",
                    dateRangeLabel = "Aug 1 – Aug 4",
                    ownerNote = "Keep Calathea misted.",
                    plants = plants,
                    cadenceByPlantId = queue.associate { it.plant.id to it.cadence },
                    todayEpochDay = 20_650L,
                ),
            )

        val pngResult = exporter.exportCareCardPng(sheet)
        assertTrue(pngResult.isSuccess)
        val pngFile = pngResult.getOrThrow().file
        assertTrue(pngFile.exists() && pngFile.length() > 100L)

        val jsonRaw = backupRepo.exportBackupJson()
        val jsonFileResult = exporter.exportJsonBackupFile(jsonRaw)
        assertTrue(jsonFileResult.isSuccess)
        assertTrue(jsonFileResult.getOrThrow().file.readText().contains("Conservatory Monstera"))
    }

    @Test
    fun restoreBackupJson_rejectsUnsupportedSchemaVersionAndBlankIdsTransactionally() = runTest {
        conservatoryRepo.ensureStarterDataIfNeeded()
        assertEquals(3, conservatoryRepo.plants.first().size)

        val futurePayload =
            Json.encodeToString(
                VerdantPulseBackup(
                    schemaVersion = BackupRepository.CURRENT_SCHEMA_VERSION + 1,
                    exportedAtEpochMillis = 1_750_000_000_000L,
                    plants = emptyList(),
                    rooms = emptyList(),
                    careLogs = emptyList(),
                    propagations = emptyList(),
                    milestones = emptyList(),
                ),
            )
        assertTrue(backupRepo.restoreBackupJson(futurePayload, replaceExisting = true).isFailure)
        assertEquals(3, conservatoryRepo.plants.first().size)

        val blankIdPayload =
            Json.encodeToString(
                VerdantPulseBackup(
                    schemaVersion = 1,
                    exportedAtEpochMillis = 1_750_000_000_000L,
                    plants =
                    listOf(
                        OwnedPlant(
                            id = "   ",
                            nickname = "Bad Plant",
                            speciesId = null,
                            commonName = "Fern",
                            botanicalName = "Nephrolepis",
                            roomId = "room-1",
                            roomName = "Sunroom",
                            potMaterial = PotMaterial.TERRACOTTA,
                            potSize = PotSize.MEDIUM,
                            substrate = SubstrateType.ALL_PURPOSE_PEAT,
                            baseWateringDays = 7,
                            mistingEnabled = false,
                            mistingIntervalDays = 2,
                            idealLightZone = LightZone.MEDIUM,
                            idealHumidityMin = 50,
                            petSafe = true,
                            dormancyAutoPause = false,
                            fertilizerCycleDays = 28,
                            npkRatioHint = "3-1-2",
                            repotCycleMonths = 12,
                            lastWateredEpochDay = 20_645L,
                            lastMistedEpochDay = null,
                            lastFertilizedEpochDay = null,
                            lastRepottedEpochDay = 20_500L,
                            snoozedUntilEpochDay = null,
                            soilDrynessRule = "Top inch dry",
                            customNotes = "",
                            photoUri = null,
                            createdAtEpochMillis = 1_750_000_000_000L,
                        ),
                    ),
                    rooms =
                    listOf(
                        RoomMicroclimate(
                            id = "room-1",
                            name = "Sunroom",
                            windowDirection = WindowDirection.SOUTH,
                            measuredLux = 2_000f,
                            measuredFootCandles = 185f,
                            humidityPercent = 50,
                            tempCelsius = 22f,
                            lastMeasuredEpochMillis = 1_750_000_000_000L,
                        ),
                    ),
                    careLogs = emptyList(),
                    propagations = emptyList(),
                    milestones = emptyList(),
                ),
            )
        assertTrue(backupRepo.restoreBackupJson(blankIdPayload, replaceExisting = true).isFailure)
        assertEquals(3, conservatoryRepo.plants.first().size)
    }

    @Test
    fun restoreBackupJson_sanitizesOutOfBoundsRoomAndPlantMetrics() = runTest {
        val raw =
            """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": -10,
              "rooms": [
                {
                  "id": "room-san",
                  "name": "   ",
                  "windowDirection": "EAST",
                  "measuredLux": -500.0,
                  "measuredFootCandles": -50.0,
                  "humidityPercent": 200,
                  "tempCelsius": 99.0,
                  "lastMeasuredEpochMillis": -1
                }
              ],
              "plants": [
                {
                  "id": "plant-san",
                  "nickname": "   ",
                  "speciesId": null,
                  "commonName": "Fern",
                  "botanicalName": "Nephrolepis",
                  "roomId": "room-san",
                  "roomName": "Sunroom",
                  "potMaterial": "TERRACOTTA",
                  "potSize": "MEDIUM",
                  "substrate": "ALL_PURPOSE_PEAT",
                  "baseWateringDays": 999,
                  "mistingEnabled": false,
                  "mistingIntervalDays": 0,
                  "idealLightZone": "MEDIUM",
                  "idealHumidityMin": 200,
                  "petSafe": true,
                  "dormancyAutoPause": false,
                  "fertilizerCycleDays": 1,
                  "npkRatioHint": "3-1-2",
                  "repotCycleMonths": 1,
                  "lastWateredEpochDay": 20645,
                  "lastMistedEpochDay": null,
                  "lastFertilizedEpochDay": null,
                  "lastRepottedEpochDay": 20500,
                  "snoozedUntilEpochDay": null,
                  "soilDrynessRule": "Top inch dry",
                  "customNotes": "",
                  "photoUri": null,
                  "createdAtEpochMillis": -5
                }
              ],
              "careLogs": [],
              "propagations": [],
              "milestones": []
            }
            """.trimIndent()

        val result = backupRepo.restoreBackupJson(raw, replaceExisting = true)
        assertTrue(result.isSuccess)
        val restored = result.getOrThrow()
        assertEquals("Greenhouse Room", restored.rooms.first().name)
        assertEquals(0f, restored.rooms.first().measuredLux, 0.001f)
        assertEquals(99, restored.rooms.first().humidityPercent)
        assertEquals(45f, restored.rooms.first().tempCelsius, 0.001f)
        assertEquals("Houseplant", restored.plants.first().nickname)
        assertEquals(45, restored.plants.first().baseWateringDays)
        assertEquals(95, restored.plants.first().idealHumidityMin)
    }
}
