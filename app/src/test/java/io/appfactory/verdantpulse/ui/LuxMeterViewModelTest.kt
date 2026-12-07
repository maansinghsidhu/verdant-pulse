package io.appfactory.verdantpulse.ui

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.data.sensor.AndroidLuxSensorSource
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.platform.LocalPreviewEntitlementRepository
import io.appfactory.verdantpulse.ui.viewmodel.LuxMeterViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class LuxMeterViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        tempDir = Files.createTempDirectory("vp_lux_vm_test").toFile()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        tempDir.deleteRecursively()
    }

    @Test
    fun androidLuxSensorSource_switchesDeterministicallyToSimulatedPreset() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = AndroidLuxSensorSource(context)
        val initial = source.readings.first()
        assertEquals(2_850f, initial.rawLux, 0.1f)

        source.setSimulatedLux(480f)
        val low = source.readings.first()
        assertEquals(480f, low.rawLux, 0.1f)
        assertTrue(low.isSimulated)
    }

    @Test
    fun luxMeterViewModel_presetChangeIsNotPollutedByFeedbackEmissions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStoreScope = TestScope(testDispatcher + Job())
        val prefsStore =
            PreferenceDataStoreFactory.create(scope = dataStoreScope) {
                File(tempDir, "prefs.preferences_pb")
            }
        val entitlementStore =
            PreferenceDataStoreFactory.create(scope = dataStoreScope) {
                File(tempDir, "entitlements.preferences_pb")
            }
        val container =
            AppContainer(
                context = context,
                userPreferencesRepositoryOverride = UserPreferencesRepository(prefsStore),
                entitlementRepositoryOverride =
                LocalPreviewEntitlementRepository(
                    dataStore = entitlementStore,
                    scope = dataStoreScope,
                ),
            )
        val vm = LuxMeterViewModel(container)
        val collector = launch(Dispatchers.Default) { vm.uiState.collect {} }

        try {
            vm.setSimulatedLux(1_950f)
            val mediumState =
                withTimeout(5_000L) {
                    vm.uiState.first { it.zone == LightZone.MEDIUM && it.simulatedPresetLux == 1_950f }
                }
            assertEquals(1_950f, mediumState.lux, 0.5f)

            vm.setSimulatedLux(480f)
            val lowState =
                withTimeout(5_000L) {
                    vm.uiState.first { it.zone == LightZone.LOW && it.simulatedPresetLux == 480f }
                }
            assertEquals(480f, lowState.lux, 0.5f)
            assertTrue(lowState.isSimulated)

            vm.clearFeedback()
            val afterClear =
                withTimeout(5_000L) {
                    vm.uiState.first { it.feedbackMessage == null }
                }
            assertEquals(LightZone.LOW, afterClear.zone)
            assertEquals(480f, afterClear.lux, 0.5f)

            vm.setSimulatedLux(11_840f)
            val directState =
                withTimeout(5_000L) {
                    vm.uiState.first { it.zone == LightZone.DIRECT && it.simulatedPresetLux == 11_840f }
                }
            assertEquals(11_840f, directState.lux, 0.5f)
        } finally {
            collector.cancel()
            container.database.close()
        }
    }
}
