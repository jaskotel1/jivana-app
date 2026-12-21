package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.presentation.habitcorrection.HabitCorrectionDialog
import com.uniccomj.jivana.presentation.habitcorrection.correctionEntries
import java.time.LocalDate

@Composable
internal fun HomeCycleActions(
    habit: HomeHabit,
    date: LocalDate,
    enabled: Boolean,
    onAction: (HomeHabitAction) -> Unit
) {
    val cycle = checkNotNull(habit.currentCycle)
    val entries = remember(habit, date) { habit.correctionEntries(date) }
    var correcting by rememberSaveable { mutableStateOf(false) }
    val canCorrect = entries.any { it.rejection == null }
    val setSkip: (HabitSkip, Boolean, String) -> Unit = { skip, apply, requestId ->
        onAction(HomeHabitAction.Skip(skip, apply, requestId))
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CycleActionLayout(
            pause = { HomePauseAction(cycle.state, enabled) { onAction(HomeHabitAction.Pause) } },
            skip = { HabitSkipAction(cycle.skips, !enabled, setSkip) },
            correction = {
                HomeCorrectionAction(enabled && canCorrect, canCorrect, cycle.state) {
                    correcting = true
                }
            }
        )
        SkipHistory(cycle.skips, !enabled, setSkip)
    }
    if (correcting) {
        HabitCorrectionDialog(
            habitName = habit.habit.name,
            initialDate = date,
            entries = entries,
            enabled = enabled,
            onDismiss = { correcting = false }
        ) { target, completed ->
            onAction(HomeHabitAction.Completion(target, completed))
            correcting = false
        }
    }
}

@Composable
private fun CycleActionLayout(
    pause: @Composable () -> Unit,
    skip: @Composable () -> Unit,
    correction: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 350.dp && LocalDensity.current.fontScale <= HorizontalActionsMaxFontScale) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { pause() }
                Column(Modifier.weight(1f)) { skip() }
                Column(Modifier.weight(1f)) { correction() }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pause()
                skip()
                correction()
            }
        }
    }
}

@Composable
private fun HomeCorrectionAction(
    enabled: Boolean,
    canCorrect: Boolean,
    cycle: HabitCycleState,
    onCorrect: () -> Unit
) {
    SecondaryButton(
        stringResource(R.string.home_correct),
        onCorrect,
        Modifier.fillMaxWidth().testTag("habit_correct_open"),
        enabled = enabled
    )
    if (!canCorrect) {
        val message = if (cycle.progress.status == HabitCycleStatus.COMPLETED) {
            R.string.home_read_only
        } else {
            R.string.home_correct_no_dates
        }
        Text(stringResource(message))
    }
}

@Composable
private fun HomePauseAction(cycle: HabitCycleState, enabled: Boolean, onPause: () -> Unit) {
    val allowance = cycle.pauseAllowance
    val label = stringResource(R.string.habit_pause)
    val progress = cycle.progress
    var confirming by rememberSaveable { mutableStateOf(false) }
    val allowanceLabel = when {
        allowance.limit == 0 -> stringResource(R.string.habit_pause_zero_limit, allowance.limit)

        allowance.remaining == 0 -> stringResource(
            R.string.habit_pause_limit_reached,
            allowance.limit
        )

        else -> pluralStringResource(
            R.plurals.habit_pause_remaining,
            allowance.remaining,
            allowance.remaining,
            allowance.limit
        )
    }
    SecondaryButton(
        label,
        { confirming = true },
        Modifier.fillMaxWidth().testTag("habit_pause_open"),
        enabled = enabled && cycle.canStartPause
    )
    Text(allowanceLabel)
    cycle.pauseStartRejection?.takeUnless { it == HabitPauseRejection.LIMIT_REACHED }?.let {
        Text(stringResource(pauseRejectionText(it)))
    }
    if (confirming) {
        ConfirmationDialog(
            title = label,
            message = stringResource(
                R.string.home_pause_confirmation,
                (progress.activeDays - 1).coerceAtLeast(0),
                HabitCycleLengthDays,
                allowance.remaining
            ),
            confirmLabel = label,
            onConfirm = {
                confirming = false
                onPause()
            },
            onDismiss = { confirming = false },
            enabled = enabled && cycle.canStartPause,
            confirmModifier = Modifier.testTag("habit_pause_confirm")
        )
    }
}

internal fun pauseRejectionText(reason: HabitPauseRejection): Int = when (reason) {
    HabitPauseRejection.INACTIVE_CYCLE -> R.string.habit_pause_inactive
    HabitPauseRejection.COMPLETION_EXISTS -> R.string.home_pause_completion_exists
    HabitPauseRejection.DATE_CONFLICT -> R.string.habit_pause_date_conflict
    HabitPauseRejection.LIMIT_REACHED -> R.string.habit_pause_limit_changed
    HabitPauseRejection.SKIP_CONFLICT -> R.string.habit_pause_skip_conflict
}

private const val HorizontalActionsMaxFontScale = 1.15f
