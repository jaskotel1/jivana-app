package com.uniccomj.jivana.presentation.home

import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import android.icu.util.TimeZone
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import java.text.FieldPosition
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
internal fun HomeCycleProgress(cycle: HomeHabitCycle) {
    val progress = cycle.state.progress
    val days = progress.activeDays
    val remaining = cycle.remainingActiveDays
    val label = if (progress.status == HabitCycleStatus.PAUSED) {
        R.string.home_progress_paused
    } else {
        R.string.home_progress_day
    }
    CozyCard(homePolish = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_cozy_calendar),
                contentDescription = null,
                tint = Color.Unspecified
            )
            Text(
                stringResource(label, days, HabitCycleLengthDays),
                Modifier.weight(1f).testTag("habit_cycle_progress").semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        CozyCycleTrack(days)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HabitSubtitle(
                pluralStringResource(R.plurals.home_cycle_remaining, remaining, remaining)
            )
            Text(
                stringResource(R.string.home_points, cycle.finalBalance ?: cycle.balance),
                Modifier.testTag("habit_cycle_points"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun HomeWeeklyProgress(schedule: HabitSchedule.WeeklyTarget, period: HabitPeriod) {
    HabitSubtitle(
        stringResource(
            R.string.home_schedule_date,
            stringResource(R.string.home_weekly),
            homeWeekRange(period)
        )
    )
    val target = stringResource(
        R.string.home_week_target,
        schedule.completionsPerWeek,
        period.effectiveTarget
    )
    val goal = if (period.activeDays < DaysInWeek) {
        stringResource(R.string.home_week_partial_target, target, period.activeDays)
    } else {
        target
    }
    HabitSubtitle(goal)
    WeeklySegments(period)
    WeeklyOutcome(period)
}

@Composable
private fun WeeklyOutcome(period: HabitPeriod) {
    val status = when {
        period.settledOn != null -> periodOutcomeResource(period.outcome)

        period.completedDays >= period.effectiveTarget && period.effectiveTarget > 0 ->
            R.string.home_week_target_reached

        period.skipCount > 0 && period.completedDays >= period.requiredAfterSkip ->
            R.string.home_week_skip_reached

        else -> R.string.habit_period_pending
    }
    val counts = if (period.skipCount > 0) {
        stringResource(
            R.string.home_week_counts,
            period.completedDays,
            period.skipCount,
            period.requiredAfterSkip
        )
    } else {
        stringResource(R.string.home_week_completions, period.completedDays, period.effectiveTarget)
    }
    val tag = Modifier.testTag("habit_period_outcome")
    val style = MaterialTheme.typography.bodyMedium
    val color = if (period.completedDays > 0) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    if (status == R.string.habit_period_pending && period.skipCount == 0) {
        Text(
            stringResource(R.string.home_open_week_counts, counts),
            tag,
            style = style,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    } else {
        HabitSubtitle(counts)
        Text(
            stringResource(status),
            tag,
            style = style,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun WeeklySegments(period: HabitPeriod) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        if (period.effectiveTarget > 0) {
            Row(
                Modifier.widthIn(max = 242.dp).fillMaxWidth().clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(period.effectiveTarget) { segment ->
                    val performed = segment < period.completedDays
                    val skipped = !performed && segment >= period.effectiveTarget - period.skipCount
                    val brush = when {
                        performed -> progressBrush()

                        skipped -> Brush.verticalGradient(
                            listOf(HomeVisualTokens.CreamTop, HomeVisualTokens.CreamBottom)
                        )

                        else -> trackBrush()
                    }
                    Box(
                        Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp))
                            .background(brush).drawBehind {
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
    }
}

@Composable
internal fun homeDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = DateFormat.getBestDateTimePattern(locale, "MMMMd")
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}

@Composable
private fun homeWeekRange(period: HabitPeriod): String {
    val locale = LocalConfiguration.current.locales[0]
    val start = period.id.startDate
    val end = period.endDate
    val skeleton = if (start.year == end.year) "MMMMd" else "yMMMd"
    val formatter = DateIntervalFormat.getInstance(skeleton, locale)
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    val range = DateInterval(
        start.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        end.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    )
    return formatter.format(range, StringBuffer(), FieldPosition(0)).toString()
}

@Composable
private fun CozyCycleTrack(days: Int) {
    val progress = (days.toFloat() / HabitCycleLengthDays).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(4.dp)
    Box(
        Modifier.fillMaxWidth().height(8.dp).clip(shape).background(trackBrush())
            .clearAndSetSemantics {
                progressBarRangeInfo =
                    ProgressBarRangeInfo(days.toFloat(), 0f..HabitCycleLengthDays.toFloat())
            }
    ) {
        if (progress > 0f) {
            Box(
                Modifier.fillMaxWidth(progress).fillMaxHeight().clip(shape)
                    .background(progressBrush())
            )
        }
    }
}

private fun trackBrush() =
    Brush.verticalGradient(listOf(HomeVisualTokens.TrackTop, HomeVisualTokens.TrackBottom))

private fun progressBrush() =
    Brush.verticalGradient(listOf(HomeVisualTokens.ProgressTop, HomeVisualTokens.ProgressBottom))

private const val DaysInWeek = 7
