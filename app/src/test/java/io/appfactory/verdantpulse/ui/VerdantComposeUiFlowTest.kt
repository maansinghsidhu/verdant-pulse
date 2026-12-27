package io.appfactory.verdantpulse.ui

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.verdantpulse.data.repository.PlantWithCadence
import io.appfactory.verdantpulse.data.seed.StarterConservatoryData
import io.appfactory.verdantpulse.domain.engine.EvapotranspirationCalculator
import io.appfactory.verdantpulse.domain.engine.MicroclimateMatrixAnalyzer
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.Season
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.platform.AuthProviderKind
import io.appfactory.verdantpulse.platform.BillingPlanOption
import io.appfactory.verdantpulse.platform.DistributionInfo
import io.appfactory.verdantpulse.ui.components.ExternalIntentHelper
import io.appfactory.verdantpulse.ui.screens.care.CareQueueScreen
import io.appfactory.verdantpulse.ui.screens.settings.AuthScreen
import io.appfactory.verdantpulse.ui.screens.settings.SettingsScreen
import io.appfactory.verdantpulse.ui.screens.settings.SubscriptionScreen
import io.appfactory.verdantpulse.ui.screens.species.SpeciesLibraryScreen
import io.appfactory.verdantpulse.ui.screens.studio.ProStudioScreen
import io.appfactory.verdantpulse.ui.theme.VerdantPulseTheme
import io.appfactory.verdantpulse.ui.viewmodel.ConservatoryUiState
import io.appfactory.verdantpulse.ui.viewmodel.ProStudioUiState
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class VerdantComposeUiFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun careQueueScreen_rendersEmptyStateInDarkTheme() {
        composeRule.setContent {
            VerdantPulseTheme(darkTheme = true) {
                CareQueueScreen(
                    uiState = ConservatoryUiState(isLoading = false, careQueue = emptyList()),
                    preselectedSpecies = null,
                    onClearPreselectedSpecies = {},
                    onWaterPlant = { _, _ -> },
                    onMistPlant = { _, _ -> },
                    onSnoozePlant = { _, _ -> },
                    onAddPlant = {},
                    onDeletePlant = { _, _ -> },
                    onRestoreStarter = {},
                )
            }
        }
        composeRule.onNodeWithText("Your conservatory is quiet").assertIsDisplayed()
        composeRule.onNodeWithTag("fab_add_plant").assertIsDisplayed()
    }

    @Test
    fun speciesLibraryScreen_filtersBySearchAndPetSafeChip() {
        val sample = sampleSpeciesList()
        composeRule.setContent {
            VerdantPulseTheme {
                SpeciesLibraryScreen(allSpecies = sample, onAddFromSpecies = {})
            }
        }

        composeRule.onNodeWithTag("chip_pet_safe").performClick()
        composeRule.onNodeWithText("Orbifolia Prayer Plant").assertIsDisplayed()

        composeRule.onNodeWithTag("input_species_search").performTextInput("Orbifolia")
        composeRule.onNodeWithText("Orbifolia Prayer Plant").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_expandsDeveloperPreviewAndTogglesProPreview() {
        var toggledPro = false
        composeRule.setContent {
            VerdantPulseTheme {
                SettingsScreen(
                    uiState = SettingsUiState(tier = AppTier.FREE),
                    onOpenAuth = {},
                    onOpenSubscription = {},
                    onSyncNow = {},
                    onSignOut = {},
                    onRequestDeleteAccount = {},
                    onReauthGoogleAndDelete = {},
                    onReauthPasswordAndDelete = {},
                    onDismissReauthForDelete = {},
                    onToggleProPreview = { toggledPro = it },
                    onSelectThemeMode = {},
                    onToggleDynamicColor = {},
                    onSelectLightUnit = {},
                    onToggleHaptics = {},
                    onToggleSouthernHemisphere = {},
                    onSelectSeasonOverride = {},
                    onExportJson = {},
                    onRestoreJson = {},
                    onRestoreStarter = {},
                    onClearExportCache = {},
                    onShowStatus = {},
                )
            }
        }

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(6)
        composeRule.onNodeWithTag("section_developer_preview").performScrollTo().performClick()
        composeRule.onNodeWithTag("switch_pro_preview").performScrollTo().performClick()
        assertTrue(toggledPro)
    }

    @Test
    fun settingsScreen_signedInShowsLogoutAndTwoStepDeleteDialogs() {
        var signedOut = false
        var deleteRequested = false
        val signedInState =
            SettingsUiState(
                supportsCloudAccounts = true,
                accountState =
                AccountState.SignedIn(
                    uid = "uid-clara",
                    displayName = "Clara Botanist",
                    email = "clara@verdant.org",
                    provider = "Google",
                    providerKind = AuthProviderKind.GOOGLE,
                ),
            )
        composeRule.setContent {
            VerdantPulseTheme {
                SettingsScreen(
                    uiState = signedInState,
                    onOpenAuth = {},
                    onOpenSubscription = {},
                    onSyncNow = {},
                    onSignOut = { signedOut = true },
                    onRequestDeleteAccount = { deleteRequested = true },
                    onReauthGoogleAndDelete = {},
                    onReauthPasswordAndDelete = {},
                    onDismissReauthForDelete = {},
                    onToggleProPreview = {},
                    onSelectThemeMode = {},
                    onToggleDynamicColor = {},
                    onSelectLightUnit = {},
                    onToggleHaptics = {},
                    onToggleSouthernHemisphere = {},
                    onSelectSeasonOverride = {},
                    onExportJson = {},
                    onRestoreJson = {},
                    onRestoreStarter = {},
                    onClearExportCache = {},
                    onShowStatus = {},
                )
            }
        }

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        composeRule.onNodeWithTag("btn_logout").performScrollTo().performClick()
        composeRule.onNodeWithText("Log Out of Cloud Sync?").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_confirm_logout").performClick()
        assertTrue(signedOut)

        composeRule.onNodeWithTag("btn_delete_account").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete Cloud Account?").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_delete_account_step1").performClick()
        composeRule.onNodeWithText("Final Confirmation").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_delete_account_confirm").performClick()
        assertTrue(deleteRequested)
    }

    @Test
    fun proStudioScreen_showsUnlockGateWhenFree() {
        var viewedPlans = false
        composeRule.setContent {
            VerdantPulseTheme {
                ProStudioScreen(
                    uiState = ProStudioUiState(tier = AppTier.FREE),
                    onViewPlans = { viewedPlans = true },
                    onCreatePropagation = {},
                    onAddMilestone = {},
                    onMarkFertilized = { _, _ -> },
                    onMarkRepotted = { _, _ -> },
                    onRelocatePlant = { _, _ -> },
                    onUpsertRoom = {},
                    onUpdateDraft = {},
                    onExportPdf = {},
                    onExportPng = {},
                )
            }
        }
        composeRule.onNodeWithTag("btn_unlock_pro_preview").performScrollTo().performClick()
        assertTrue(viewedPlans)
    }

    @Test
    fun authScreen_rendersGoogleEmailTogglePasswordVisibilityAndContinueOffline() {
        var continuedOffline = false
        composeRule.setContent {
            VerdantPulseTheme {
                AuthScreen(
                    uiState = SettingsUiState(supportsCloudAccounts = true),
                    onContinueWithGoogle = {},
                    onSignInWithEmail = { _, _ -> },
                    onCreateAccountWithEmail = { _, _, _ -> },
                    onSendPasswordReset = {},
                    onDismissMessages = {},
                    onContinueOffline = { continuedOffline = true },
                )
            }
        }

        composeRule.onNodeWithTag("btn_google_signin").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("chip_auth_signin").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("chip_auth_signup").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_auth_name").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("chip_auth_signin").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_auth_name").assertDoesNotExist()
        composeRule.onNodeWithTag("btn_forgot_password").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("input_auth_password").performScrollTo().performTextInput("fern123")
        composeRule.onNodeWithContentDescription("Show password").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Hide password").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_auth_continue_offline").performScrollTo().performClick()
        assertTrue(continuedOffline)
    }

    @Test
    fun subscriptionScreen_rendersComparisonSelectablePlansAndHidesInternalFlags() {
        var restored = false
        composeRule.setContent {
            VerdantPulseTheme {
                SubscriptionScreen(
                    uiState = SettingsUiState(tier = AppTier.FREE, isBillingLive = false),
                    onBack = {},
                    onUpgradeSelected = {},
                    onRestorePurchases = { restored = true },
                    onShowMessage = {},
                )
            }
        }

        composeRule.onAllNodesWithText("BILLING_ENABLED", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("LOCAL_PREVIEW_UNLOCK", substring = true).assertCountEquals(0)

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(2)
        composeRule.onNodeWithText("Free vs Pro Conservatory").assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        composeRule.onNodeWithTag("plan_card_monthly").performScrollTo().performClick()
        composeRule.onNodeWithTag("plan_card_yearly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("plan_card_lifetime").performScrollTo().performClick()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(4)
        if (!DistributionInfo.IS_FOSS) {
            composeRule.onNodeWithText("Preview Lifetime Plan ($39.99 once)").assertIsDisplayed()
            composeRule.onNodeWithTag("btn_restore_purchases").performScrollTo().performClick()
            assertTrue(restored)
        } else {
            composeRule.onNodeWithTag("btn_restore_purchases").assertDoesNotExist()
        }
    }

    @Test
    fun settingsScreen_studioHubPrivacyAndDeleteAccountLinksLaunchUrls() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = Shadows.shadowOf(app)
        val signedInState =
            SettingsUiState(
                supportsCloudAccounts = true,
                accountState =
                AccountState.SignedIn(
                    uid = "uid-clara",
                    displayName = "Clara Botanist",
                    email = "clara@verdant.org",
                    provider = "Google",
                    providerKind = AuthProviderKind.GOOGLE,
                ),
            )
        composeRule.setContent {
            VerdantPulseTheme {
                SettingsScreen(
                    uiState = signedInState,
                    onOpenAuth = {},
                    onOpenSubscription = {},
                    onSyncNow = {},
                    onSignOut = {},
                    onRequestDeleteAccount = {},
                    onReauthGoogleAndDelete = {},
                    onReauthPasswordAndDelete = {},
                    onDismissReauthForDelete = {},
                    onToggleProPreview = {},
                    onSelectThemeMode = {},
                    onToggleDynamicColor = {},
                    onSelectLightUnit = {},
                    onToggleHaptics = {},
                    onToggleSouthernHemisphere = {},
                    onSelectSeasonOverride = {},
                    onExportJson = {},
                    onRestoreJson = {},
                    onRestoreStarter = {},
                    onClearExportCache = {},
                    onShowStatus = {},
                )
            }
        }

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        composeRule.onNodeWithTag("btn_studio_delete_account_link").performScrollTo().performClick()
        val deleteIntent = shadowApp.nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, deleteIntent.action)
        assertEquals(ExternalIntentHelper.STUDIO_DELETE_ACCOUNT_URL, deleteIntent.dataString)

        composeRule.onNodeWithTag("btn_delete_account").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_dialog_delete_account_web").performClick()
        val dialogDeleteIntent = shadowApp.nextStartedActivity
        assertEquals(ExternalIntentHelper.STUDIO_DELETE_ACCOUNT_URL, dialogDeleteIntent.dataString)
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(4)
        composeRule.onNodeWithTag("btn_studio_privacy_link").performScrollTo().performClick()
        val privacyIntent = shadowApp.nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, privacyIntent.action)
        assertEquals(ExternalIntentHelper.STUDIO_PRIVACY_POLICY_URL, privacyIntent.dataString)

        composeRule.onNodeWithTag("btn_privacy_policy").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_dialog_online_privacy").performClick()
        val dialogPrivacyIntent = shadowApp.nextStartedActivity
        assertEquals(ExternalIntentHelper.STUDIO_PRIVACY_POLICY_URL, dialogPrivacyIntent.dataString)
    }

    @Test
    fun careQueueScreen_invokesWaterSnoozeMistAndDeleteConfirmCallbacks() {
        val rooms = StarterConservatoryData.starterRooms(1_750_000_000_000L)
        val plants = StarterConservatoryData.starterPlants(20_650L, 1_750_000_000_000L)
        val queue =
            plants.map { p ->
                val room = rooms.firstOrNull { it.id == p.roomId }
                PlantWithCadence(
                    plant = p,
                    cadence = EvapotranspirationCalculator.computeWateringCadence(p, Season.SPRING, room, 20_650L),
                    room = room,
                )
            }
        var wateredId = ""
        var snoozedId = ""
        var mistedId = ""
        var deletedId = ""

        composeRule.setContent {
            VerdantPulseTheme {
                CareQueueScreen(
                    uiState =
                    ConservatoryUiState(
                        isLoading = false,
                        careQueue = queue,
                        dueCount = 1,
                        rooms = rooms,
                    ),
                    preselectedSpecies = null,
                    onClearPreselectedSpecies = {},
                    onWaterPlant = { id, _ -> wateredId = id },
                    onMistPlant = { id, _ -> mistedId = id },
                    onSnoozePlant = { id, _ -> snoozedId = id },
                    onAddPlant = {},
                    onDeletePlant = { id, _ -> deletedId = id },
                    onRestoreStarter = {},
                )
            }
        }

        composeRule.onNodeWithTag("btn_water_plant-monstera-1").performScrollTo().performClick()
        assertEquals("plant-monstera-1", wateredId)

        composeRule.onNodeWithTag("btn_snooze_plant-monstera-1").performScrollTo().performClick()
        assertEquals("plant-monstera-1", snoozedId)

        composeRule.onNodeWithTag("btn_mist_plant-monstera-1").performScrollTo().performClick()
        assertEquals("plant-monstera-1", mistedId)

        composeRule.onNodeWithTag("btn_delete_plant-monstera-1").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_confirm_delete_plant").performClick()
        assertEquals("plant-monstera-1", deletedId)
    }

    @Test
    fun proStudioScreen_matrixAddRoomDisabledWhenBlankAndEnabledWhenTyped() {
        val rooms = StarterConservatoryData.starterRooms(1_750_000_000_000L)
        val plants = StarterConservatoryData.starterPlants(20_650L, 1_750_000_000_000L)
        val matrix = MicroclimateMatrixAnalyzer.analyzeMatrix(plants, rooms, emptyMap())
        var createdRoomName = ""

        composeRule.setContent {
            VerdantPulseTheme {
                ProStudioScreen(
                    uiState =
                    ProStudioUiState(
                        tier = AppTier.PRO,
                        matrixSummary = matrix,
                        rooms = rooms,
                    ),
                    onViewPlans = {},
                    onCreatePropagation = {},
                    onAddMilestone = {},
                    onMarkFertilized = { _, _ -> },
                    onMarkRepotted = { _, _ -> },
                    onRelocatePlant = { _, _ -> },
                    onUpsertRoom = { createdRoomName = it.name },
                    onUpdateDraft = {},
                    onExportPdf = {},
                    onExportPng = {},
                )
            }
        }

        composeRule.onNodeWithTag("studio_tab_matrix").performClick()
        composeRule.onNodeWithTag("btn_add_room").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("input_new_room_name").performScrollTo().performTextInput("Sun Porch")
        composeRule.onNodeWithTag("btn_add_room").performScrollTo().assertIsEnabled().performClick()
        assertEquals("Sun Porch", createdRoomName)
    }

    @Test
    fun billingPlanOption_andMicroclimateAnalyzer_handlePlayIdsAndNonFiniteInput() {
        assertEquals("verdantpulse_pro_monthly", BillingPlanOption.MONTHLY.id)
        assertEquals("verdantpulse_pro_yearly", BillingPlanOption.YEARLY.id)
        assertEquals("verdantpulse_pro_lifetime", BillingPlanOption.LIFETIME.id)
        assertTrue(BillingPlanOption.MONTHLY.isSubscription)
        assertTrue(BillingPlanOption.YEARLY.isSubscription)
        assertEquals(false, BillingPlanOption.LIFETIME.isSubscription)

        val rooms = StarterConservatoryData.starterRooms(1_750_000_000_000L).mapIndexed { index, room ->
            if (index == 0) room.copy(measuredFootCandles = Float.NaN) else room
        }
        val plants = StarterConservatoryData.starterPlants(20_650L, 1_750_000_000_000L)
        val matrix = MicroclimateMatrixAnalyzer.analyzeMatrix(plants, rooms, emptyMap())
        assertEquals(plants.size, matrix.plantMatches.size)
        assertTrue(matrix.overallHarmonyPercent in 0..100)
    }

    private fun sampleSpeciesList(): List<PlantSpecies> = listOf(
        PlantSpecies(
            id = "calathea-orbifolia",
            commonName = "Orbifolia Prayer Plant",
            botanicalName = "Goeppertia orbifolia",
            family = "Marantaceae",
            idealLightZone = LightZone.BRIGHT_INDIRECT,
            acceptedLightZones = listOf(LightZone.MEDIUM, LightZone.BRIGHT_INDIRECT),
            minFootCandles = 100,
            idealFootCandles = 280,
            maxFootCandles = 560,
            baseWateringDays = 6,
            soilDrynessRule = "Top 1 inch moist",
            idealHumidityMin = 60,
            idealHumidityMax = 80,
            mistingBeneficial = true,
            petSafe = true,
            toxicityNote = "Non-toxic",
            dormancySensitive = true,
            recommendedSubstrate = SubstrateType.MOISTURE_RETENTIVE,
            fertilizerCycleDaysActive = 28,
            npkRatioHint = "3-1-2",
            repotCycleMonths = 16,
            difficulty = "Moderate",
            careNotes = "Use filtered water.",
        ),
        PlantSpecies(
            id = "monstera-deliciosa",
            commonName = "Swiss Cheese Plant",
            botanicalName = "Monstera deliciosa",
            family = "Araceae",
            idealLightZone = LightZone.BRIGHT_INDIRECT,
            acceptedLightZones = listOf(LightZone.MEDIUM, LightZone.BRIGHT_INDIRECT),
            minFootCandles = 120,
            idealFootCandles = 420,
            maxFootCandles = 780,
            baseWateringDays = 8,
            soilDrynessRule = "Top 2 inches dry",
            idealHumidityMin = 50,
            idealHumidityMax = 75,
            mistingBeneficial = true,
            petSafe = false,
            toxicityNote = "Toxic",
            dormancySensitive = true,
            recommendedSubstrate = SubstrateType.CHUNKY_AROID,
            fertilizerCycleDaysActive = 28,
            npkRatioHint = "3-1-2",
            repotCycleMonths = 18,
            difficulty = "Easy",
            careNotes = "Bright filtered light.",
        ),
    )
}
