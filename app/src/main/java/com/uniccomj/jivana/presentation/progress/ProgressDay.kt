package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.HomeCozyCta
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
            DayPoints(label, history.creditedPoints.getValue(periodKey))
        }
    }
    DayHistory(history, day, related, zone)
    DayCorrection(history, day, state, onSave)
}

@Composable
private fun DayPoints(label: Int, points: Long) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProgressHeading(stringResource(label), R.drawable.ic_progress_star, Modifier.weight(1f))
        PointsPill(stringResource(R.string.progress_points_value, signedPoints(points)), points)
    }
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
