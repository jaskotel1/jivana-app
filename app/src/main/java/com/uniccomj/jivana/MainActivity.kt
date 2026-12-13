package com.uniccomj.jivana

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.uniccomj.jivana.core.ui.components.ErrorState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.core.ui.theme.configureJivanaSystemBars
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.presentation.avatar.JiveConditionViewModel
import com.uniccomj.jivana.presentation.home.HabitManagementViewModel
import com.uniccomj.jivana.presentation.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val jiveConditionViewModel: JiveConditionViewModel by viewModels()
    private val habitManagementViewModel: HabitManagementViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureJivanaSystemBars()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch { jiveConditionViewModel.refreshWhileResumed() }
                launch { habitManagementViewModel.refreshWhileResumed() }
            }
        }
        setContent {
            val jiveCondition by jiveConditionViewModel.condition.collectAsState()
            val refreshFailed by jiveConditionViewModel.refreshFailed.collectAsState()
            JivanaTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(Modifier.padding(innerPadding)) {
                        if (refreshFailed) {
                            ErrorState(stringResource(R.string.habit_schedule_error)) {
                                SecondaryButton(
                                    stringResource(R.string.habit_retry),
                                    jiveConditionViewModel::refreshForCurrentDay
                                )
                            }
                        }
                        AppNavHost(
                            jiveCondition = jiveCondition,
                            jiveReactions = jiveConditionViewModel.reactions,
                            createHabitFactory = defaultViewModelProviderFactory,
                            habitManagement = habitManagementViewModel
                        )
                    }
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
