package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.HomeCozyCta
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.domain.model.CyclePointsEvent
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.ProgressDay
import com.uniccomj.jivana.domain.model.ProgressDayStatus
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.model.ProgressPointsRow
import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import com.uniccomj.jivana.domain.usecase.correctionRejection
import com.uniccomj.jivana.domain.usecase.withHistoricalBalances
import com.uniccomj.jivana.presentation.habitcorrection.HabitCorrectionDialog
import com.uniccomj.jivana.presentation.habitcorrection.HabitCorrectionEntry
import com.uniccomj.jivana.presentation.habitcorrection.correctionRejectionText
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.FormatStyle

@Composable
internal fun DayDetails(
    history: ProgressHistory,
    day: ProgressDay,
    zone: ZoneId,
    state: ProgressUiState,
    onSave: (LocalDate, Boolean) -> Unit
) {
    val related = history.points.withHistoricalBalances().filter {
        it.event.periodId ==
            day.period?.id
    }
        .filter { it.event.periodId != null }
    ProgressContext(history)
    ProgressCard {
        ProgressHeading(dateLabel(day.date, FormatStyle.LONG), R.drawable.ic_cozy_calendar)
        ProgressDivider()
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.clearAndSetSemantics {}) { ProgressBadge(day.status.mark) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(day.status.label),
                    style = MaterialTheme.typography.headlineSmall
                )
                day.period?.let { period ->
                    if (history.isWeekly) Text(rangeLabel(period.id.startDate, period.endDate))
                    Text(
                        stringResource(
                            if (history.isWeekly) {
                                R.string.progress_day_week_outcome
                            } else {
                                R.string.progress_day_outcome
                            },
                            stringResource(period.outcome.label)
                        )
                    )
                }
            }
        }
        val periodKey = day.period?.id?.startDate
        if (periodKey != null && periodKey in history.creditedPoints) {
            ProgressDivider()
            val label = if (history.isWeekly) {
                R.string.progress_points_weekly
            } else {
                R.string.progress_points
            }
            val delta = history.creditedPoints.getValue(periodKey)
            ProgressPointLayout(
                heading = { ProgressHeading(stringResource(label), R.drawable.ic_progress_star) },
                amount = {
                    ProgressValueChip(
                        stringResource(R.string.progress_points_value, signedPoints(delta)),
                        pointsTone(delta, reset = false)
                    )
                }
            )
        }
    }
    DayHistory(history, day, related, zone)
    DayCorrection(history, day, state, onSave)
}

@Composable
private fun DayHistory(
    history: ProgressHistory,
    day: ProgressDay,
    related: List<ProgressPointsRow>,
    zone: ZoneId
) {
    val completed = day.status == ProgressDayStatus.COMPLETED
    val skipChanges = history.skips.filter {
        it.skip.periodId == day.period?.id && (!history.isWeekly || it.date == day.date)
    }
    val hasDayEntry = when (day.status) {
        ProgressDayStatus.COMPLETED, ProgressDayStatus.SKIPPED, ProgressDayStatus.PAUSED -> true
        else -> false
    }
    if (!hasDayEntry && related.isEmpty() && skipChanges.isEmpty()) return
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_day_history),
            R.drawable.ic_progress_history
        )
        if (completed) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.clearAndSetSemantics {}) { ProgressBadge(ProgressMark.CHECK) }
                CardHeading(stringResource(R.string.progress_day_record))
            }
        }
        if (day.paused) {
            ProgressHeading(stringResource(R.string.progress_paused), R.drawable.ic_cozy_pause)
        }
        skipChanges.forEach {
            val label =
                stringResource(
                    if (it.enabled) {
                        R.string.progress_day_skipped
                    } else {
                        R.string.progress_skip_removed
                    }
                )
            Text(stringResource(R.string.progress_context, label, dateLabel(it.date)))
        }
        related.forEach { row ->
            ProgressDivider()
            PointsRow(history, row, zone)
        }
    }
}

