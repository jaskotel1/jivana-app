package com.uniccomj.jivana.presentation.progress

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.ProgressCycle
import com.uniccomj.jivana.domain.model.ProgressCycleStatus
import com.uniccomj.jivana.domain.model.ProgressDayStatus
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun progressCompact(): Boolean =
    LocalConfiguration.current.screenWidthDp < StackedWidthDp ||
        LocalDensity.current.fontScale >= StackedFontScale

@Composable
internal fun ProgressPair(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    if (progressCompact()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            first()
            ProgressDivider()
            second()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProgressPairItem(first)
            ProgressPairItem(second)
        }
    }
}

@Composable
private fun RowScope.ProgressPairItem(content: @Composable () -> Unit) {
    Box(Modifier.weight(1f)) { content() }
}

internal enum class ProgressMark(val glyph: String) {
    CHECK("✓"),
    CONDITIONAL("»✓"),
    FAILURE("−"),
    SKIP("»"),
    PAUSE("Ⅱ"),
    CLOCK("◷"),
    EMPTY("○"),
    OUTSIDE("×")
}

@Composable
internal fun ProgressBadge(mark: ProgressMark, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (top, bottom, ink) = when (mark) {
        ProgressMark.CHECK -> Triple(
            ProgressColors.greenLight,
            ProgressColors.greenDeep,
            ProgressColors.greenInk
        )

        ProgressMark.CONDITIONAL -> Triple(
            colors.surfaceContainerLowest,
            ProgressColors.greenLight,
            ProgressColors.greenInk
        )

        ProgressMark.FAILURE -> Triple(
            ProgressColors.amberLight,
            ProgressColors.amberDeep,
            ProgressColors.amberInk
        )

        else -> Triple(
            HomeVisualTokens.LavenderTop,
            HomeVisualTokens.LavenderBottom,
            colors.primary
        )
    }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.heightIn(
            min = 28.dp
        ).clip(shape).background(Brush.verticalGradient(listOf(top, bottom)))
            .then(
                if (mark ==
                    ProgressMark.CONDITIONAL
                ) {
                    Modifier.border(1.dp, ink, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(mark.glyph, color = ink, fontWeight = FontWeight.Bold)
    }
}

internal val ProgressDayStatus.mark
    get() = when (this) {
        ProgressDayStatus.COMPLETED -> ProgressMark.CHECK

        ProgressDayStatus.FAILURE -> ProgressMark.FAILURE

        ProgressDayStatus.SKIPPED -> ProgressMark.SKIP

        ProgressDayStatus.PAUSED -> ProgressMark.PAUSE

        ProgressDayStatus.PENDING, ProgressDayStatus.SCHEDULED,
        ProgressDayStatus.WAITING_TO_RESUME -> ProgressMark.CLOCK

        ProgressDayStatus.NO_ENTRY, ProgressDayStatus.NO_OBLIGATION -> ProgressMark.EMPTY

        ProgressDayStatus.OUTSIDE -> ProgressMark.OUTSIDE
    }

internal val ProgressDayStatus.label
    get() = when (this) {
        ProgressDayStatus.COMPLETED -> R.string.progress_day_completed
        ProgressDayStatus.FAILURE -> R.string.progress_failure
        ProgressDayStatus.SKIPPED -> R.string.progress_day_skipped
        ProgressDayStatus.PAUSED -> R.string.progress_paused
        ProgressDayStatus.PENDING -> R.string.progress_pending
        ProgressDayStatus.SCHEDULED -> R.string.progress_scheduled
        ProgressDayStatus.WAITING_TO_RESUME -> R.string.progress_weekly_await_resume
        ProgressDayStatus.NO_ENTRY -> R.string.progress_day_no_entry
        ProgressDayStatus.NO_OBLIGATION -> R.string.progress_no_obligation
        ProgressDayStatus.OUTSIDE -> R.string.progress_day_outside
    }

internal val HabitPeriodOutcome.mark
    get() = when (this) {
        HabitPeriodOutcome.FULL_SUCCESS -> ProgressMark.CHECK
        HabitPeriodOutcome.CONDITIONAL_SUCCESS -> ProgressMark.CONDITIONAL
        HabitPeriodOutcome.FAILURE -> ProgressMark.FAILURE
        HabitPeriodOutcome.PENDING -> ProgressMark.CLOCK
        HabitPeriodOutcome.NOT_APPLICABLE -> ProgressMark.PAUSE
    }

internal val HabitPeriodOutcome.label
    get() = when (this) {
        HabitPeriodOutcome.FULL_SUCCESS -> R.string.progress_full
        HabitPeriodOutcome.CONDITIONAL_SUCCESS -> R.string.progress_conditional
        HabitPeriodOutcome.FAILURE -> R.string.progress_failure
        HabitPeriodOutcome.PENDING -> R.string.progress_pending
        HabitPeriodOutcome.NOT_APPLICABLE -> R.string.progress_neutral_pause
    }

@Composable
internal fun ProgressCycle.title(): String = stringResource(
    R.string.progress_cycle_status,
    stringResource(R.string.progress_cycle, number),
    stringResource(
        when (status) {
            ProgressCycleStatus.SCHEDULED -> R.string.progress_scheduled
            ProgressCycleStatus.ACTIVE -> R.string.progress_active
            ProgressCycleStatus.PAUSED -> R.string.progress_paused
            ProgressCycleStatus.FINALIZING -> R.string.progress_finalizing
            ProgressCycleStatus.FINALIZED -> R.string.progress_finalized
            ProgressCycleStatus.ARCHIVED -> R.string.progress_archived
        }
    )
)

@Composable
internal fun dateLabel(date: LocalDate, style: FormatStyle = FormatStyle.MEDIUM): String =
    date.format(
        DateTimeFormatter.ofLocalizedDate(style).withLocale(LocalConfiguration.current.locales[0])
    )

@Composable
internal fun monthLabel(month: YearMonth): String {
    val locale = LocalConfiguration.current.locales[0]
    return month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { it.titlecase(locale) }
}

@Composable
internal fun rangeLabel(start: LocalDate, end: LocalDate): String = if (start == end) {
    dateLabel(start)
} else {
    stringResource(R.string.cycle_history_range, dateLabel(start), dateLabel(end))
}

@Composable
internal fun periodLabel(period: HabitPeriod, today: LocalDate, paused: Boolean): String =
    stringResource(
        when {
            period.outcome == HabitPeriodOutcome.CONDITIONAL_SUCCESS && period.completedDays == 0 ->
                R.string.progress_covered

            period.outcome == HabitPeriodOutcome.PENDING && period.endDate < today && paused ->
                R.string.progress_weekly_await_resume

            else -> period.outcome.label
        }
    )

@Composable
internal fun percentLabel(fraction: Float): String =
    NumberFormat.getPercentInstance(LocalConfiguration.current.locales[0]).format(fraction)

private const val StackedWidthDp = 360
private const val StackedFontScale = 1.4f
