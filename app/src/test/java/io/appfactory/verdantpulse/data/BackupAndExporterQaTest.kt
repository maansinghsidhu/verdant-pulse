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
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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
}
