package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.ProgressCycleStatus
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.usecase.day
import com.uniccomj.jivana.domain.usecase.weeks
import java.time.LocalDate

@Composable
internal fun WeeklyOverview(history: ProgressHistory, onWeek: (LocalDate) -> Unit) {
    val weeks = history.weeks()
    val current = weeks.firstOrNull {
        history.today >= it.id.startDate && history.today <= it.endDate
    } ?: weeks.firstOrNull { it.outcome != HabitPeriodOutcome.NOT_APPLICABLE }
    ProgressCard {
        ProgressHeading(stringResource(R.string.progress_weekly_goal), R.drawable.ic_progress_flag)
        if (current != null) {
            WeekProgress(history, current)
        } else {
            val goal = (history.cycle.schedule as HabitSchedule.WeeklyTarget).completionsPerWeek
            Text(stringResource(R.string.progress_weekly_target, goal))
        }
    }
    WeekList(history, weeks.take(WeeklyPreviewCount), R.string.progress_weekly_settlement, onWeek)
}

@Composable
internal fun WeekDetails(
    history: ProgressHistory,
    period: HabitPeriod,
    onOpen: (ProgressOpen) -> Unit
) {
    ProgressContext(history)
    ProgressCard {
        val goal = (history.cycle.schedule as HabitSchedule.WeeklyTarget).completionsPerWeek
        val title = if (period.activeDays in
            1..6
        ) {
            R.string.progress_weekly_partial
        } else {
            R.string.progress_weekly_goal
        }
        ProgressHeading(stringResource(title), R.drawable.ic_progress_workout)
        Text(rangeLabel(period.id.startDate, period.endDate))
        WeekProgress(history, period, illustrated = true)
        Text(stringResource(R.string.progress_weekly_target, goal))
        if (period.activeDays > 0) {
            Text(
                stringResource(
                    R.string.progress_weekly_threshold,
                    period.activeDays,
                    period.effectiveTarget
                )
            )
        }
        if (period.skipCount > 0) {
            Text(pluralStringResource(R.plurals.progress_skips, period.skipCount, period.skipCount))
            Text(stringResource(R.string.progress_weekly_after_skip, period.requiredAfterSkip))
        }
        ProgressDivider()
        WeekStatus(history, period)
    }
    WeekList(
        history,
        history.weeks().filter { it.id != period.id },
        R.string.progress_weekly_results
    ) {
        onOpen(ProgressOpen(ProgressScreen.WEEK, history.entry.selection, it))
    }
    WeekDates(history, period, onOpen)
}

@Composable
private fun WeekDates(
    history: ProgressHistory,
    period: HabitPeriod,
    onOpen: (ProgressOpen) -> Unit
) {
    var showDates by rememberSaveable(period.id.startDate) { mutableStateOf(false) }
    ProgressCard {
        ProgressHeading(stringResource(R.string.progress_dates), R.drawable.ic_cozy_calendar)
        val dates = generateSequence(maxOf(period.id.startDate, history.cycle.startDate)) {
            it.plusDays(1)
        }
            .takeWhile { it <= period.endDate }.map(history::day).toList()
        val completed = dates.filter { it.date in history.completedDates }
        if (showDates) {
            dates.forEach { day ->
                DayListRow(day, history.today) {
                    onOpen(ProgressOpen(ProgressScreen.DAY, history.entry.selection, it))
                }
            }
        } else {
            completed.forEach { day ->
                DayListRow(day, history.today) {
                    onOpen(ProgressOpen(ProgressScreen.DAY, history.entry.selection, it))
                }
            }
            SecondaryButton(
                stringResource(R.string.progress_show_dates),
                { showDates = true },
                Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun WeekProgress(
    history: ProgressHistory,
    period: HabitPeriod,
    illustrated: Boolean = false
) {
    if (period.effectiveTarget == 0) {
        WeekStatus(history, period)
        return
    }
    val value = stringResource(
        R.string.progress_weekly_counter,
        period.completedDays,
        period.effectiveTarget
    )
    val ratio = stringResource(
        R.string.progress_ratio,
        period.completedDays,
        period.effectiveTarget
    )
    if (illustrated && !progressCompact()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressPicture(R.drawable.ic_progress_workout, Modifier.size(76.dp))
            ProgressEmphasizedValue(value, ratio)
        }
    } else {
        ProgressEmphasizedValue(value, ratio)
    }
    WeekSegments(period)
    if (period.skipCount > 0) {
        Text(pluralStringResource(R.plurals.progress_skips, period.skipCount, period.skipCount))
    }
}

@Composable
private fun WeekSegments(period: HabitPeriod) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(period.effectiveTarget) { index ->
            val fill = when {
                index < period.completedDays ->
                    Brush.verticalGradient(
                        listOf(ProgressColors.greenLight, ProgressColors.greenDeep)
                    )

                index < period.completedDays + period.skipCount ->
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )

                else -> Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            }
            Box(
                Modifier.weight(1f).heightIn(min = 20.dp).clip(shape).background(fill)
                    .border(1.dp, ProgressColors.line, shape),
                contentAlignment = Alignment.Center
            ) {
                val glyph = when {
                    index < period.completedDays -> ProgressMark.CHECK.glyph
                    index < period.completedDays + period.skipCount -> ProgressMark.SKIP.glyph
                    else -> ""
                }
                Text(
                    glyph,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun WeekList(
    history: ProgressHistory,
    periods: List<HabitPeriod>,
    heading: Int,
    onWeek: (LocalDate) -> Unit
) {
    ProgressCard {
        ProgressHeading(stringResource(heading), R.drawable.ic_cozy_calendar)
        if (periods.isEmpty()) Text(stringResource(R.string.progress_no_week))
        periods.forEach { period ->
            ProgressDivider()
            Column(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(role = Role.Button) {
                        onWeek(period.id.startDate)
                    }.padding(vertical = 4.dp)
            ) {
                if (progressCompact()) {
                    CardHeading(rangeLabel(period.id.startDate, period.endDate))
                    WeekStatus(history, period)
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f)) {
                            CardHeading(rangeLabel(period.id.startDate, period.endDate))
                        }
                        Box(Modifier.weight(WeekOutcomeColumnWeight)) {
                            WeekStatus(history, period)
                        }
                    }
                }
            }
        }
        if (heading == R.string.progress_weekly_results) {
            Text(
                stringResource(R.string.progress_neutral_excluded),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun WeekStatus(history: ProgressHistory, period: HabitPeriod) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.clearAndSetSemantics {}) { ProgressBadge(period.outcome.mark) }
        Column {
            Text(
                periodLabel(
                    period,
                    history.today,
                    history.entry.status == ProgressCycleStatus.PAUSED
                ),
                style = MaterialTheme.typography.titleSmall
            )
            if (period.activeDays > 0) {
                Text(
                    stringResource(
                        R.string.progress_weekly_counter,
                        period.completedDays,
                        period.effectiveTarget
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private const val WeekOutcomeColumnWeight = 1.45f
private const val WeeklyPreviewCount = 3
