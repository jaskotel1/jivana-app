package com.uniccomj.jivana.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.BottomNavigationBar
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveReaction
import com.uniccomj.jivana.presentation.habitcreate.CreateHabitRoute
import com.uniccomj.jivana.presentation.habitcreate.CreateHabitViewModel
import com.uniccomj.jivana.presentation.home.AddHabitButton
import com.uniccomj.jivana.presentation.home.HabitManagementPanel
import com.uniccomj.jivana.presentation.home.HabitManagementViewModel
import com.uniccomj.jivana.presentation.home.HomeScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun AppNavHost(
    jiveCondition: JiveCondition,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: AppDestination = AppDestination.Home,
    jiveReactions: Flow<JiveReaction> = emptyFlow(),
    createHabitFactory: ViewModelProvider.Factory? = null,
    habitManagement: HabitManagementViewModel? = null,
    developmentFactory: ViewModelProvider.Factory? = null
) {
    NavHost(
        navController = navController,
        startDestination = startDestination.sectionRoute,
        modifier = modifier.fillMaxSize()
    ) {
        mainSections(jiveCondition, jiveReactions, navController, habitManagement)
        composable(AppDestination.CreateHabit.route) { createEntry ->
            val createHabitViewModel: CreateHabitViewModel = viewModel(
                viewModelStoreOwner = createEntry,
                factory = createHabitFactory
            )
            FocusedDestination {
                CreateHabitRoute(createHabitViewModel, navController::returnToSource)
            }
        }
        composable(AppDestination.Settings.route) {
            SettingsDestination(navController::returnToSource)
        }
        developmentDestinations(navController)
        variantDevelopmentDestinations(navController, developmentFactory)
    }
}

private fun NavGraphBuilder.mainSections(
    condition: JiveCondition,
    reactions: Flow<JiveReaction>,
    navController: NavHostController,
    habitManagement: HabitManagementViewModel?
) {
    MainTab.entries.forEach { tab ->
        navigation(tab.destination.route, tab.graphRoute) {
            composable(tab.destination.route) { entry ->
                // The entry owns its layout during transitions; Settings never resizes its source.
                MainSectionScaffold(entry.destination.mainTab()!!, navController) {
                    when (tab) {
                        MainTab.Home -> HomeDestination(
                            condition,
                            reactions,
                            navController,
                            habitManagement
                        )

                        MainTab.Progress -> SectionEntryScreen(R.string.navigation_progress_intro)

                        MainTab.Jive -> SectionEntryScreen(R.string.navigation_jive_intro)
                    }
                }
            }
        }
    }
}

@Composable
private fun MainSectionScaffold(
    tab: MainTab,
    navController: NavHostController,
    content: @Composable () -> Unit
) {
    val openSettings = {
        navController.navigate(AppDestination.Settings.route) { launchSingleTop = true }
    }
    Scaffold(
        topBar = {
            if (tab != MainTab.Home) {
                NavigationTopBar(
                    stringResource(tab.titleRes),
                    isSettings = false,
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
private fun SettingsDestination(onBack: () -> Unit) {
    Scaffold(topBar = {
        NavigationTopBar(stringResource(R.string.settings_title), true, {}, onBack)
    }) { padding ->
        Box(Modifier.padding(padding)) { SectionEntryScreen(R.string.navigation_settings_intro) }
    }
}

@Composable
private fun HomeDestination(
    condition: JiveCondition,
    reactions: Flow<JiveReaction>,
    navController: NavHostController,
    habitManagement: HabitManagementViewModel?
) {
    val openCreateHabit = {
        navController.navigate(AppDestination.CreateHabit.route) { launchSingleTop = true }
    }
    HomeScreen(condition, Modifier.fillMaxSize(), reactions) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (habitManagement == null) {
                AddHabitButton(openCreateHabit)
            } else {
                val state by habitManagement.state.collectAsState()
                HabitManagementPanel(
                    state = state,
                    onCreateHabit = openCreateHabit,
                    onArchive = habitManagement::archive,
                    onResolveConflict = habitManagement::resolveConflict,
                    onStartCycle = habitManagement::startCycle,
                    onPause = habitManagement::pause,
                    onResume = habitManagement::resume,
                    onSetSkip = habitManagement::setSkip
                )
            }
            DevelopmentHomeAction(navController, Modifier.padding(vertical = 8.dp))
            VariantDevelopmentHomeAction(navController, Modifier.padding(vertical = 8.dp))
        }
    }
}
