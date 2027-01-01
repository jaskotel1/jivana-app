package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.HomeCozyControl
import com.uniccomj.jivana.core.ui.components.HomeCozyCta
import com.uniccomj.jivana.core.ui.components.HomeCozyTone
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
    onViewSummary: (String) -> Unit,
    achievementNotice: @Composable () -> Unit = {},
    onAction: (HomeHabitAction) -> Unit
) {
    val cycle = habit.currentCycle
    val enabled = state.canWrite
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val cardSize = if (cycle?.resultStatus == HabitCycleResultStatus.FINALIZED) {
            Modifier.heightIn(min = 116.dp)
        } else {
            Modifier
        }
        CozyCard(cardSize, homePolish = true) {
            Box {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        habit.habit.name,
                        Modifier.fillMaxWidth().padding(end = 48.dp)
                            .testTag("habit_active_name").semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (cycle == null) {
                        PrimaryButton(
                            stringResource(R.string.habit_cycle_start),
                            { onAction(HomeHabitAction.StartFirstCycle) },
                            enabled = enabled && habit.canStartFirstCycle
                        )
                    } else {
                        CurrentHabitStatus(habit, cycle, context.date, state, onAction)
                    }
                    state.actionError?.let { HomeActionError(it) }
                }
                HabitArchiveMenu(
                    habit.habit.name,
                    enabled && habit.canArchive &&
                        cycle?.resultStatus != HabitCycleResultStatus.FINALIZING,
                    Modifier.align(Alignment.TopEnd).offset(x = 16.dp, y = (-16).dp)
                ) { onAction(HomeHabitAction.Archive) }
            }
            if (cycle?.resultStatus == HabitCycleResultStatus.FINALIZED) {
                PrimaryButton(
                    stringResource(R.string.cycle_view_summary),
                    { onViewSummary(cycle.cycle.id) },
                    Modifier.fillMaxWidth().testTag("cycle_view_summary")
                )
            }
        }
        achievementNotice()
        if (cycle != null) {
            HomeCycleProgress(cycle)
            HomeCycleActions(habit, context.date, enabled, onAction)
        }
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
    when {
        cycle.resultStatus == HabitCycleResultStatus.FINALIZED ->
            HabitSubtitle(stringResource(R.string.home_completed))

        cycle.resultStatus == HabitCycleResultStatus.FINALIZING ->
            HabitSubtitle(stringResource(R.string.home_finalizing))

        progress.status == HabitCycleStatus.SCHEDULED ->
            HabitSubtitle(
                stringResource(R.string.habit_cycle_scheduled, homeDate(progress.startDate))
            )

        progress.status == HabitCycleStatus.PAUSED -> PausedHabitStatus(
            cycle,
            state.canWrite,
            onAction
        )

        else -> CompletionRow(habit, cycle, date, state) {
            onAction(HomeHabitAction.Completion(date, completed = true))
        }
    }
}

@Composable
private fun PausedHabitStatus(
    cycle: HomeHabitCycle,
    enabled: Boolean,
    onAction: (HomeHabitAction) -> Unit
) {
    val pause = cycle.state.progress.pause ?: return
    val duration = stringResource(R.string.habit_pause_days, pause.days)
    HabitSubtitle(
        stringResource(R.string.home_paused_since, homeDate(pause.startDate)),
        Modifier.semantics { stateDescription = duration }
    )
    HomeCozyCta(
        stringResource(R.string.home_resume_action),
        R.drawable.ic_cozy_resume,
        onClick = { onAction(HomeHabitAction.Resume(pause.startDate)) },
        modifier = Modifier.fillMaxWidth().testTag("habit_resume"),
        enabled = enabled && cycle.state.canResume,
        tone = HomeCozyTone.Lavender
    )
    cycle.state.resumeRejection?.let { HabitSubtitle(stringResource(pauseRejectionText(it))) }
}

@Composable
internal fun HabitSubtitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium
    )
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
    val weekly = cycle.cycle.schedule is HabitSchedule.WeeklyTarget &&
        cycle.skips.currentPeriod != null
    val label = when {
        completed -> R.string.home_done_today

        rejection != null -> correctionRejectionText(rejection)

        cycle.skips.currentPeriod?.skipCount == 1 &&
            cycle.cycle.schedule !is HabitSchedule.WeeklyTarget ->
            R.string.home_skipped_today

        else -> R.string.home_not_done
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = if (weekly) Alignment.Top else Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (weekly) 8.dp else 4.dp)
        ) {
            CompletionInfo(cycle, date, label, completed, label != R.string.home_not_done)
        }
        if (rejection == null || completed) {
            CompletionButton(
                completed,
                state.canWrite,
                state.pending?.context == state.context &&
                    state.pending?.action == HomeHabitAction.Completion(date, true),
                stringResource(
                    R.string.home_complete_for_date,
                    habit.habit.name,
                    date.format(dateFormatter())
                ),
                Modifier.padding(top = if (weekly) 4.dp else 0.dp),
                onComplete
            )
        }
    }
}

@Composable
private fun CompletionInfo(
    cycle: HomeHabitCycle,
    date: LocalDate,
    label: Int,
    completed: Boolean,
    showWeeklyStatus: Boolean
) {
    val schedule = cycle.cycle.schedule
    val period = cycle.skips.currentPeriod
    if (schedule is HabitSchedule.WeeklyTarget && period != null) {
        HomeWeeklyProgress(schedule, period)
    } else {
        val scheduleLabel = when (schedule) {
            HabitSchedule.Daily -> R.string.home_daily
            is HabitSchedule.WeeklyTarget -> R.string.home_weekly
            is HabitSchedule.LegacyWeekdays -> R.string.home_selected_days
        }
        HabitSubtitle(
            stringResource(
                R.string.home_schedule_date,
                stringResource(scheduleLabel),
                homeDate(date)
            )
        )
    }
    if (schedule !is HabitSchedule.WeeklyTarget || showWeeklyStatus) {
        val colors = MaterialTheme.colorScheme
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (completed) {
                Icon(
                    painterResource(R.drawable.ic_habit_check),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.secondary
                )
            }
            Text(
                stringResource(label),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = if (completed) colors.secondary else colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (completed) FontWeight.SemiBold else FontWeight.Normal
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
    modifier: Modifier,
    onComplete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val description = when {
        completed -> stringResource(R.string.home_done_today)
        busy -> stringResource(R.string.home_saving)
        else -> label
    }
    HomeCozyControl(
        tone = if (completed) HomeCozyTone.Completed else HomeCozyTone.Ready,
        onClick = onComplete,
        enabled = enabled && !completed && !busy,
        modifier = modifier.size(54.dp).testTag("habit_complete").semantics {
            contentDescription = description
            if (busy) liveRegion = LiveRegionMode.Polite
        },
        shape = CircleShape,
        circular = true
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(
                painterResource(R.drawable.ic_cozy_check),
                contentDescription = null,
                modifier = Modifier.size(30.dp),
                tint = when {
                    completed -> Color.White
                    enabled -> colors.primary
                    else -> colors.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun HabitArchiveMenu(
    habitName: String,
    enabled: Boolean,
    modifier: Modifier,
    onArchive: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(R.string.home_habit_options, habitName)
    Column(modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("habit_options").semantics {
                contentDescription =
                    description
            },
            enabled = enabled
        ) {
            Icon(
                painterResource(R.drawable.ic_habit_options),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
