package com.uniccomj.jivana.presentation.home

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
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitSkipState
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
internal fun HabitSkipAction(
    state: HabitSkipState,
    working: Boolean,
    onSetSkip: (HabitSkip, Boolean, String) -> Unit,
    status: HabitCycleStatus = HabitCycleStatus.ACTIVE,
    stacked: Boolean = false
) {
    val period = state.currentPeriod
    val nextSkip = state.nextSkip
    var confirmedSkipId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestId by rememberSaveable { mutableStateOf<String?>(null) }
    val showsAllowance = status == HabitCycleStatus.ACTIVE || status == HabitCycleStatus.PAUSED
    val detail = when {
        stacked && status == HabitCycleStatus.PAUSED ->
            stringResource(R.string.home_skip_unavailable_during_pause)

        showsAllowance ->
            stringResource(R.string.home_allowance_fraction, state.remaining, state.limit)

        else -> stringResource(R.string.home_skip_unavailable)
    }
    HomeActionTile(
        title = stringResource(R.string.home_skip_action),
        icon = R.drawable.ic_home_skip,
        onClick = {
            confirmedSkipId = nextSkip?.id
            requestId = UUID.randomUUID().toString()
        },
        enabled = !working && nextSkip != null,
        modifier = Modifier.testTag("habit_skip_open"),
        detail = detail,
        retainColorWhenDisabled = status == HabitCycleStatus.COMPLETED,
        detailDescription = when {
            stacked && status == HabitCycleStatus.PAUSED ->
                "$detail. ${skipAllowanceDescription(state)}"

            showsAllowance -> skipAllowanceDescription(state)

            else -> detail
        }
    )
    val token = requestId
    val pendingSkip = nextSkip?.takeIf { it.id == confirmedSkipId }
    if (pendingSkip != null && period != null && token != null) {
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(LocalConfiguration.current.locales[0])
        SkipConfirmationDialog(
            message = stringResource(
                R.string.home_skip_confirmation,
                period.id.startDate.format(formatter),
                period.endDate.format(formatter),
                state.remaining,
                (period.requiredAfterSkip - 1).coerceAtLeast(0)
            ),
            enabled = !working,
            onDismiss = { confirmedSkipId = null },
            onConfirm = {
                confirmedSkipId = null
                onSetSkip(pendingSkip, true, token)
            }
        )
    }
}

@Composable
private fun skipAllowanceDescription(state: HabitSkipState): String = when {
    state.limit == 0 -> stringResource(R.string.habit_skip_zero_limit, state.limit)

    state.remaining == 0 -> stringResource(R.string.habit_skip_exhausted, state.limit)

    else -> pluralStringResource(
        R.plurals.habit_skip_remaining,
        state.remaining,
        state.remaining,
        state.limit
    )
}

@Composable
private fun SkipConfirmationDialog(
    message: String,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val title = stringResource(R.string.habit_skip_use)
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
internal fun SkipHistory(
    state: HabitSkipState,
    working: Boolean,
    onSetSkip: (HabitSkip, Boolean, String) -> Unit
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
            onClick = { onSetSkip(skip, false, UUID.randomUUID().toString()) },
            enabled = !working && state.canUndo(skip),
            modifier = Modifier.testTag("habit_skip_undo_${skip.id}")
        ) { Text(stringResource(R.string.habit_skip_undo)) }
    }
    state.periods.lastOrNull { it.settledOn != null }?.let {
        HabitSubtitle(
            stringResource(
                R.string.habit_skip_last_result,
                stringResource(periodOutcomeResource(it.outcome))
            )
        )
    }
}

internal fun periodOutcomeResource(outcome: HabitPeriodOutcome): Int = when (outcome) {
    HabitPeriodOutcome.FULL_SUCCESS -> R.string.habit_period_full
    HabitPeriodOutcome.CONDITIONAL_SUCCESS -> R.string.habit_period_conditional
    HabitPeriodOutcome.FAILURE -> R.string.habit_period_failure
    HabitPeriodOutcome.PENDING -> R.string.habit_period_pending
    HabitPeriodOutcome.NOT_APPLICABLE -> R.string.habit_period_not_applicable
}
