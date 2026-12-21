package com.uniccomj.jivana

import android.database.sqlite.SQLiteException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.uniccomj.jivana.core.ui.components.ErrorState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.core.ui.theme.configureJivanaSystemBars
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.presentation.home.HomeViewModel
import com.uniccomj.jivana.presentation.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    internal lateinit var environment: AppEnvironment

    private val homeViewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureJivanaSystemBars()
        if (environment.requiresRestore) restoreEnvironment() else showHome()
    }

    private fun restoreEnvironment() {
        lifecycleScope.launch {
            try {
                environment.restore()
                showHome()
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

    private fun showHome() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                homeViewModel.refreshWhileResumed()
            }
        }
        setContent {
            JivanaTheme {
                AppNavHost(
                    jiveCondition = JiveCondition(),
                    createHabitFactory = defaultViewModelProviderFactory,
                    homeViewModel = homeViewModel,
                    developmentFactory = defaultViewModelProviderFactory
                )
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
