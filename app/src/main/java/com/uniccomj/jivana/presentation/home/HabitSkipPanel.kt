package com.uniccomj.jivana.presentation.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.repository.HabitSkipRejection
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun HabitSkipPanel(
    state: HabitSkipState,
    working: Boolean,
    error: HabitSkipRejection?,
    onSetSkip: (HabitSkip, Boolean) -> Unit
) {
    val period = state.currentPeriod
    val nextSkip = state.nextSkip
    var confirming by rememberSaveable(state.cycleId, nextSkip?.id) { mutableStateOf(false) }
    SkipAllowanceText(state)
    period?.let {
        Text(
            stringResource(
                R.string.habit_skip_progress,
                it.completedDays,
                it.effectiveTarget,
                it.requiredAfterSkip
            )
        )
        Text(
            stringResource(periodOutcomeResource(it.outcome)),
            Modifier.testTag("habit_period_outcome")
        )
    }
    SecondaryButton(
        label = stringResource(R.string.habit_skip_use),
        onClick = { confirming = true },
        enabled = !working && nextSkip != null,
        modifier = Modifier.testTag("habit_skip_open")
    )
    if (confirming && nextSkip != null) {
        SkipConfirmationDialog(
            enabled = !working,
            onDismiss = { confirming = false },
            onConfirm = {
                confirming = false
                onSetSkip(nextSkip, true)
            }
        )
    }
    SkipHistory(state, working, onSetSkip)
    if (error != null && (error != HabitSkipRejection.LIMIT_REACHED || state.remaining > 0)) {
        val message = when (error) {
            HabitSkipRejection.LIMIT_REACHED -> R.string.habit_skip_limit_changed
            HabitSkipRejection.INACTIVE_CYCLE -> R.string.habit_skip_inactive
            else -> R.string.habit_skip_ineligible
        }
        Text(stringResource(message), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SkipAllowanceText(state: HabitSkipState) {
    val message = when {
        state.limit == 0 -> stringResource(R.string.habit_skip_zero_limit, state.limit)

        state.remaining == 0 -> stringResource(R.string.habit_skip_exhausted, state.limit)

        else -> pluralStringResource(
            R.plurals.habit_skip_remaining,
            state.remaining,
            state.remaining,
            state.limit
        )
    }
    Text(message)
}

@Composable
private fun SkipConfirmationDialog(enabled: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val title = stringResource(R.string.habit_skip_use)
    val message = stringResource(R.string.habit_skip_confirmation)
    ConfirmationDialog(
        title = title,
        message = message,
        confirmLabel = title,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        enabled = enabled,
        confirmModifier = Modifier.testTag("habit_skip_confirm")
    )
}

@Composable
private fun SkipHistory(
    state: HabitSkipState,
    working: Boolean,
    onSetSkip: (HabitSkip, Boolean) -> Unit
) {
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(LocalConfiguration.current.locales[0])
    for (skip in state.activeSkips) {
        Text(
            stringResource(
                R.string.habit_skip_used,
                skip.periodId.startDate.format(formatter),
                skip.unit
            ),
            modifier = Modifier.testTag("habit_skip_used")
        )
        TextButton(
            onClick = { onSetSkip(skip, false) },
            enabled = !working && state.canUndo(skip),
            modifier = Modifier.testTag("habit_skip_undo_${skip.id}")
        ) { Text(stringResource(R.string.habit_skip_undo)) }
    }
    state.periods.lastOrNull { it.settledOn != null }?.let {
        Text(
            stringResource(
                R.string.habit_skip_last_result,
                stringResource(periodOutcomeResource(it.outcome))
            )
        )
    }
}

private fun periodOutcomeResource(outcome: HabitPeriodOutcome): Int = when (outcome) {
    HabitPeriodOutcome.FULL_SUCCESS -> R.string.habit_period_full
    HabitPeriodOutcome.CONDITIONAL_SUCCESS -> R.string.habit_period_conditional
    HabitPeriodOutcome.FAILURE -> R.string.habit_period_failure
    HabitPeriodOutcome.PENDING -> R.string.habit_period_pending
    HabitPeriodOutcome.NOT_APPLICABLE -> R.string.habit_period_not_applicable
}
