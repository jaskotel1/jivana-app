package com.uniccomj.jivana.presentation.cyclecompletion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.domain.model.HabitCycleSummary
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.presentation.home.HabitSubtitle
import java.text.NumberFormat

@Composable
internal fun CycleSummaryMetrics(summary: HabitCycleSummary, schedule: HabitSchedule) {
    val weekly = schedule is HabitSchedule.WeeklyTarget
    val locale = LocalConfiguration.current.locales[0]
    val numbers = NumberFormat.getIntegerInstance(locale)
    val rate = summary.successRate?.let { NumberFormat.getPercentInstance(locale).format(it) }
    val assessable = summary.assessablePeriods
    val streak = summary.longestSuccessSeries
    MetricPair(
        first = {
            Metric(R.string.cycle_actual_completions, numbers.format(summary.completionDates.size))
        },
        second = {
            Metric(
                R.string.cycle_success_rate,
                rate,
                if (rate == null) {
                    stringResource(R.string.cycle_no_periods)
                } else {
                    pluralStringResource(
                        if (weekly) R.plurals.cycle_success_weeks else R.plurals.cycle_success_days,
                        assessable,
                        numbers.format(summary.fullSuccesses),
                        numbers.format(assessable)
                    )
                }
            )
        }
    )
    MetricPair(
        first = { Metric(R.string.cycle_final_points, numbers.format(summary.finalBalance)) },
        second = {
            Metric(
                R.string.cycle_longest_streak,
                numbers.format(streak),
                pluralStringResource(
                    if (weekly) R.plurals.cycle_weeks else R.plurals.cycle_days,
                    streak
                )
            )
        }
    )
    SettledPeriodMetrics(summary, weekly)
    if (weekly) PartialFinalWeek(summary)
}

@Composable
private fun SettledPeriodMetrics(summary: HabitCycleSummary, weekly: Boolean) {
    CozyCard(Modifier.testTag("cycle_settled_periods")) {
        CardHeading(stringResource(R.string.cycle_settled_periods))
        HabitSubtitle(
            stringResource(
                R.string.cycle_period_counts,
                summary.fullSuccesses,
                summary.conditionalSuccesses,
                summary.failedPeriods,
                summary.coveredBySkip
            )
        )
        HabitSubtitle(
            stringResource(
                R.string.cycle_allowances,
                summary.skips.used,
                summary.skips.limit,
                summary.pauseStarts.used,
                summary.pauseStarts.limit,
                summary.pausedDays
            )
        )
        val duration = if (weekly) R.plurals.cycle_duration_weeks else R.plurals.cycle_duration_days
        val ending = summary.consecutiveFailures
        val longest = summary.longestFailureSeries
        HabitSubtitle(
            stringResource(
                R.string.cycle_failure_streaks,
                pluralStringResource(duration, ending, ending),
                pluralStringResource(duration, longest, longest)
            )
        )
    }
}

@Composable
private fun MetricPair(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    if (compactCycleLayout()) {
        CozyCard { first() }
        CozyCard { second() }
    } else {
        CozyCard {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f)) { first() }
                Column(Modifier.weight(1f)) { second() }
            }
        }
    }
}

@Composable
private fun Metric(label: Int, value: String?, detail: String? = null) {
    Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
    value?.let {
        Text(
            it,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineSmall
        )
    }
    detail?.let { HabitSubtitle(it) }
}

@Composable
private fun PartialFinalWeek(summary: HabitCycleSummary) {
    val period = summary.periods.lastOrNull()?.takeIf {
        it.endDate == summary.lastActiveDate && it.activeDays in 1 until 7
    } ?: return
    val outcome = when (period.outcome) {
        HabitPeriodOutcome.FULL_SUCCESS -> R.string.cycle_full_success
        HabitPeriodOutcome.CONDITIONAL_SUCCESS -> R.string.cycle_conditional
        HabitPeriodOutcome.FAILURE -> R.string.cycle_failed
        else -> return
    }
    CycleInfoCard(stringResource(R.string.cycle_partial_week)) {
        HabitSubtitle(
            stringResource(
                R.string.cycle_partial_week_details,
                period.activeDays,
                period.effectiveTarget,
                period.completedDays,
                period.skipCount
            )
        )
        HabitSubtitle(
            stringResource(
                R.string.cycle_partial_week_outcome,
                stringResource(outcome),
                summary.lastPeriodPoints
            )
        )
    }
}

@Composable
internal fun CycleInfoCard(
    title: String,
    tone: CycleInfoTone = CycleInfoTone.Neutral,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val color = when (tone) {
        CycleInfoTone.Neutral -> colors.primaryContainer
        CycleInfoTone.Success -> colors.secondaryContainer
        CycleInfoTone.Warning -> colors.tertiaryContainer
    }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = color) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                Modifier.semantics {
                    heading()
                },
                style = MaterialTheme.typography.titleMedium
            )
            content()
        }
    }
}

internal enum class CycleInfoTone { Neutral, Success, Warning }

@Composable
internal fun compactCycleLayout(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp <= CompactWidthDp ||
        configuration.fontScale >= LargeFontScale
}

private const val CompactWidthDp = 360
private const val LargeFontScale = 1.4f
