package io.appfactory.verdantpulse.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import io.appfactory.verdantpulse.domain.model.LightZone
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.domain.model.SubstrateType
import io.appfactory.verdantpulse.platform.AppTier
import io.appfactory.verdantpulse.ui.screens.care.CareQueueScreen
import io.appfactory.verdantpulse.ui.screens.settings.SettingsScreen
import io.appfactory.verdantpulse.ui.screens.species.SpeciesLibraryScreen
import io.appfactory.verdantpulse.ui.screens.studio.ProStudioScreen
import io.appfactory.verdantpulse.ui.theme.VerdantPulseTheme
import io.appfactory.verdantpulse.ui.viewmodel.ConservatoryUiState
import io.appfactory.verdantpulse.ui.viewmodel.ProStudioUiState
import io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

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
        val sample =
            listOf(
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
    fun settingsAndProStudio_reflectFreeAndProPreviewStates() {
        var toggledPro = false
        composeRule.setContent {
            VerdantPulseTheme {
                SettingsScreen(
                    uiState = SettingsUiState(tier = AppTier.FREE),
                    onToggleProPreview = { toggledPro = it },
                    onToggleDynamicColor = {},
                    onToggleSouthernHemisphere = {},
                    onSelectSeasonOverride = {},
                    onExportJson = {},
                    onRestoreJson = {},
                    onRestoreStarter = {},
                    onSignIn = {},
                    onSignOut = {},
                )
            }
        }
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        assertTrue(toggledPro)
    }

    @Test
    fun proStudioScreen_showsUnlockGateWhenFree() {
        var unlocked = false
        composeRule.setContent {
            VerdantPulseTheme {
                ProStudioScreen(
                    uiState = ProStudioUiState(tier = AppTier.FREE),
                    onUnlockProPreview = { unlocked = true },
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
        assertTrue(unlocked)
    }
}
