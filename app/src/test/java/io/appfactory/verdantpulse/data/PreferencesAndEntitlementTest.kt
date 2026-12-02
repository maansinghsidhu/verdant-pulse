package io.appfactory.verdantpulse.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.appfactory.verdantpulse.data.prefs.LightUnit
import io.appfactory.verdantpulse.data.prefs.ThemeMode
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.EntitlementSource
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
class PreferencesAndEntitlementTest {
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("vp_prefs_test").toFile()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun localPreviewEntitlementRepository_togglesAndPersistsFreeAndPro() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher() + Job())
        val dataStore =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "entitlements.preferences_pb")
            }

        val repo = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = scope)
        assertEquals(AppTier.FREE, repo.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)
        assertFalse(repo.isBillingLive)

        repo.setPreviewTier(AppTier.PRO)
        assertEquals(AppTier.PRO, repo.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)

        val freshRepo = LocalPreviewEntitlementRepository(dataStore = dataStore, scope = scope)
        freshRepo.refreshEntitlements()
        assertEquals(AppTier.PRO, freshRepo.tier.value)

        freshRepo.setPreviewTier(AppTier.FREE)
        assertEquals(AppTier.FREE, freshRepo.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, freshRepo.source.value)
    }

    @Test
    fun userPreferencesRepository_persistsSeasonOverrideCalibrationAndDynamicColor() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher() + Job())
        val dataStore =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "user_prefs.preferences_pb")
            }

        val prefsRepo = UserPreferencesRepository(dataStore)
        val defaults = prefsRepo.preferences.first()
        assertFalse(defaults.dynamicColorEnabled)
        assertFalse(defaults.southernHemisphere)
        assertEquals(1.0f, defaults.luxCalibrationFactor, 0.001f)

        prefsRepo.setDynamicColorEnabled(true)
        prefsRepo.setSouthernHemisphere(true)
        prefsRepo.setSeasonOverride(Season.WINTER)
        prefsRepo.setLuxCalibrationFactor(1.25f)

        val updated = prefsRepo.preferences.first()
        assertTrue(updated.dynamicColorEnabled)
        assertTrue(updated.southernHemisphere)
        assertEquals(Season.WINTER, updated.seasonOverride)
        assertEquals(1.25f, updated.luxCalibrationFactor, 0.001f)
    }

    @Test
    fun userPreferencesRepository_persistsThemeLightUnitHapticsAndCloudSyncTimestamp() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher() + Job())
        val dataStore =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(tempDir, "user_prefs_ui.preferences_pb")
            }

        val prefsRepo = UserPreferencesRepository(dataStore)
        val defaults = prefsRepo.preferences.first()
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(LightUnit.FOOT_CANDLES, defaults.preferredLightUnit)
        assertTrue(defaults.hapticsEnabled)
        assertEquals(null, defaults.lastCloudSyncEpochMillis)

        val syncTimestamp = 1_750_000_123_000L
        prefsRepo.setThemeMode(ThemeMode.DARK)
        prefsRepo.setPreferredLightUnit(LightUnit.LUX)
        prefsRepo.setHapticsEnabled(false)
        prefsRepo.setLastCloudSyncEpochMillis(syncTimestamp)

        val updated = prefsRepo.preferences.first()
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertEquals(LightUnit.LUX, updated.preferredLightUnit)
        assertFalse(updated.hapticsEnabled)
        assertEquals(syncTimestamp, updated.lastCloudSyncEpochMillis)

        prefsRepo.setLastCloudSyncEpochMillis(null)
        assertEquals(null, prefsRepo.preferences.first().lastCloudSyncEpochMillis)
    }
}
