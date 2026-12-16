package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.EmptyState
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitCycleProgress
import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun HabitManagementPanel(
    state: HabitManagementState,
    onCreateHabit: () -> Unit,
    onArchive: (String) -> Unit,
    onResolveConflict: (String, Set<String>) -> Unit,
    onStartCycle: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String, LocalDate) -> Unit,
    onSetSkip: (HabitSkip, Boolean) -> Unit = { _, _ -> }
) {
    var confirmation by remember { mutableStateOf<HabitConfirmation?>(null) }
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val habits = state.activeHabits
        when {
            habits == null -> if (!state.failed) {
                LoadingState(
                    stringResource(R.string.habit_loading)
                )
            }

            habits.isEmpty() -> EmptyState(
                title = stringResource(R.string.ds_empty_title),
                description = stringResource(R.string.ds_empty_description)
            ) { AddHabitButton(onCreateHabit, enabled = !state.working) }

            habits.size == 1 -> CozyCard {
                ActiveHabit(
                    habit = habits.single(),
                    state = state,
                    onStartCycle = onStartCycle,
                    onPause = onPause,
                    onResume = onResume,
                    onArchive = { confirmation = HabitConfirmation(it) }
                )
            }

            else -> LegacyHabitChoices(habits, !state.working) { habit ->
                confirmation = HabitConfirmation(habit, habits.map { it.id }.toSet())
            }
        }
        state.skips?.let { HabitSkipPanel(it, state.working, state.skipError, onSetSkip) }
        if (state.failed) {
            Text(
                stringResource(R.string.habit_management_error),
                color = MaterialTheme.colorScheme.error
            )
        }
        if (state.cycle == null) state.pauseError?.let { PauseErrorText(it) }
    }
    confirmation?.let { choice ->
        HabitConfirmationDialog(
            choice = choice,
            onDismiss = { confirmation = null },
            onConfirm = {
                confirmation = null
                val activeIds = choice.expectedActiveIds
                if (activeIds == null) {
                    onArchive(choice.habit.id)
                } else {
                    onResolveConflict(choice.habit.id, activeIds)
                }
            }
        )
    }
}

