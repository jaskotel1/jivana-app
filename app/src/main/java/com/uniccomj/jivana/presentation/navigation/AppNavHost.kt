package com.uniccomj.jivana.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.BottomNavigationBar
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveReaction
import com.uniccomj.jivana.presentation.achievements.AchievementViewModel
import com.uniccomj.jivana.presentation.avatar.JiveScreen
import com.uniccomj.jivana.presentation.avatar.JiveScreenState
import com.uniccomj.jivana.presentation.habitcreate.CreateHabitRoute
import com.uniccomj.jivana.presentation.habitcreate.CreateHabitViewModel
import com.uniccomj.jivana.presentation.home.AddHabitButton
import com.uniccomj.jivana.presentation.home.HomeHabitPanel
import com.uniccomj.jivana.presentation.home.HomeScreen
import com.uniccomj.jivana.presentation.home.HomeViewModel
import com.uniccomj.jivana.presentation.onboarding.OnboardingHandoff
import com.uniccomj.jivana.presentation.onboarding.ReviewOnboardingRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
internal fun AppNavHost(
    jiveCondition: JiveCondition,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: AppDestination = AppDestination.Home,
    jiveReactions: Flow<JiveReaction> = emptyFlow(),
    createHabitFactory: ViewModelProvider.Factory? = null,
    homeViewModel: HomeViewModel? = null,
    developmentFactory: ViewModelProvider.Factory? = null,
    onboardingHandoff: OnboardingHandoff? = null,
    achievementViewModel: AchievementViewModel? = null,
    onOnboardingHandoff: () -> Unit = {}
) {
    DisposableEffect(navController, homeViewModel) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            homeViewModel?.setHomeVisible(destination.route == AppDestination.Home.route)
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }
    NavHost(
        navController = navController,
        startDestination = startDestination.sectionRoute,
        modifier = modifier.fillMaxSize()
    ) {
        mainSections(
            jiveCondition,
            jiveReactions,
            navController,
            homeViewModel,
            developmentFactory,
            createHabitFactory,
            achievementViewModel
        )
        if (achievementViewModel !=
            null
        ) {
            achievementDestinations(navController, achievementViewModel)
        }
        cycleSummary(navController, homeViewModel, createHabitFactory)
        habitCreation(navController, createHabitFactory, homeViewModel)
        composable(AppDestination.Settings.route) { settingsEntry ->
            SettingsDestination(
                entry = settingsEntry,
                onBack = navController::returnToSource,
                onReadIntroduction = {
                    navController.navigate(AppDestination.OnboardingReview.route) {
                        launchSingleTop = true
                    }
                }
            )
        }
        onboardingReview(navController)
        developmentDestinations(navController)
        variantDevelopmentDestinations(navController, developmentFactory)
    }
    LaunchedEffect(onboardingHandoff) {
        if (onboardingHandoff == null) return@LaunchedEffect
        val home = navController.currentBackStackEntry
        if (home?.destination?.route == AppDestination.Home.route) {
            when (onboardingHandoff) {
                OnboardingHandoff.OPEN_CATALOG -> navController.openHabitCatalog()
                OnboardingHandoff.NO_FREE_SLOT -> home.savedStateHandle[ShowNoHabitSlot] = true
            }
        }
        onOnboardingHandoff()
    }
}

private fun NavGraphBuilder.mainSections(
    condition: JiveCondition,
    reactions: Flow<JiveReaction>,
    navController: NavHostController,
    homeViewModel: HomeViewModel?,
    developmentFactory: ViewModelProvider.Factory?,
    viewModelFactory: ViewModelProvider.Factory?,
    achievementViewModel: AchievementViewModel?
) {
    MainTab.entries.forEach { tab ->
        navigation(tab.destination.route, tab.graphRoute) {
            composable(tab.destination.route) { entry ->
                // The entry owns its layout during transitions; Settings never resizes its source.
                MainSectionScaffold(entry.destination.mainTab()!!, navController, entry) {
                    when (tab) {
                        MainTab.Home -> HomeDestination(
                            condition,
                            reactions,
                            navController,
                            homeViewModel,
                            developmentFactory,
                            achievementViewModel
                        )

                        MainTab.Progress -> if (homeViewModel != null && viewModelFactory != null) {
                            ProgressDestination(
                                entry,
                                navController,
                                viewModelFactory,
                                homeViewModel
                            )
                        } else {
                            SectionEntryScreen(R.string.navigation_progress_intro)
                        }

                        MainTab.Jive -> JiveDestination(
                            condition,
                            navController,
                            homeViewModel,
                            if (achievementViewModel !=
                                null
                            ) {
                                navController::openAchievements
                            } else {
                                null
                            }
                        )
                    }
                }
            }
            if (tab == MainTab.Progress) {
                progressDestinations(navController, viewModelFactory, homeViewModel)
            }
        }
    }
}