@Composable
private fun DayCorrection(
    history: ProgressHistory,
    day: ProgressDay,
    state: ProgressUiState,
    onSave: (LocalDate, Boolean) -> Unit
) {
    val rejection = history.correctionRejection(day.date)
    val focus = remember { FocusRequester() }
    var showing by rememberSaveable { mutableStateOf(false) }
    if (rejection != null) {
        Text(
            stringResource(
                if (rejection ==
                    HabitCompletionRejection.FUTURE_DATE
                ) {
                    R.string.progress_correction_future
                } else {
                    correctionRejectionText(rejection)
                }
            )
        )
    } else {
        if (day.period?.settledOn != null) {
            Text(
                stringResource(R.string.progress_correction_settled),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        HomeCozyCta(
            stringResource(R.string.progress_correction),
            R.drawable.ic_cozy_edit,
            { showing = true },
            Modifier.fillMaxWidth().focusRequester(focus),
            enabled = state.canWrite
        )
    }
    if (showing) {
        HabitCorrectionDialog(
            history.habit.name,
            day.date,
            listOf(
                HabitCorrectionEntry(
                    day.date,
                    day.date in history.completedDates,
                    rejection,
                    day.period?.settledOn != null
                )
            ),
            enabled = state.canWrite,
            onDismiss = {
                showing = false
                if (rejection == null) focus.requestFocus()
            },
            onSave = { date, completed ->
                showing = false
                onSave(date, completed)
            },
            settledMessage = R.string.progress_correction_settled
        )
    }
}

@Composable
internal fun PointsHistory(history: ProgressHistory, zone: ZoneId) {
    ProgressContext(history)
    ProgressCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressPicture(
                R.drawable.ic_progress_star,
                Modifier.size(if (progressCompact()) 48.dp else 80.dp)
            )
            Column {
                CardHeading(stringResource(R.string.progress_points))
                ProgressNumber(
                    stringResource(R.string.progress_points_value, localizedPoints(history.balance))
                )
                Text(
                    stringResource(
                        if (history.entry.finalDate ==
                            null
                        ) {
                            R.string.progress_points_balance
                        } else {
                            R.string.progress_points_final
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_points_events),
            R.drawable.ic_progress_history
        )
        if (history.points.isEmpty()) Text(stringResource(R.string.progress_points_none))
        history.points.withHistoricalBalances().forEach { row ->
            ProgressDivider()
            PointsRow(history, row, zone)
        }
    }
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_points_reset),
            R.drawable.ic_progress_reset
        )
        Text(stringResource(R.string.progress_points_reset_info))
    }
}

@Composable
private fun PointsRow(history: ProgressHistory, row: ProgressPointsRow, zone: ZoneId) {
    val event = row.event
    val reset = event.operation == CyclePointsOperation.RESET
    val label = when (event.operation) {
        CyclePointsOperation.AWARD -> R.string.progress_points_award
        CyclePointsOperation.ADJUSTMENT -> R.string.progress_points_adjust
        CyclePointsOperation.RESET -> R.string.progress_points_reset
    }
    val shape = RoundedCornerShape(12.dp)
    val background = if (reset) {
        Modifier.clip(shape).background(
            Brush.verticalGradient(listOf(HomeVisualTokens.CreamTop, HomeVisualTokens.CreamBottom))
        )
    } else {
        Modifier
    }
    Column(
        Modifier.fillMaxWidth().then(background).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ProgressPointLayout(
            heading = {
                ProgressHeading(
                    stringResource(label),
                    if (reset) R.drawable.ic_progress_reset else R.drawable.ic_progress_star
                )
            },
            amount = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProgressValueChip(signedPoints(event.delta), pointsTone(event.delta, reset))
                    Text(
                        stringResource(
                            R.string.progress_points_after,
                            localizedPoints(row.balance)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.End
                    )
                }
            }
        )
        Text(
            stringResource(
                R.string.progress_points_entry_date,
                dateLabel(event.createdAt.atZone(zone).toLocalDate())
            ),
            style = MaterialTheme.typography.bodySmall
        )
        PointsSource(history, event)
    }
}

/** Full values remain visible: wide layouts align the balance at the trailing edge. */
@Composable
private fun ProgressPointLayout(heading: @Composable () -> Unit, amount: @Composable () -> Unit) {
    if (progressCompact()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            heading()
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { amount() }
        }
    } else {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) { heading() }
            Box(Modifier.widthIn(max = 132.dp), contentAlignment = Alignment.CenterEnd) {
                amount()
            }
        }
    }
}

private fun pointsTone(delta: Long, reset: Boolean) = when {
    reset || delta < 0 -> ProgressChipTone.WARNING
    delta > 0 -> ProgressChipTone.SUCCESS
    else -> ProgressChipTone.NEUTRAL
}

@Composable
private fun PointsSource(history: ProgressHistory, event: CyclePointsEvent) {
    event.periodId?.startDate?.let { start ->
        val end = history.periods.firstOrNull { it.id == event.periodId }?.endDate ?: start
        Text(
            stringResource(R.string.progress_points_period, rangeLabel(start, end)),
            style = MaterialTheme.typography.bodySmall
        )
    }
    if (event.operation == CyclePointsOperation.ADJUSTMENT) {
        event.sourceRevision?.let {
            Text(
                stringResource(R.string.progress_points_revision, it),
                style = MaterialTheme.typography.bodySmall
            )
        }
        event.sourceOutcome?.let {
            Text(stringResource(it.label), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun localizedPoints(value: Long) =
    NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(value)

@Composable
private fun signedPoints(value: Long): String =
    if (value > 0) "+${localizedPoints(value)}" else localizedPoints(value)
