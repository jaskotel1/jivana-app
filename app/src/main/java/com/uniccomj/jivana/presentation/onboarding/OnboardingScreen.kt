package com.uniccomj.jivana.presentation.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.HomeCozyCta
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.components.actionFocus
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.OnboardingStep

@Composable
internal fun OnboardingScreen(
    step: OnboardingStep,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    reviewing: Boolean = false,
    saving: Boolean = false,
    hasWriteError: Boolean = false,
    onRetry: () -> Unit = {}
) {
    val title = when (step) {
        OnboardingStep.WELCOME -> stringResource(R.string.onboarding_welcome_title)

        OnboardingStep.RHYTHM -> stringResource(
            R.string.onboarding_rhythm_title,
            HabitCycleLengthDays
        )

        OnboardingStep.SUPPORT -> stringResource(R.string.onboarding_support_title)

        OnboardingStep.FIRST_HABIT -> stringResource(R.string.onboarding_first_habit_title)
    }
    val cta = when {
        step.next() != null -> R.string.onboarding_next
        reviewing -> R.string.onboarding_finish
        else -> R.string.onboarding_choose_habit
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val windowHeight = maxHeight
        val largeText = LocalDensity.current.fontScale >= 1.4f
        val compact = maxWidth < 370.dp || largeText
        val margin = if (compact) 16.dp else 20.dp
        key(step) {
            Column(
                Modifier.widthIn(max = 440.dp).fillMaxWidth()
                    .semantics {
                        paneTitle = title
                        isTraversalGroup = true
                    }
                    .verticalScroll(rememberScrollState()).heightIn(min = windowHeight)
                    .padding(horizontal = margin, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OnboardingHeader(step, compact, !saving, onBack, onSkip)
                    StepContent(step, title, compact, reviewing)
                }
                StepActions(cta, saving, hasWriteError, onRetry, onNext)
            }
        }
    }
}

@Composable
private fun StepContent(step: OnboardingStep, title: String, compact: Boolean, reviewing: Boolean) {
    if (step == OnboardingStep.WELCOME) WelcomeRoom()
    StepTitle(title, step == OnboardingStep.WELCOME)
    when (step) {
        OnboardingStep.WELCOME -> WelcomeContent()
        OnboardingStep.RHYTHM -> RhythmContent(compact)
        OnboardingStep.SUPPORT -> SupportContent(compact)
        OnboardingStep.FIRST_HABIT -> FirstHabitContent(compact, reviewing)
    }
}

@Composable
private fun StepActions(
    cta: Int,
    saving: Boolean,
    hasWriteError: Boolean,
    onRetry: () -> Unit,
    onNext: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        if (saving) LoadingState(stringResource(R.string.habit_saving))
        if (hasWriteError) {
            OnboardingError(R.string.onboarding_write_error, onRetry)
        }
        HomeCozyCta(
            label = stringResource(cta),
            icon = null,
            onClick = onNext,
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving && !hasWriteError
        )
    }
}

@Composable
private fun StepTitle(title: String, welcome: Boolean) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalInputModeManager.current.inputMode == InputMode.Keyboard
    Text(
        title,
        Modifier.fillMaxWidth().focusRequester(focus).focusable().semantics { heading() },
        style = if (welcome) {
            MaterialTheme.typography.headlineLarge
        } else {
            MaterialTheme.typography.headlineSmall
        },
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    LaunchedEffect(title) {
        if (keyboard) focus.requestFocus()
    }
}

@Composable
private fun OnboardingHeader(
    step: OnboardingStep,
    compact: Boolean,
    enabled: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    val progress: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step.previous() != null) {
                val interactions = remember { MutableInteractionSource() }
                IconButton(
                    onBack,
                    modifier = Modifier.size(JivanaSpacing.TouchTarget)
                        .actionFocus(interactions, circular = true),
                    enabled = enabled,
                    interactionSource = interactions
                ) {
                    Icon(
                        painterResource(R.drawable.ic_nav_back),
                        stringResource(R.string.ds_back),
                        Modifier.size(24.dp),
                        tint = if (enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            StepIndicator(step)
        }
    }
    val skip: @Composable () -> Unit = {
        SecondaryButton(
            stringResource(R.string.onboarding_skip),
            onSkip,
            textOnly = true,
            enabled = enabled
        )
    }
    if (compact) {
        Column(Modifier.fillMaxWidth()) {
            progress()
            Box(Modifier.align(Alignment.End)) { skip() }
        }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            progress()
            skip()
        }
    }
}

@Composable
private fun StepIndicator(step: OnboardingStep) {
    val total = OnboardingStep.entries.size
    val description = stringResource(R.string.onboarding_step_description, step.number, total)
    Column(
        Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            OnboardingStep.entries.forEach { position ->
                val color = if (position == step) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
                Box(Modifier.size(11.dp).background(color, CircleShape))
            }
        }
        Text(
            stringResource(R.string.onboarding_step_number, step.number, total),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
