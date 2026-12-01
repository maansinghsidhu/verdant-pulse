package io.appfactory.verdantpulse.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.appfactory.verdantpulse.data.local.VerdantPulseDatabase
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.repository.AddMilestoneRequest
import io.appfactory.verdantpulse.data.repository.AddPlantRequest
import io.appfactory.verdantpulse.data.repository.BackupRepository
import io.appfactory.verdantpulse.data.repository.CareActionRepository
import io.appfactory.verdantpulse.data.repository.ConservatoryRepository
import io.appfactory.verdantpulse.data.repository.CreatePropagationRequest
import io.appfactory.verdantpulse.data.repository.PropagationRepository
import io.appfactory.verdantpulse.data.repository.RoomRepository
import io.appfactory.verdantpulse.data.repository.SpeciesRepository
import io.appfactory.verdantpulse.domain.model.PotMaterial
import io.appfactory.verdantpulse.domain.model.PotSize
import io.appfactory.verdantpulse.domain.model.PropagationMedium
import io.appfactory.verdantpulse.domain.model.PropagationStage
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.SubstrateType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ConservatoryDatabaseAndRepositoryTest {
    private lateinit var context: Context
    private lateinit var database: VerdantPulseDatabase
    private lateinit var tempDir: File
    private lateinit var prefsRepo: UserPreferencesRepository
    private lateinit var speciesRepo: SpeciesRepository
    private lateinit var roomRepo: RoomRepository
    private lateinit var conservatoryRepo: ConservatoryRepository
    private lateinit var careActionRepo: CareActionRepository
    private lateinit var propagationRepo: PropagationRepository
    private lateinit var backupRepo: BackupRepository
    private val fixedEpochDay = 20_600L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = VerdantPulseDatabase.createInMemory(context)
        tempDir = Files.createTempDirectory("vp_repo_test").toFile()
        val scope = TestScope(UnconfinedTestDispatcher() + Job())
        val dataStore =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "user_prefs.preferences_pb")
            }
        prefsRepo = UserPreferencesRepository(dataStore)
        speciesRepo =
            SpeciesRepository(
                context = context,
                speciesDao = database.plantSpeciesDao(),
                preferencesRepository = prefsRepo,
            )
        roomRepo =
            RoomRepository(
                roomDao = database.roomMicroclimateDao(),
                clockMillis = { 1_750_000_000_000L },
            )
        conservatoryRepo =
            ConservatoryRepository(
                plantDao = database.ownedPlantDao(),
                roomDao = database.roomMicroclimateDao(),
                careLogDao = database.careLogDao(),
                preferencesRepository = prefsRepo,
                clockEpochDay = { fixedEpochDay },
                clockMillis = { 1_750_000_000_000L },
            )
        careActionRepo =
            CareActionRepository(
                plantDao = database.ownedPlantDao(),
                careLogDao = database.careLogDao(),
                clockEpochDay = { fixedEpochDay },
                clockMillis = { 1_750_000_000_000L },
            )
        propagationRepo =
            PropagationRepository(
                projectDao = database.propagationProjectDao(),
                milestoneDao = database.growthMilestoneDao(),
                clockEpochDay = { fixedEpochDay },
            )
        backupRepo =
            BackupRepository(
                database = database,
                preferencesRepository = prefsRepo,
                clockMillis = { 1_750_000_000_000L },
            )
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun speciesRepository_loadsBundledAssetCatalogAndFiltersCorrectly() = runTest {
        speciesRepo.ensureBundledCatalogLoaded()
        val all = speciesRepo.allSpecies.first()
        assertTrue("Expected >= 125 species in Room", all.size >= 125)

        val calathea = speciesRepo.filterSpecies(all, query = "calathea", null, petSafeOnly = true, null)
        assertTrue(calathea.isNotEmpty())
        assertTrue(calathea.all { it.petSafe })
    }

    @Test
    fun conservatoryRepository_seedsAddsWatersSnoozesAndRoundTripsBackupJson() = runTest {
        speciesRepo.ensureBundledCatalogLoaded()
        conservatoryRepo.ensureStarterDataIfNeeded()
        propagationRepo.ensureStarterPropagationIfEmpty()

        val rooms = roomRepo.rooms.first()
        assertEquals(4, rooms.size)

        val initialPlants = conservatoryRepo.plants.first()
        assertEquals(3, initialPlants.size)

        val hoya = speciesRepo.getSpeciesById("hoya-carnosa")
        assertNotNull(hoya)

        val added =
            conservatoryRepo.addPlantFromSpecies(
                AddPlantRequest(
                    nickname = "Kitchen Hoya",
                    species = hoya,
                    room = rooms.first(),
                    potMaterial = PotMaterial.TERRACOTTA,
                    potSize = PotSize.SMALL,
                    substrate = SubstrateType.CHUNKY_AROID,
                    baseWateringDays = 10,
                    mistingEnabled = true,
                    customNotes = "Hanging hook",
                ),
            )

        assertEquals(4, conservatoryRepo.plants.first().size)

        careActionRepo.markWatered(added.id)
        val afterWater = conservatoryRepo.plants.first().first { it.id == added.id }
        assertEquals(fixedEpochDay, afterWater.lastWateredEpochDay)

        careActionRepo.snoozePlant(added.id, extraDays = 3)
        val afterSnooze = conservatoryRepo.plants.first().first { it.id == added.id }
        assertEquals(fixedEpochDay + 3, afterSnooze.snoozedUntilEpochDay)

        val queue = conservatoryRepo.buildCareQueue(conservatoryRepo.plants.first(), rooms, Season.SPRING)
        assertEquals(4, queue.size)

        val prop =
            propagationRepo.createProject(
                CreatePropagationRequest(
                    title = "Hoya Tip",
                    speciesName = "Hoya carnosa",
                    medium = PropagationMedium.PERLITE,
                ),
            )
        propagationRepo.addMilestone(
            AddMilestoneRequest(
                projectId = prop.id,
                stage = PropagationStage.ROOT_NUBS,
                rootLengthMm = 18,
                leafCount = 2,
                caption = "Root nubs visible",
            ),
        )
        val props = propagationRepo.propagationsWithProgress.first()
        assertEquals(2, props.size)

        val backupJson = backupRepo.exportBackupJson()
        database.ownedPlantDao().deleteAll()
        assertEquals(0, conservatoryRepo.plants.first().size)

        val restoreResult = backupRepo.restoreBackupJson(backupJson, replaceExisting = true)
        assertTrue(restoreResult.isSuccess)
        assertEquals(4, conservatoryRepo.plants.first().size)
        assertEquals(2, propagationRepo.propagationsWithProgress.first().size)
    }
}
