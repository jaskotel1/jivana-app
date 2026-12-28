package com.uniccomj.jivana.presentation.navigation

import android.net.Uri
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.presentation.cyclecompletion.CycleCompletionViewModel
import com.uniccomj.jivana.presentation.cyclecompletion.CycleSummaryRoute
import com.uniccomj.jivana.presentation.home.HomeViewModel

internal const val CycleIdArgument = "cycleId"
internal const val CycleFromProgressArgument = "fromProgress"
internal const val CycleSummaryPath = "cycles/{$CycleIdArgument}/summary"

internal fun cycleSummaryRoute(cycleId: String, fromProgress: Boolean): String =
    CycleSummaryPath.replace("{$CycleIdArgument}", Uri.encode(cycleId)) +
        "?$CycleFromProgressArgument=$fromProgress"

internal fun NavHostController.openCycleSummary(cycleId: String, fromProgress: Boolean) {
    navigate(cycleSummaryRoute(cycleId, fromProgress)) { launchSingleTop = true }
}

internal fun NavGraphBuilder.cycleSummary(
    navController: NavHostController,
    homeViewModel: HomeViewModel?,
    factory: ViewModelProvider.Factory?
) {
    composable(
        AppDestination.CycleSummary.route,
        arguments = listOf(
            navArgument(CycleIdArgument) { type = NavType.StringType },
            navArgument(CycleFromProgressArgument) {
                type = NavType.BoolType
                defaultValue = false
            }
        )
    ) { entry ->
        val model: CycleCompletionViewModel =
            viewModel(viewModelStoreOwner = entry, factory = factory)
        val home = homeViewModel?.state?.collectAsState()?.value
        val fromProgress = entry.arguments?.getBoolean(CycleFromProgressArgument) == true
        val added by entry.savedStateHandle.getStateFlow<String?>(
            AddedHabitName,
            null
        ).collectAsState()
        val showHome = {
            if (navController.currentBackStackEntry == entry) {
                navController.returnToSource()
                if (fromProgress) navController.selectTab(MainTab.Home)
            }
        }
        CycleSummaryRoute(
            model = model,
            home = home?.snapshot,
            addedHabitName = added,
            fromProgress = fromProgress,
            onBack = {
                if (navController.currentBackStackEntry == entry) navController.returnToSource()
            },
            onArchived = showHome,
            onOpenHabit = {
                homeViewModel?.select(it)
                showHome()
            },
            onAddHabit = {
                if (navController.currentBackStackEntry == entry && home?.canWrite == true) {
                    navController.openHabitCatalog()
                }
            },
            onGrantsPresented = { homeViewModel?.acknowledgeGrants(it) }
        )
    }
}

internal const val AddedHabitName = "cycle.addedHabitName"
