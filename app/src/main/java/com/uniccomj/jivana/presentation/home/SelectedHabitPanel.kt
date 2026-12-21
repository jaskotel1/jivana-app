package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.domain.repository.HomeHabitContext
import com.uniccomj.jivana.presentation.habitcorrection.correctionRejectionText
import com.uniccomj.jivana.presentation.habitcorrection.dateFormatter
import java.time.LocalDate

@Composable
internal fun SelectedHabitPanel(
    habit: HomeHabit,
    context: HomeHabitContext,
    state: HomeUiState,
    onAction: (HomeHabitAction) -> Unit
) {
    val cycle = habit.currentCycle
    val enabled = state.canWrite
    CozyCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CardHeading(habit.habit.name, Modifier.weight(1f).testTag("habit_active_name"))
            HabitArchiveMenu(
                habit.habit.name,
                enabled && habit.canArchive &&
                    cycle?.resultStatus != HabitCycleResultStatus.FINALIZING
            ) { onAction(HomeHabitAction.Archive) }
        }
        if (cycle == null) {
            PrimaryButton(
                stringResource(R.string.habit_cycle_start),
                { onAction(HomeHabitAction.StartFirstCycle) },
                enabled = enabled && habit.canStartFirstCycle
            )
        } else {
            CurrentHabitStatus(habit, cycle, context.date, state, onAction)
            val pause = cycle.state.progress.pause
            if (pause != null && cycle.state.progress.status == HabitCycleStatus.PAUSED) {
                PrimaryButton(
                    stringResource(R.string.habit_resume),
                    { onAction(HomeHabitAction.Resume(pause.startDate)) },
                    Modifier.fillMaxWidth().testTag("habit_resume"),
                    enabled = enabled && cycle.state.canResume
                )
                cycle.state.resumeRejection?.let { Text(stringResource(pauseRejectionText(it))) }
            }
        }
        state.actionError?.let { HomeActionError(it) }
    }
    if (cycle != null) {
        HomeCycleProgress(cycle)
        HomeCycleActions(habit, context.date, enabled, onAction)
    }
}

@Composable
private fun CurrentHabitStatus(
    habit: HomeHabit,
    cycle: HomeHabitCycle,
    date: LocalDate,
    state: HomeUiState,
    onAction: (HomeHabitAction) -> Unit
) {
    val progress = cycle.state.progress
    val formatter = dateFormatter()
    when {
        cycle.resultStatus == HabitCycleResultStatus.FINALIZED ->
            Text(stringResource(R.string.habit_cycle_completed))

        cycle.resultStatus == HabitCycleResultStatus.FINALIZING ->
            Text(stringResource(R.string.home_finalizing))

        progress.status == HabitCycleStatus.SCHEDULED ->
            Text(
                stringResource(R.string.habit_cycle_scheduled, progress.startDate.format(formatter))
            )

        progress.status == HabitCycleStatus.PAUSED -> {
            Text(stringResource(R.string.habit_paused))
            progress.pause?.let {
                Text(
                    stringResource(R.string.habit_pause_start_date, it.startDate.format(formatter))
                )
                Text(stringResource(R.string.habit_pause_days, it.days))
            }
        }

        else -> {
            CompletionRow(habit, cycle, date, state) {
                onAction(HomeHabitAction.Completion(date, completed = true))
            }
            val schedule = cycle.cycle.schedule
            val period = cycle.skips.currentPeriod
            if (schedule is HabitSchedule.WeeklyTarget && period != null) {
                HomeWeeklyProgress(schedule, period)
            }
        }
    }
}

@Composable
private fun CompletionRow(
    habit: HomeHabit,
    cycle: HomeHabitCycle,
    date: LocalDate,
    state: HomeUiState,
    onComplete: () -> Unit
) {
    val completed = date in cycle.completedDates
    val rejection = habit.completionRejection(date)
    val label = when {
        completed -> R.string.home_done_today

        rejection != null -> correctionRejectionText(rejection)

        cycle.skips.currentPeriod?.skipCount == 1 &&
            cycle.cycle.schedule !is HabitSchedule.WeeklyTarget ->
            R.string.home_skipped_today

        else -> R.string.home_not_done
    }
    val formattedDate = date.format(dateFormatter())
    val scheduleLabel = when (cycle.cycle.schedule) {
        HabitSchedule.Daily -> R.string.home_daily
        is HabitSchedule.WeeklyTarget -> R.string.home_weekly
        is HabitSchedule.LegacyWeekdays -> R.string.home_selected_days
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            val colors = MaterialTheme.colorScheme
            Text(
                stringResource(
                    R.string.home_schedule_date,
                    stringResource(scheduleLabel),
                    formattedDate
                )
            )
            Text(
                stringResource(label),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = if (completed) colors.secondary else colors.onSurface
            )
        }
        if (rejection == null || completed) {
            CompletionButton(
                completed,
                state.canWrite,
                state.pending?.context == state.context &&
                    state.pending?.action == HomeHabitAction.Completion(date, true),
                stringResource(R.string.home_complete_for_date, habit.habit.name, formattedDate),
                onComplete
            )
        }
    }
}

@Composable
private fun CompletionButton(
    completed: Boolean,
    enabled: Boolean,
    busy: Boolean,
    label: String,
    onComplete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val description = when {
        completed -> stringResource(R.string.home_done_today)
        busy -> stringResource(R.string.home_saving)
        else -> label
    }
    Button(
        onClick = onComplete,
        enabled = enabled && !completed && !busy,
        modifier = Modifier.size(54.dp).testTag("habit_complete").semantics {
            contentDescription = description
        },
        shape = CircleShape,
        border = BorderStroke(1.dp, if (completed) colors.secondary else colors.primary),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.surfaceContainerLowest,
            contentColor = colors.primary,
            disabledContainerColor = if (completed) {
                colors.secondary
            } else {
                colors.surfaceContainerLowest
            },
            disabledContentColor = if (completed) colors.onSecondary else colors.onSurfaceVariant
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(painterResource(R.drawable.ic_habit_check), contentDescription = null)
        }
    }
}

@Composable
private fun HabitArchiveMenu(habitName: String, enabled: Boolean, onArchive: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.home_habit_options, habitName)
    Column {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("habit_options").semantics {
                contentDescription =
                    description
            },
            enabled = enabled
        ) {
            Icon(painterResource(R.drawable.ic_habit_options), contentDescription = null)
        }
        DropdownMenu(expanded, { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.habit_archive)) },
                onClick = {
                    expanded = false
                    confirming = true
                },
                modifier = Modifier.testTag("habit_archive_open"),
                enabled = enabled
            )
        }
    }
    if (confirming) {
        val label = stringResource(R.string.habit_archive)
        ConfirmationDialog(
            title = label,
            message = stringResource(R.string.home_archive_confirmation, habitName),
            confirmLabel = label,
            onConfirm = {
                confirming = false
                onArchive()
            },
            onDismiss = { confirming = false },
            enabled = enabled,
            destructive = true,
            confirmModifier = Modifier.testTag("habit_manage_confirm")
        )
    }
}
