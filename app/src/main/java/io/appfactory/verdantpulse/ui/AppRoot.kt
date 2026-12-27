package io.appfactory.verdantpulse.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.VerdantPulseApplication
import io.appfactory.verdantpulse.data.prefs.ThemeMode
import io.appfactory.verdantpulse.domain.model.PlantSpecies
import io.appfactory.verdantpulse.ui.screens.care.CareQueueScreen
import io.appfactory.verdantpulse.ui.screens.lux.LuxMeterScreen
import io.appfactory.verdantpulse.ui.screens.settings.AuthScreen
import io.appfactory.verdantpulse.ui.screens.settings.SettingsScreen
import io.appfactory.verdantpulse.ui.screens.settings.SubscriptionScreen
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
    requestedTabRoute: String? = null,
    onConsumeRequestedTab: () -> Unit = {},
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
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, settingsState.isBillingLive) {
        if (!settingsState.isBillingLive) return@DisposableEffect onDispose {}
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    settingsVm.refreshBilling()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val startDestination =
        VerdantTab.entries.firstOrNull { it.route == initialTabRoute }?.route ?: VerdantTab.CARE.route
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: startDestination
    val showBottomBar = currentRoute !in setOf(VerdantRoutes.AUTH, VerdantRoutes.SUBSCRIPTION)

    val systemDark = isSystemInDarkTheme()
    val darkTheme =
        when (settingsState.preferences.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    SyncEdgeToEdgeBars(darkTheme = darkTheme)

    VerdantPulseTheme(
        darkTheme = darkTheme,
        dynamicColor = settingsState.preferences.dynamicColorEnabled,
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    VerdantBottomBar(navController = navController, currentRoute = currentRoute)
                }
            },
        ) { innerPadding ->
            VerdantNavHost(
                navController = navController,
                startDestination = startDestination,
                requestedTabRoute = requestedTabRoute,
                onConsumeRequestedTab = onConsumeRequestedTab,
                conservatoryVm = conservatoryVm,
                luxVm = luxVm,
                studioVm = studioVm,
                settingsVm = settingsVm,
                modifier =
                if (showBottomBar) {
                    Modifier.padding(innerPadding).consumeWindowInsets(innerPadding).imePadding()
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun SyncEdgeToEdgeBars(darkTheme: Boolean) {
    val activity = LocalContext.current as? ComponentActivity
    DisposableEffect(activity, darkTheme) {
        activity?.enableEdgeToEdge(
            statusBarStyle =
            if (darkTheme) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
            navigationBarStyle =
            if (darkTheme) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
        )
        onDispose {}
    }
}

@Composable
private fun VerdantBottomBar(navController: NavHostController, currentRoute: String) {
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
                icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                label = { Text(stringResource(tab.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(tab.tag),
            )
        }
    }
}

@Composable
private fun VerdantNavHost(
    navController: NavHostController,
    startDestination: String,
    requestedTabRoute: String?,
    onConsumeRequestedTab: () -> Unit,
    conservatoryVm: ConservatoryViewModel,
    luxVm: LuxMeterViewModel,
    studioVm: ProStudioViewModel,
    settingsVm: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val conservatoryState by conservatoryVm.uiState.collectAsStateWithLifecycle()
    var pendingSpeciesId by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingSpeciesForAdd =
        remember(pendingSpeciesId, conservatoryState.allSpecies) {
            pendingSpeciesId?.let { id -> conservatoryState.allSpecies.firstOrNull { it.id == id } }
        }

    LaunchedEffect(requestedTabRoute) {
        val route = requestedTabRoute ?: return@LaunchedEffect
        val target = VerdantTab.entries.firstOrNull { it.route == route }?.route
        if (target != null && navController.currentDestination?.route != target) {
            navController.navigate(target) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        onConsumeRequestedTab()
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        addCoreTabRoutes(
            navController = navController,
            deps =
            CoreTabDeps(
                conservatoryVm = conservatoryVm,
                luxVm = luxVm,
                studioVm = studioVm,
                getPendingSpecies = { pendingSpeciesForAdd },
                onSelectPendingSpecies = { pendingSpeciesId = it },
            ),
        )
        addSettingsAndAccountRoutes(
            navController = navController,
            settingsVm = settingsVm,
            onRestoreStarter = conservatoryVm::restoreStarterSample,
        )
    }
}

private data class CoreTabDeps(
    val conservatoryVm: ConservatoryViewModel,
    val luxVm: LuxMeterViewModel,
    val studioVm: ProStudioViewModel,
    val getPendingSpecies: () -> PlantSpecies?,
    val onSelectPendingSpecies: (String?) -> Unit,
)

private fun NavGraphBuilder.addCoreTabRoutes(navController: NavHostController, deps: CoreTabDeps) {
    composable(VerdantTab.CARE.route) {
        val conservatoryState by deps.conservatoryVm.uiState.collectAsStateWithLifecycle()
        CareQueueScreen(
            uiState = conservatoryState,
            preselectedSpecies = deps.getPendingSpecies(),
            onClearPreselectedSpecies = { deps.onSelectPendingSpecies(null) },
            onWaterPlant = deps.conservatoryVm::markWatered,
            onMistPlant = deps.conservatoryVm::markMisted,
            onSnoozePlant = { id, name -> deps.conservatoryVm.snoozePlant(id, name, days = 2) },
            onAddPlant = deps.conservatoryVm::addPlant,
            onDeletePlant = deps.conservatoryVm::deletePlant,
            onRestoreStarter = deps.conservatoryVm::restoreStarterSample,
        )
    }
    composable(VerdantTab.LUX.route) {
        val luxState by deps.luxVm.uiState.collectAsStateWithLifecycle()
        LuxMeterScreen(
            uiState = luxState,
            onSimulateLux = deps.luxVm::setSimulatedLux,
            onCalibrationChange = deps.luxVm::setCalibrationFactor,
            onSaveToRoom = deps.luxVm::saveReadingToRoom,
        )
    }
    composable(VerdantTab.SPECIES.route) {
        val conservatoryState by deps.conservatoryVm.uiState.collectAsStateWithLifecycle()
        SpeciesLibraryScreen(
            allSpecies = conservatoryState.allSpecies,
            onAddFromSpecies = { species ->
                deps.onSelectPendingSpecies(species.id)
                navController.navigate(VerdantTab.CARE.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
        )
    }
    composable(VerdantTab.STUDIO.route) {
        val studioState by deps.studioVm.uiState.collectAsStateWithLifecycle()
        ProStudioScreen(
            uiState = studioState,
            onViewPlans = { navController.navigate(VerdantRoutes.SUBSCRIPTION) },
            onCreatePropagation = deps.studioVm::createPropagation,
            onAddMilestone = deps.studioVm::addMilestone,
            onMarkFertilized = deps.studioVm::markFertilized,
            onMarkRepotted = deps.studioVm::markRepotted,
            onRelocatePlant = deps.studioVm::relocatePlantToRoom,
            onUpsertRoom = deps.studioVm::upsertRoom,
            onUpdateDraft = deps.studioVm::updateCareSheetDraft,
            onExportPdf = { deps.studioVm.exportCareSheet(asPdf = true) },
            onExportPng = { deps.studioVm.exportCareSheet(asPdf = false) },
        )
    }
}

private fun NavGraphBuilder.addSettingsAndAccountRoutes(
    navController: NavHostController,
    settingsVm: SettingsViewModel,
    onRestoreStarter: () -> Unit,
) {
    composable(VerdantTab.SETTINGS.route) {
        val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
        SettingsRouteScreen(
            uiState = settingsState,
            navController = navController,
            settingsVm = settingsVm,
            onRestoreStarter = onRestoreStarter,
        )
    }
    composable(VerdantRoutes.AUTH) {
        val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
        AuthScreen(
            uiState = settingsState,
            onContinueWithGoogle = { activity ->
                settingsVm.signIn(activity) { navController.popBackStack() }
            },
            onSignInWithEmail = { email, pass ->
                settingsVm.signInWithEmail(email, pass) { navController.popBackStack() }
            },
            onCreateAccountWithEmail = { name, email, pass ->
                settingsVm.createAccountWithEmail(name, email, pass) { navController.popBackStack() }
            },
            onSendPasswordReset = settingsVm::sendPasswordReset,
            onDismissMessages = settingsVm::clearAuthMessages,
            onContinueOffline = { navController.popBackStack() },
        )
    }
    composable(VerdantRoutes.SUBSCRIPTION) {
        val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(settingsState.isBillingLive) {
            if (settingsState.isBillingLive) {
                settingsVm.refreshBilling()
            }
        }
        SubscriptionScreen(
            uiState = settingsState,
            onBack = { navController.popBackStack() },
            onSelectPlan = settingsVm::selectBillingPlan,
            onUpgradePlan = settingsVm::upgradePlan,
            onRestorePurchases = settingsVm::restorePurchases,
            onShowMessage = settingsVm::showStatus,
        )
    }
}

@Composable
private fun SettingsRouteScreen(
    uiState: io.appfactory.verdantpulse.ui.viewmodel.SettingsUiState,
    navController: NavHostController,
    settingsVm: SettingsViewModel,
    onRestoreStarter: () -> Unit,
) {
    SettingsScreen(
        uiState = uiState,
        onOpenAuth = { navController.navigate(VerdantRoutes.AUTH) },
        onOpenSubscription = { navController.navigate(VerdantRoutes.SUBSCRIPTION) },
        onSyncNow = settingsVm::syncNow,
        onSignOut = settingsVm::signOut,
        onRequestDeleteAccount = settingsVm::requestDeleteAccount,
        onReauthGoogleAndDelete = settingsVm::reauthenticateGoogleAndDelete,
        onReauthPasswordAndDelete = settingsVm::reauthenticatePasswordAndDelete,
        onDismissReauthForDelete = settingsVm::dismissReauthForDelete,
        onToggleProPreview = settingsVm::setProPreviewEnabled,
        onSelectThemeMode = settingsVm::setThemeMode,
        onToggleDynamicColor = settingsVm::setDynamicColor,
        onSelectLightUnit = settingsVm::setPreferredLightUnit,
        onToggleHaptics = settingsVm::setHapticsEnabled,
        onToggleSouthernHemisphere = settingsVm::setSouthernHemisphere,
        onSelectSeasonOverride = settingsVm::setSeasonOverride,
        onExportJson = settingsVm::exportBackupJson,
        onRestoreJson = settingsVm::restoreBackupJson,
        onRestoreStarter = onRestoreStarter,
        onClearExportCache = settingsVm::clearExportCache,
        onShowStatus = settingsVm::showStatus,
    )
}
