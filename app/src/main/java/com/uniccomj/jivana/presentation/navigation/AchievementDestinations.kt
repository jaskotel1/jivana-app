package com.uniccomj.jivana.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.AppTopBar
import com.uniccomj.jivana.core.ui.components.MainTab
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementRecord
import com.uniccomj.jivana.presentation.achievements.AchievementCollectionScreen
import com.uniccomj.jivana.presentation.achievements.AchievementDetailScreen
import com.uniccomj.jivana.presentation.achievements.AchievementHomeNotice
import com.uniccomj.jivana.presentation.achievements.AchievementLargeTextScale
import com.uniccomj.jivana.presentation.achievements.AchievementViewModel

internal fun NavHostController.openAchievements() {
    navigate(AppDestination.Achievements.route) { launchSingleTop = true }
}

internal fun NavGraphBuilder.achievementDestinations(
    navController: NavHostController,
    viewModel: AchievementViewModel
) {
    composable(AppDestination.Achievements.route) {
        val state by viewModel.state.collectAsState()
        AchievementScaffold(R.string.achievement_title, navController::returnToSource) {
            AchievementCollectionScreen(
                state,
                onOpen = { badge ->
                    navController.navigate(AppDestination.AchievementDetail.route(badge.id))
                },
                onHome = {
                    navController.returnToSource()
                    navController.selectTab(MainTab.Home)
                },
                onRetry = viewModel::retry
            )
        }
    }
    composable(AppDestination.AchievementDetail.route) { entry ->
        val badge = AchievementBadge.entries.find { it.id == entry.arguments?.getString("badgeId") }
        val state by viewModel.state.collectAsState()
        if (badge == null) {
            LaunchedEffect(Unit) { navController.returnToSource() }
        } else {
            AchievementScaffold(R.string.achievement_detail, navController::returnToSource) {
                AchievementDetailScreen(badge, state, viewModel::retry)
            }
            val seen = state.earned.filter { it.key.badge == badge && it.newGrant }.map { it.key }
            LaunchedEffect(seen) {
                if (seen.isNotEmpty()) viewModel.acknowledgeCollection(seen)
            }
        }
    }
}

@Composable
internal fun AchievementScaffold(title: Int, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(topBar = {
        AppTopBar(
            stringResource(title),
            onAction = onBack,
            isDetail = true,
            startAlignedTitle = LocalDensity.current.fontScale >= AchievementLargeTextScale
        )
    }) { padding ->
        Box(Modifier.padding(padding)) { content() }
    }
}

@Composable
internal fun HomeAchievementPresentation(viewModel: AchievementViewModel, onOpen: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val pending = state.pending
    val notices = pending.filter { it.homeNotice }
    var shown by remember { mutableStateOf(emptyList<AchievementRecord>()) }
    LaunchedEffect(notices) {
        if (notices.isNotEmpty()) {
            shown = notices
            viewModel.acknowledgeHome(notices)
        }
    }
    AchievementHomeNotice(
        notices.ifEmpty {
            shown.filter { displayed ->
                pending.any {
                    it.key ==
                        displayed.key
                }
            }
        },
        onOpen
    )
}
