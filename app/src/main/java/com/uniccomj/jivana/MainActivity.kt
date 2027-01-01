package com.uniccomj.jivana

import android.database.sqlite.SQLiteException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import com.uniccomj.jivana.core.ui.components.ErrorState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.core.ui.theme.configureJivanaSystemBars
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.presentation.achievements.AchievementViewModel
import com.uniccomj.jivana.presentation.home.HomeViewModel
import com.uniccomj.jivana.presentation.navigation.AppNavHost
import com.uniccomj.jivana.presentation.navigation.FocusedDestination
import com.uniccomj.jivana.presentation.onboarding.FirstOnboardingRoute
import com.uniccomj.jivana.presentation.onboarding.OnboardingUiState
import com.uniccomj.jivana.presentation.onboarding.OnboardingViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    internal lateinit var environment: AppEnvironment

    private val achievementViewModel: AchievementViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()
    private val onboardingViewModel: OnboardingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureJivanaSystemBars()
        if (environment.requiresRestore) restoreEnvironment() else showApp()
    }

    private fun restoreEnvironment() {
        lifecycleScope.launch {
            try {
                environment.restore()
                showApp()
            } catch (_: IOException) {
                showStartupError()
            } catch (_: SQLiteException) {
                showStartupError()
            }
        }
    }

    private fun showStartupError() {
        setContent {
            JivanaTheme {
                ErrorState(stringResource(R.string.habit_schedule_error)) {
                    SecondaryButton(stringResource(R.string.habit_retry), ::restoreEnvironment)
                }
            }
        }
    }

    private fun showApp() {
        setContent {
            JivanaTheme {
                val state by onboardingViewModel.state.collectAsStateWithLifecycle()
                // Keep the controller's saved-state position stable while the local gate loads.
                val navController = rememberNavController()
                val current = state
                if (current is OnboardingUiState.Home) {
                    LaunchedEffect(Unit) {
                        repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            launch { homeViewModel.refreshWhileResumed() }
                            launch { achievementViewModel.refreshWhileResumed() }
                        }
                    }
                    AppNavHost(
                        jiveCondition = JiveCondition(),
                        navController = navController,
                        createHabitFactory = defaultViewModelProviderFactory,
                        homeViewModel = homeViewModel,
                        achievementViewModel = achievementViewModel,
                        developmentFactory = defaultViewModelProviderFactory,
                        onboardingHandoff = current.handoff,
                        onOnboardingHandoff = onboardingViewModel::consumeHandoff
                    )
                } else {
                    FocusedDestination { FirstOnboardingRoute(current, onboardingViewModel) }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppPreview() {
    JivanaTheme {
        AppNavHost(jiveCondition = JiveCondition())
    }
}
