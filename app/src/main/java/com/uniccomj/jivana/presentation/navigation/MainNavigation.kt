package com.uniccomj.jivana.presentation.navigation

import androidx.annotation.StringRes
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.MainTab

/** Stable entry points shared by feature owners. Content can change inside each section graph. */
internal val MainTab.destination: AppDestination
    get() = when (this) {
        MainTab.Home -> AppDestination.Home
        MainTab.Progress -> AppDestination.Progress
        MainTab.Jive -> AppDestination.Jive
    }

internal val MainTab.graphRoute get() = "section/${destination.route}"

internal val AppDestination.sectionRoute: String
    get() = MainTab.entries.find { it.destination == this }?.graphRoute ?: route

internal val MainTab.titleRes: Int
    @StringRes get() = when (this) {
        MainTab.Home -> R.string.navigation_home_title
        MainTab.Progress -> R.string.ds_progress
        MainTab.Jive -> R.string.ds_jive
    }

internal fun NavDestination.mainTab(): MainTab? = MainTab.entries.find { tab ->
    hierarchy.any { it.route == tab.graphRoute }
}

internal fun NavHostController.selectTab(tab: MainTab) {
    // D08: retap is a no-op, including when a future feature owns a nested detail.
    if (currentDestination?.mainTab() == tab) return
    navigate(tab.graphRoute) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

internal fun NavHostController.returnToSource() {
    if (!popBackStack()) {
        // A missing source (e.g. a direct restored entry) cannot strand the user.
        navigate(MainTab.Home.graphRoute) {
            popUpTo(graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
}
