package io.appfactory.verdantpulse.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.VerdantPulseApplication
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.ui.screens.care.CareQueueScreen
import io.appfactory.verdantpulse.ui.screens.lux.LuxMeterScreen
import io.appfactory.verdantpulse.ui.screens.settings.SettingsScreen
import io.appfactory.verdantpulse.ui.screens.species.SpeciesLibraryScreen
import io.appfactory.verdantpulse.ui.screens.studio.ProStudioScreen
import io.appfactory.verdantpulse.ui.theme.VerdantPulseTheme
import io.appfactory.verdantpulse.ui.viewmodel.ConservatoryViewModel
import io.appfactory.verdantpulse.ui.viewmodel.LuxMeterViewModel
import io.appfactory.verdantpulse.ui.viewmodel.ProStudioViewModel
import io.appfactory.verdantpulse.ui.viewmodel.SettingsViewModel
import io.appfactory.verdantpulse.ui.viewmodel.VerdantViewModelFactory

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    initialTabRoute: String = VerdantTab.CARE.route,
    containerOverride: AppContainer? = null,
) {
    val context = LocalContext.current
    val container =
        remember(context, containerOverride) {
            containerOverride
                ?: (context.applicationContext as? VerdantPulseApplication)?.container
                ?: AppContainer(context.applicationContext)
        }
    val factory = remember(container) { VerdantViewModelFactory(container) }
    val conservatoryVm: ConservatoryViewModel = viewModel(factory = factory)
    val luxVm: LuxMeterViewModel = viewModel(factory = factory)
    val studioVm: ProStudioViewModel = viewModel(factory = factory)
    val settingsVm: SettingsViewModel = viewModel(factory = factory)

    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
    val startDestination =
        VerdantTab.entries.firstOrNull { it.route == initialTabRoute }?.route ?: VerdantTab.CARE.route
    val navController = rememberNavController()

    VerdantPulseTheme(dynamicColor = settingsState.preferences.dynamicColorEnabled) {
        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = { VerdantBottomBar(navController = navController, fallbackRoute = startDestination) },
        ) { innerPadding ->
            VerdantNavHost(
                navController = navController,
                startDestination = startDestination,
                conservatoryVm = conservatoryVm,
                luxVm = luxVm,
                studioVm = studioVm,
                settingsVm = settingsVm,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun VerdantBottomBar(navController: NavHostController, fallbackRoute: String) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: fallbackRoute
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        VerdantTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
                modifier = Modifier.testTag(tab.tag),
            )
        }
    }
}

@Composable
private fun VerdantNavHost(
    navController: NavHostController,
    startDestination: String,
    conservatoryVm: ConservatoryViewModel,
    luxVm: LuxMeterViewModel,
    studioVm: ProStudioViewModel,
    settingsVm: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val conservatoryState by conservatoryVm.uiState.collectAsStateWithLifecycle()
    val luxState by luxVm.uiState.collectAsStateWithLifecycle()
    val studioState by studioVm.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
    var pendingSpeciesForAdd by remember { mutableStateOf<PlantSpecies?>(null) }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(VerdantTab.CARE.route) {
            CareQueueScreen(
                uiState = conservatoryState,
                preselectedSpecies = pendingSpeciesForAdd,
                onClearPreselectedSpecies = { pendingSpeciesForAdd = null },
                onWaterPlant = conservatoryVm::markWatered,
                onMistPlant = conservatoryVm::markMisted,
                onSnoozePlant = { id, name -> conservatoryVm.snoozePlant(id, name, days = 2) },
                onAddPlant = conservatoryVm::addPlant,
                onDeletePlant = conservatoryVm::deletePlant,
                onRestoreStarter = conservatoryVm::restoreStarterSample,
            )
        }
        composable(VerdantTab.LUX.route) {
            LuxMeterScreen(
                uiState = luxState,
                onSimulateLux = luxVm::setSimulatedLux,
                onCalibrationChange = luxVm::setCalibrationFactor,
                onSaveToRoom = luxVm::saveReadingToRoom,
            )
        }
        composable(VerdantTab.SPECIES.route) {
            SpeciesLibraryScreen(
                allSpecies = conservatoryState.allSpecies,
                onAddFromSpecies = { species ->
                    pendingSpeciesForAdd = species
                    navController.navigate(VerdantTab.CARE.route) { launchSingleTop = true }
                },
            )
        }
        composable(VerdantTab.STUDIO.route) {
            ProStudioScreen(
                uiState = studioState,
                onUnlockProPreview = studioVm::unlockProPreview,
                onCreatePropagation = studioVm::createPropagation,
                onAddMilestone = studioVm::addMilestone,
                onMarkFertilized = studioVm::markFertilized,
                onMarkRepotted = studioVm::markRepotted,
                onRelocatePlant = studioVm::relocatePlantToRoom,
                onUpsertRoom = studioVm::upsertRoom,
                onUpdateDraft = studioVm::updateCareSheetDraft,
                onExportPdf = { studioVm.exportCareSheet(asPdf = true) },
                onExportPng = { studioVm.exportCareSheet(asPdf = false) },
            )
        }
        composable(VerdantTab.SETTINGS.route) {
            SettingsScreen(
                uiState = settingsState,
                onToggleProPreview = settingsVm::setProPreviewEnabled,
                onToggleDynamicColor = settingsVm::setDynamicColor,
                onToggleSouthernHemisphere = settingsVm::setSouthernHemisphere,
                onSelectSeasonOverride = settingsVm::setSeasonOverride,
                onExportJson = settingsVm::exportBackupJson,
                onRestoreJson = settingsVm::restoreBackupJson,
                onRestoreStarter = conservatoryVm::restoreStarterSample,
                onSignIn = settingsVm::signIn,
                onSignOut = settingsVm::signOut,
            )
        }
    }
}
