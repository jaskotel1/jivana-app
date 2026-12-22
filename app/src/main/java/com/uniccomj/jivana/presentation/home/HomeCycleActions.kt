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
import com.uniccomj.jivana.domain.model.HabitAllowance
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
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked =
            maxWidth < 350.dp || LocalDensity.current.fontScale > HorizontalActionsMaxFontScale
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val status = cycle.state.progress.status
            CycleActionLayout(
                stacked = stacked,
                pause = {
                    HomePauseAction(cycle.state, enabled, stacked) {
                        onAction(HomeHabitAction.Pause)
                    }
                },
                skip = { HabitSkipAction(cycle.skips, !enabled, setSkip, status, stacked) },
                correction = {
                    HomeCorrectionAction(enabled && canCorrect, canCorrect, cycle.state) {
                        correcting = true
                    }
                }
            )
            CycleActionNotes(habit, stacked)
            SkipHistory(cycle.skips, !enabled, setSkip)
        }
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
    stacked: Boolean,
    pause: @Composable () -> Unit,
    skip: @Composable () -> Unit,
    correction: @Composable () -> Unit
) {
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pause()
            skip()
            correction()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { pause() }
            Column(Modifier.weight(1f)) { skip() }
            Column(Modifier.weight(1f)) { correction() }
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
    HomeActionTile(
        stringResource(R.string.home_correct),
        R.drawable.ic_home_edit,
        enabled = enabled,
        onClick = onCorrect,
        modifier = Modifier.testTag("habit_correct_open"),
        retainColorWhenDisabled = cycle.progress.status == HabitCycleStatus.COMPLETED,
        detail = if (canCorrect) {
            null
        } else {
            stringResource(
                if (cycle.progress.status == HabitCycleStatus.COMPLETED) {
                    R.string.home_read_only
                } else {
                    R.string.home_correct_no_dates
                }
            )
        }
    )
}

@Composable
private fun HomePauseAction(
    cycle: HabitCycleState,
    enabled: Boolean,
    stacked: Boolean,
    onPause: () -> Unit
) {
    val allowance = cycle.pauseAllowance
    val label = stringResource(R.string.habit_pause)
    val progress = cycle.progress
    var confirming by rememberSaveable { mutableStateOf(false) }
    val allowanceDescription = pauseAllowanceDescription(allowance)
    val detail = when (progress.status) {
        HabitCycleStatus.PAUSED -> if (stacked) {
            stringResource(R.string.home_pause_unavailable_during_pause)
        } else {
            stringResource(R.string.home_pause_in_progress)
        }

        HabitCycleStatus.ACTIVE -> stringResource(
            R.string.home_allowance_fraction,
            allowance.remaining,
            allowance.limit
        )

        else -> stringResource(R.string.home_action_unavailable_feminine)
    }
    HomeActionTile(
        stringResource(R.string.home_pause_action),
        R.drawable.ic_home_pause,
        enabled && cycle.canStartPause,
        onClick = { confirming = true },
        modifier = Modifier.testTag("habit_pause_open"),
        detail = detail,
        retainColorWhenDisabled = progress.status == HabitCycleStatus.COMPLETED,
        detailDescription = when (progress.status) {
            HabitCycleStatus.ACTIVE -> allowanceDescription
            HabitCycleStatus.PAUSED -> "$detail. $allowanceDescription"
            else -> detail
        }
    )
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

@Composable
private fun pauseAllowanceDescription(allowance: HabitAllowance): String = when {
    allowance.limit == 0 -> stringResource(R.string.habit_pause_zero_limit, allowance.limit)

    allowance.remaining == 0 -> stringResource(R.string.habit_pause_limit_reached, allowance.limit)

    else -> pluralStringResource(
        R.plurals.habit_pause_remaining,
        allowance.remaining,
        allowance.remaining,
        allowance.limit
    )
}

@Composable
private fun CycleActionNotes(habit: HomeHabit, stacked: Boolean) {
    val cycle = checkNotNull(habit.currentCycle)
    when (cycle.state.progress.status) {
        HabitCycleStatus.ACTIVE -> {
            cycle.state.pauseStartRejection?.takeUnless {
                it == HabitPauseRejection.LIMIT_REACHED
            }?.let {
                HabitSubtitle(stringResource(pauseRejectionText(it)))
            }
            if (cycle.skips.nextSkip == null && cycle.skips.remaining > 0) {
                HabitSubtitle(stringResource(R.string.habit_skip_ineligible))
            }
        }

        HabitCycleStatus.PAUSED -> {
            if (!stacked) HabitSubtitle(stringResource(R.string.home_skip_paused))
        }

        else -> Unit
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
