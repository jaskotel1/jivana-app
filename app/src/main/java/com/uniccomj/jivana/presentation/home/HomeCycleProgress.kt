package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import com.uniccomj.jivana.presentation.habitcorrection.dateFormatter

@Composable
internal fun HomeCycleProgress(cycle: HomeHabitCycle) {
    val progress = cycle.state.progress
    val days = progress.activeDays
    val remaining = cycle.remainingActiveDays
    val label = if (progress.status == HabitCycleStatus.PAUSED) {
        R.string.habit_cycle_paused
    } else {
        R.string.habit_cycle_day
    }
    CozyCard {
        CardHeading(
            stringResource(label, days, HabitCycleLengthDays),
            Modifier.testTag("habit_cycle_progress")
        )
        LinearProgressIndicator(
            progress = { days.toFloat() / HabitCycleLengthDays },
            modifier = Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {
                progressBarRangeInfo =
                    ProgressBarRangeInfo(days.toFloat(), 0f..HabitCycleLengthDays.toFloat())
            },
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.primaryContainer
        )
        Text(pluralStringResource(R.plurals.home_cycle_remaining, remaining, remaining))
        Text(
            stringResource(R.string.home_points, cycle.finalBalance ?: cycle.balance),
            Modifier.testTag("habit_cycle_points"),
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
internal fun HomeWeeklyProgress(schedule: HabitSchedule.WeeklyTarget, period: HabitPeriod) {
    val formatter = dateFormatter()
    Text(
        stringResource(
            R.string.home_week_range,
            period.id.startDate.format(formatter),
            period.endDate.format(formatter)
        )
    )
    Text(
        stringResource(
            R.string.home_week_stats,
            schedule.completionsPerWeek,
            period.effectiveTarget,
            period.activeDays
        )
    )
    WeeklySegments(period)
    if (period.settledOn == null) {
        val status = when {
            period.completedDays >= period.effectiveTarget && period.effectiveTarget > 0 ->
                R.string.home_week_target_reached

            period.skipCount > 0 && period.completedDays >= period.requiredAfterSkip ->
                R.string.home_week_skip_reached

            else -> R.string.habit_period_pending
        }
        Text(stringResource(status), Modifier.testTag("habit_period_outcome"))
    } else {
        Text(
            stringResource(periodOutcomeResource(period.outcome)),
            Modifier.testTag("habit_period_outcome")
        )
    }
}

@Composable
private fun WeeklySegments(period: HabitPeriod) {
    val colors = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Column(Modifier.semantics(mergeDescendants = true) {}) {
        if (period.effectiveTarget > 0) {
            Row(
                Modifier.fillMaxWidth().clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(period.effectiveTarget) { segment ->
                    val performed = segment < period.completedDays
                    val skipped = !performed && segment >= period.effectiveTarget - period.skipCount
                    val color = when {
                        performed -> colors.secondary
                        skipped -> colors.tertiaryContainer
                        else -> colors.primaryContainer
                    }
                    Box(
                        Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp))
                            .background(color).drawBehind {
                                if (skipped) {
                                    for (left in 0..size.width.toInt() step 8.dp.roundToPx()) {
                                        val start = left.toFloat()
                                        drawLine(
                                            colors.onTertiaryContainer,
                                            Offset(start, size.height),
                                            Offset(start + size.height, 0f),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                                }
                            }
                    )
                }
            }
        }
        Text(
            stringResource(
                R.string.home_week_counts,
                period.completedDays,
                period.skipCount,
                period.requiredAfterSkip
            )
        )
    }
}
