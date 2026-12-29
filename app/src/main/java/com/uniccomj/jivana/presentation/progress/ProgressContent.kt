package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.HabitProgress
import com.uniccomj.jivana.domain.model.ProgressDayStatus
import com.uniccomj.jivana.domain.model.ProgressSelection
import com.uniccomj.jivana.domain.usecase.day
import com.uniccomj.jivana.domain.usecase.weeks

@Composable
internal fun ProgressContent(
    state: ProgressUiState,
    target: ProgressOpen,
    actions: ProgressActions
) {
    ProgressPage {
        ProgressReadMessages(state, actions.retry)
        val data = state.data ?: return@ProgressPage
        state.pendingSelection?.let {
            ProgressSelectionContext(data, it, actions.select)
            return@ProgressPage
        }
        val fixed = target.selection?.takeIf { it.cycleId != null }
        if (fixed != null && fixed != data.selected?.entry?.selection) {
            UnavailableProgress(actions.back)
        } else {
            if (data.selectionMissing && fixed == null) {
                ProgressAnnouncement(stringResource(R.string.progress_selection_missing))
            }
            ProgressBody(state, data, target, actions)
        }
    }
}

@Composable
private fun ProgressReadMessages(state: ProgressUiState, onRetry: () -> Unit) {
    if (state.readFailed) {
        ProgressCard {
            ProgressAnnouncement(stringResource(R.string.progress_failed))
            if (state.data != null && state.pendingSelection == null) {
                ProgressAnnouncement(stringResource(R.string.progress_stale))
            }
            SecondaryButton(stringResource(R.string.habit_retry), onRetry, Modifier.fillMaxWidth())
        }
    }
    when {
        state.saving -> ProgressAnnouncement(stringResource(R.string.progress_saving))

        state.reading && state.data == null -> ProgressAnnouncement(
            stringResource(R.string.progress_loading)
        )

        state.reading -> ProgressAnnouncement(stringResource(R.string.progress_refreshing))
    }
    state.actionMessage?.let { ProgressAnnouncement(stringResource(it)) }
}

@Composable
private fun ProgressBody(
    state: ProgressUiState,
    data: HabitProgress,
    target: ProgressOpen,
    actions: ProgressActions
) {
    val history = data.selected
    when (target.screen) {
        ProgressScreen.HISTORY, ProgressScreen.STATISTICS, ProgressScreen.CYCLE ->
            ProgressOverview(
                data,
                target.screen,
                actions.select,
                actions.open,
                actions.home,
                actions.summary,
                target.selection?.cycleId != null
            )

        ProgressScreen.ARCHIVE, ProgressScreen.GROUP ->
            ProgressArchive(data, target.selection?.habitId, actions.open, actions.summary)

        else -> {
            if (history == null) {
                UnavailableProgress(actions.back)
                return
            }
            when (target.screen) {
                ProgressScreen.POINTS -> PointsHistory(history, data.zone)

                ProgressScreen.DAY -> {
                    val day = target.date?.let(history::day)
                    if (day == null || day.status == ProgressDayStatus.OUTSIDE) {
                        UnavailableProgress(actions.back)
                    } else {
                        DayDetails(history, day, data.zone, state, actions.save)
                    }
                }

                ProgressScreen.WEEK -> {
                    val period = history.weeks().firstOrNull { it.id.startDate == target.date }
                    if (period == null) {
                        UnavailableProgress(actions.back)
                    } else {
                        WeekDetails(history, period, actions.open)
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun UnavailableProgress(onBack: () -> Unit) {
    ProgressCard {
        ProgressAnnouncement(stringResource(R.string.progress_selection_missing))
        SecondaryButton(stringResource(R.string.ds_back), onBack, Modifier.fillMaxWidth())
    }
}