@Composable
private fun JiveDestination(
    fallbackCondition: JiveCondition,
    navController: NavHostController,
    homeViewModel: HomeViewModel?,
    openAchievements: (() -> Unit)?
) {
    val home = homeViewModel?.state?.collectAsState()?.value
    val snapshot = home?.snapshot
    val state = when {
        homeViewModel == null -> JiveScreenState(
            condition = fallbackCondition,
            hasHistory = true,
            loading = false
        )

        snapshot != null -> JiveScreenState(
            condition = snapshot.condition,
            hasHistory = snapshot.hasJiveHistory,
            loading = home.reading,
            refreshFailed = home.readFailed
        )

        home?.readFailed == true -> JiveScreenState(loading = false, refreshFailed = true)

        else -> JiveScreenState()
    }
    JiveScreen(
        state = state,
        onRetry = { homeViewModel?.retry() },
        onBackToHabit = { navController.selectTab(MainTab.Home) },
        onAchievements = openAchievements
    )
}

@Composable
internal fun MainSectionScaffold(
    tab: MainTab,
    navController: NavHostController,
    entry: NavBackStackEntry,
    detailTitle: Int? = null,
    content: @Composable () -> Unit
) {
    val openSettings = {
        navController.navigate(AppDestination.Settings.route) { launchSingleTop = true }
    }
    val messages = remember { SnackbarHostState() }
    val showNoSlot by entry.savedStateHandle.getStateFlow(ShowNoHabitSlot, false).collectAsState()
    val noSlot = stringResource(R.string.onboarding_slots_full)
    LaunchedEffect(showNoSlot) {
        if (showNoSlot) {
            messages.showSnackbar(noSlot)
            entry.savedStateHandle[ShowNoHabitSlot] = false
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(messages) },
        topBar = {
            if (tab != MainTab.Home) {
                NavigationTopBar(
                    stringResource(detailTitle ?: tab.titleRes),
                    isSettings = detailTitle != null,
                    onSettings = openSettings,
                    onBack = navController::returnToSource
                )
            }
        },
        bottomBar = {
            Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                BottomNavigationBar(tab, navController::selectTab)
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            content()
            if (tab == MainTab.Home) {
                Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    NavigationMenuAction(openSettings)
                }
            }
        }
    }
}

@Composable
internal fun FocusedDestination(content: @Composable () -> Unit) {
    Scaffold { padding -> Box(Modifier.padding(padding)) { content() } }
}

@Composable
private fun SettingsDestination(
    entry: NavBackStackEntry,
    onBack: () -> Unit,
    onReadIntroduction: () -> Unit
) {
    val focus = remember { FocusRequester() }
    val restoreFocus by entry.savedStateHandle.getStateFlow(RestoreIntroductionFocus, false)
        .collectAsState()
    Scaffold(topBar = {
        NavigationTopBar(stringResource(R.string.settings_title), true, {}, onBack)
    }) { padding ->
        Box(Modifier.padding(padding)) {
            SectionEntryScreen(R.string.navigation_settings_intro) {
                SecondaryButton(
                    stringResource(R.string.onboarding_read_again),
                    onReadIntroduction,
                    Modifier.focusRequester(focus)
                )
            }
        }
    }
    LaunchedEffect(restoreFocus) {
        if (restoreFocus) {
            focus.requestFocus()
            entry.savedStateHandle[RestoreIntroductionFocus] = false
        }
    }
}

