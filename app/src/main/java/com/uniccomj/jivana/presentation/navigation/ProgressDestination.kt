package com.uniccomj.jivana.presentation.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.domain.model.ProgressSelection
import com.uniccomj.jivana.presentation.home.HomeViewModel
import com.uniccomj.jivana.presentation.progress.ProgressActions
import com.uniccomj.jivana.presentation.progress.ProgressContent
import com.uniccomj.jivana.presentation.progress.ProgressOpen
import com.uniccomj.jivana.presentation.progress.ProgressScreen
import com.uniccomj.jivana.presentation.progress.ProgressViewModel
import java.time.LocalDate

private const val Screen = "progressScreen"
private const val Habit = "progressHabit"
private const val Cycle = "progressCycle"
private const val Date = "progressDate"
private const val DetailRoute = "progress/detail"

internal fun NavGraphBuilder.progressDestinations(
    navController: NavHostController,
    factory: ViewModelProvider.Factory?,
    home: HomeViewModel?
) {
    composable(
        "$DetailRoute/{$Screen}?$Habit={$Habit}&$Cycle={$Cycle}&$Date={$Date}",
        arguments = listOf(navArgument(Screen) { type = NavType.StringType }) +
            listOf(Habit, Cycle, Date).map { key ->
                navArgument(key) {
                    type = NavType.StringType
                    nullable = true
                }
            }
    ) { entry ->
        val screen =
            ProgressScreen.entries.firstOrNull { it.name == entry.arguments?.getString(Screen) }
                ?: ProgressScreen.ARCHIVE
        val habit = entry.arguments?.getString(Habit)
        val cycle = entry.arguments?.getString(Cycle)
        val date = entry.arguments?.getString(Date)?.toLongOrNull()?.let(LocalDate::ofEpochDay)
        val shared = screen == ProgressScreen.ARCHIVE || screen == ProgressScreen.GROUP ||
            (screen == ProgressScreen.STATISTICS && cycle == null)
        val modelEntry = if (shared) {
            remember(entry) { navController.getBackStackEntry(AppDestination.Progress.route) }
        } else {
            entry
        }
        MainSectionScaffold(MainTab.Progress, navController, entry, detailTitle = screen.title) {
            if (factory != null) {
                ProgressDestination(
                    modelEntry,
                    navController,
                    factory,
                    home,
                    ProgressOpen(screen, habit?.let { ProgressSelection(it, cycle) }, date),
                    source = entry
                )
            }
        }
    }
}

@Composable
internal fun ProgressDestination(
    entry: NavBackStackEntry,
    nav: NavHostController,
    factory: ViewModelProvider.Factory,
    home: HomeViewModel?,
    target: ProgressOpen = ProgressOpen(ProgressScreen.HISTORY),
    source: NavBackStackEntry = entry
) {
    val model: ProgressViewModel = viewModel(viewModelStoreOwner = entry, factory = factory)
    val state by model.state.collectAsStateWithLifecycle()
    val homeState = home?.state?.collectAsStateWithLifecycle()?.value
    val preferred = homeState?.selected?.habitId ?: homeState?.selectedHabitId
    LaunchedEffect(homeState?.reading, preferred, target.selection) {
        if (homeState?.reading != true || target.selection?.cycleId != null) {
            model.start(preferred, target.selection?.takeIf { it.cycleId != null })
        }
    }
    ProgressContent(
        state,
        target,
        ProgressActions(
            select = model::select,
            open = { if (nav.currentBackStackEntry == source) nav.openProgress(it) },
            home = { nav.selectTab(MainTab.Home) },
            back = nav::returnToSource,
            summary = {
                if (nav.currentBackStackEntry == source) {
                    nav.openCycleSummary(it, fromProgress = true)
                }
            },
            retry = model::retry,
            save = model::correct
        )
    )
}

private fun NavHostController.openProgress(target: ProgressOpen) {
    val args = listOfNotNull(
        target.selection?.habitId?.let { "$Habit=${Uri.encode(it)}" },
        target.selection?.cycleId?.let { "$Cycle=${Uri.encode(it)}" },
        target.date?.let { "$Date=${it.toEpochDay()}" }
    ).joinToString("&")
    val route =
        "$DetailRoute/${target.screen.name}" +
            args.takeIf { it.isNotEmpty() }?.let { "?$it" }.orEmpty()
    navigate(route)
}

private val ProgressScreen.title
    @StringRes get() = when (this) {
        ProgressScreen.HISTORY, ProgressScreen.CYCLE -> R.string.ds_progress
        ProgressScreen.STATISTICS -> R.string.progress_stats
        ProgressScreen.POINTS -> R.string.progress_points_history
        ProgressScreen.ARCHIVE, ProgressScreen.GROUP -> R.string.progress_archive
        ProgressScreen.DAY -> R.string.progress_day
        ProgressScreen.WEEK -> R.string.progress_weekly_settlement
    }