@Composable
private fun PauseErrorText(reason: HabitPauseRejection) {
    val message = when (reason) {
        HabitPauseRejection.INACTIVE_CYCLE -> R.string.habit_pause_inactive
        HabitPauseRejection.COMPLETION_EXISTS -> R.string.habit_pause_completion_exists
        HabitPauseRejection.DATE_CONFLICT -> R.string.habit_pause_date_conflict
        HabitPauseRejection.LIMIT_REACHED -> R.string.habit_pause_limit_changed
        HabitPauseRejection.SKIP_CONFLICT -> R.string.habit_pause_skip_conflict
    }
    Text(stringResource(message), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun ActiveHabit(
    habit: Habit,
    state: HabitManagementState,
    onStartCycle: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String, LocalDate) -> Unit,
    onArchive: (Habit) -> Unit
) {
    val enabled = !state.working
    val cycle = state.cycle
    Text(
        habit.name,
        modifier = Modifier.testTag("habit_active_name"),
        style = MaterialTheme.typography.titleMedium
    )
    Text(stringResource(R.string.habit_active_limit))
    if (cycle == null) {
        TextButton(onClick = { onStartCycle(habit.id) }, enabled = enabled) {
            Text(stringResource(R.string.habit_cycle_start))
        }
    } else {
        CycleProgressText(cycle.progress)
        HabitPauseActions(
            cycle = cycle,
            enabled = enabled,
            error = state.pauseError,
            onPause = { onPause(habit.id) },
            onResume = { onResume(habit.id, it) }
        )
    }
    SecondaryButton(
        label = stringResource(R.string.habit_archive),
        onClick = { onArchive(habit) },
        enabled = enabled,
        modifier = Modifier.testTag("habit_archive_open")
    )
}

@Composable
private fun HabitPauseActions(
    cycle: HabitCycleState,
    enabled: Boolean,
    error: HabitPauseRejection?,
    onPause: () -> Unit,
    onResume: (LocalDate) -> Unit
) {
    var confirming by rememberSaveable(cycle.cycleId) { mutableStateOf(false) }
    when (cycle.progress.status) {
        HabitCycleStatus.ACTIVE -> {
            val canStart = enabled && cycle.canStartPause
            val pauseLabel = stringResource(R.string.habit_pause)
            PauseAllowanceText(cycle.pauseAllowance)
            SecondaryButton(
                label = pauseLabel,
                onClick = { confirming = true },
                enabled = canStart,
                modifier = Modifier.testTag("habit_pause_open")
            )
            if (confirming) {
                val explanation = stringResource(R.string.habit_pause_confirmation)
                ConfirmationDialog(
                    title = pauseLabel,
                    message = explanation,
                    confirmLabel = pauseLabel,
                    onDismiss = { confirming = false },
                    onConfirm = {
                        confirming = false
                        onPause()
                    },
                    enabled = canStart,
                    confirmModifier = Modifier.testTag("habit_pause_confirm")
                )
            }
            val reason = error ?: cycle.pauseStartRejection
            if (reason != null && (
                    reason != HabitPauseRejection.LIMIT_REACHED ||
                        cycle.pauseAllowance.remaining > 0
                    )
            ) {
                PauseErrorText(reason)
            }
        }

        HabitCycleStatus.PAUSED -> cycle.progress.pause?.let { pause ->
            Text(stringResource(R.string.habit_paused))
            Text(
                stringResource(
                    R.string.habit_pause_start_date,
                    pause.startDate.format(habitDateFormatter())
                )
            )
            Text(stringResource(R.string.habit_pause_days, pause.days))
            PrimaryButton(
                label = stringResource(R.string.habit_resume),
                onClick = { onResume(pause.startDate) },
                enabled = enabled && cycle.canResume,
                modifier = Modifier.testTag("habit_resume")
            )
            (error ?: cycle.resumeRejection)?.let { PauseErrorText(it) }
        }

        else -> Unit
    }
}

@Composable
private fun PauseAllowanceText(allowance: HabitAllowance) {
    val message = when {
        allowance.limit == 0 -> stringResource(R.string.habit_pause_zero_limit, allowance.limit)

        allowance.remaining == 0 ->
            stringResource(R.string.habit_pause_limit_reached, allowance.limit)

        else -> pluralStringResource(
            R.plurals.habit_pause_remaining,
            allowance.remaining,
            allowance.remaining,
            allowance.limit
        )
    }
    Text(message)
}

@Composable
private fun CycleProgressText(progress: HabitCycleProgress) {
    val formatter = habitDateFormatter()
    val message = when (progress.status) {
        HabitCycleStatus.SCHEDULED ->
            stringResource(R.string.habit_cycle_scheduled, progress.startDate.format(formatter))

        HabitCycleStatus.ACTIVE -> stringResource(
            R.string.habit_cycle_day,
            progress.activeDays,
            HabitCycleLengthDays
        )

        HabitCycleStatus.PAUSED -> stringResource(
            R.string.habit_cycle_paused,
            progress.activeDays,
            HabitCycleLengthDays
        )

        HabitCycleStatus.COMPLETED -> stringResource(R.string.habit_cycle_completed)

        HabitCycleStatus.ARCHIVED -> return
    }
    Text(message, modifier = Modifier.testTag("habit_cycle_progress"))
    progress.endDate?.let {
        Text(
            stringResource(R.string.habit_cycle_end, it.format(formatter)),
            modifier = Modifier.testTag("habit_cycle_end")
        )
    }
}

@Composable
private fun habitDateFormatter(): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(LocalConfiguration.current.locales[0])

@Composable
private fun LegacyHabitChoices(habits: List<Habit>, enabled: Boolean, onKeep: (Habit) -> Unit) {
    Text(
        stringResource(R.string.habit_legacy_conflict),
        modifier = Modifier.testTag("habit_conflict")
    )
    for (habit in habits) {
        Button(
            shape = MaterialTheme.shapes.medium,
            onClick = { onKeep(habit) },
            enabled = enabled,
            modifier = Modifier.testTag("habit_keep_${habit.id}")
        ) {
            Column {
                Text(stringResource(R.string.habit_keep_choice, habit.name, habit.startDate))
                habit.description?.let { Text(it) }
            }
        }
    }
}

private data class HabitConfirmation(val habit: Habit, val expectedActiveIds: Set<String>? = null)

@Composable
private fun HabitConfirmationDialog(
    choice: HabitConfirmation,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val resolvingConflict = choice.expectedActiveIds != null
    val message = if (resolvingConflict) {
        stringResource(R.string.habit_keep_confirmation, choice.habit.name)
    } else {
        stringResource(R.string.habit_archive_confirmation, choice.habit.name)
    }
    val action = if (resolvingConflict) R.string.habit_keep else R.string.habit_archive
    ConfirmationDialog(
        title = stringResource(action),
        message = message,
        confirmLabel = stringResource(action),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        destructive = true,
        confirmModifier = Modifier.testTag("habit_manage_confirm")
    )
}