@Composable
private fun HomeDestination(
    condition: JiveCondition,
    reactions: Flow<JiveReaction>,
    navController: NavHostController,
    homeViewModel: HomeViewModel?,
    developmentFactory: ViewModelProvider.Factory?,
    achievementViewModel: AchievementViewModel?
) {
    val openCreateHabit = navController::openHabitCatalog
    val state = homeViewModel?.state?.collectAsState()?.value
    val entry by navController.currentBackStackEntryAsState()
    val active = entry?.destination?.route == AppDestination.Home.route
    val selection = homeViewModel?.message?.collectAsState()?.value
    val homeReactions = when {
        homeViewModel == null -> reactions
        active -> homeViewModel.reactions
        else -> emptyFlow()
    }
    HomeScreen(
        condition = state?.snapshot?.condition ?: condition,
        modifier = Modifier.fillMaxSize(),
        reactions = homeReactions,
        message = selection,
        onAboutCondition = {
            navController.selectTab(MainTab.Jive)
        }.takeIf { homeViewModel != null }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (homeViewModel == null || state == null) {
                AddHabitButton(openCreateHabit)
            } else {
                HomeHabitPanel(
                    state = state,
                    onCreateHabit = openCreateHabit,
                    onSelect = homeViewModel::select,
                    onAction = homeViewModel::execute,
                    onRetry = homeViewModel::retry,
                    onGrantsPresented = homeViewModel::acknowledgeGrants,
                    active = active,
                    onViewSummary = { navController.openCycleSummary(it, fromProgress = false) },
                    achievementNotice = {
                        if (active && achievementViewModel != null) {
                            HomeAchievementPresentation(
                                achievementViewModel,
                                navController::openAchievements
                            )
                        }
                    }
                )
            }
            DevelopmentHomeAction(navController, Modifier.padding(vertical = 8.dp))
            VariantDevelopmentHomeAction(
                navController,
                Modifier.padding(vertical = 8.dp),
                developmentFactory
            )
        }
    }
}

private fun NavGraphBuilder.habitCreation(
    navController: NavHostController,
    factory: ViewModelProvider.Factory?,
    homeViewModel: HomeViewModel?
) {
    composable(AppDestination.CreateHabit.route) { createEntry ->
        val createHabitViewModel: CreateHabitViewModel = viewModel(
            viewModelStoreOwner = createEntry,
            factory = factory
        )
        FocusedDestination {
            CreateHabitRoute(
                createHabitViewModel,
                onCreated = { habitId, name ->
                    val source = navController.previousBackStackEntry
                    if (source?.destination?.route == AppDestination.CycleSummary.route) {
                        source.savedStateHandle[AddedHabitName] = name
                    } else {
                        homeViewModel?.showCreatedHabit(habitId)
                    }
                },
                onBack = navController::returnToSource
            )
        }
    }
}

private fun NavGraphBuilder.onboardingReview(navController: NavHostController) {
    composable(AppDestination.OnboardingReview.route) { reviewEntry ->
        // The current stack changes before the review's exit transition leaves composition.
        val source = remember(reviewEntry) { navController.previousBackStackEntry }
        if (source?.destination?.route == AppDestination.Settings.route) {
            FocusedDestination {
                ReviewOnboardingRoute {
                    if (navController.currentBackStackEntry == reviewEntry) {
                        source.savedStateHandle[RestoreIntroductionFocus] = true
                        navController.popBackStack()
                    }
                }
            }
        } else {
            LaunchedEffect(reviewEntry) {
                if (navController.currentBackStackEntry == reviewEntry) {
                    navController.restoreSettingsSource()
                }
            }
        }
    }
}

internal fun NavHostController.openHabitCatalog() {
    navigate(AppDestination.CreateHabit.route) { launchSingleTop = true }
}

private fun NavHostController.restoreSettingsSource() {
    if (previousBackStackEntry?.destination?.mainTab() != null) {
        popBackStack()
        navigate(AppDestination.Settings.route) { launchSingleTop = true }
    } else {
        navigate(AppDestination.Home.sectionRoute) {
            popUpTo(graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
}

private const val RestoreIntroductionFocus = "restoreIntroductionFocus"
private const val ShowNoHabitSlot = "showNoHabitSlot"
