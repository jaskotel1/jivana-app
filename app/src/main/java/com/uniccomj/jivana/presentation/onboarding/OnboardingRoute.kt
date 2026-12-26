package com.uniccomj.jivana.presentation.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ErrorState
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.OnboardingStep

@Composable
internal fun FirstOnboardingRoute(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    when (state) {
        is OnboardingUiState.Guide -> {
            val step = state.step
            BackHandler(enabled = step.previous() != null || state.saving) { viewModel.back(step) }
            OnboardingScreen(
                step = step,
                onNext = { viewModel.next(step) },
                onBack = { viewModel.back(step) },
                onSkip = { viewModel.skip(step) },
                saving = state.saving,
                hasWriteError = state.failedTarget != null,
                onRetry = viewModel::retry
            )
        }

        OnboardingUiState.Loading -> OnboardingStatus(R.string.onboarding_loading)

        OnboardingUiState.ReadError -> OnboardingStatus(
            R.string.onboarding_read_error,
            onRetry = viewModel::retry
        )

        OnboardingUiState.CheckingCapacity -> {
            BackHandler {}
            OnboardingStatus(R.string.onboarding_checking_slots)
        }

        OnboardingUiState.CapacityError -> {
            BackHandler(onBack = viewModel::goHome)
            OnboardingStatus(
                R.string.onboarding_slots_error,
                onRetry = viewModel::retry,
                onHome = viewModel::goHome
            )
        }

        is OnboardingUiState.Home -> Unit
    }
}

@Composable
internal fun ReviewOnboardingRoute(onExit: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = OnboardingStep.entries[index]
    val goBack = {
        val previous = step.previous()
        if (previous != null) index = previous.ordinal else onExit()
    }
    BackHandler(onBack = goBack)
    OnboardingScreen(
        step = step,
        reviewing = true,
        onNext = {
            val next = step.next()
            if (next != null) index = next.ordinal else onExit()
        },
        onBack = goBack,
        onSkip = onExit
    )
}

@Composable
private fun OnboardingStatus(
    @StringRes message: Int,
    onRetry: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onRetry == null) {
                LoadingState(stringResource(message))
            } else {
                OnboardingError(message, onRetry)
            }
            if (onHome != null) {
                SecondaryButton(stringResource(R.string.onboarding_go_home), onHome)
            }
        }
    }
}

@Composable
internal fun OnboardingError(@StringRes message: Int, onRetry: () -> Unit) {
    val retryFocus = remember { FocusRequester() }
    val errorBounds = remember { BringIntoViewRequester() }
    ErrorState(
        stringResource(message),
        Modifier.fillMaxWidth().bringIntoViewRequester(errorBounds)
    ) {
        SecondaryButton(
            stringResource(R.string.habit_retry),
            onRetry,
            Modifier.focusRequester(retryFocus)
        )
    }
    LaunchedEffect(message) {
        retryFocus.requestFocus()
        errorBounds.bringIntoView()
    }
}
