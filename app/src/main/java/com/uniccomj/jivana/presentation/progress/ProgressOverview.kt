package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.HomeCozyCta
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitProgress
import com.uniccomj.jivana.domain.model.ProgressCycle
import com.uniccomj.jivana.domain.model.ProgressCycleStatus
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.model.ProgressSelection
import com.uniccomj.jivana.domain.usecase.CalculateProgressStatisticsUseCase
import com.uniccomj.jivana.domain.usecase.ProgressStatistics
import java.time.LocalDate

internal enum class ProgressScreen { HISTORY, STATISTICS, POINTS, ARCHIVE, DAY, WEEK, CYCLE, GROUP }

internal data class ProgressOpen(
    val screen: ProgressScreen,
    val selection: ProgressSelection? = null,
    val date: LocalDate? = null
)

internal data class ProgressActions(
    val select: (ProgressSelection) -> Unit,
    val open: (ProgressOpen) -> Unit,
    val home: () -> Unit,
    val back: () -> Unit,
    val summary: (String) -> Unit,
    val retry: () -> Unit,
    val save: (LocalDate, Boolean) -> Unit
)

@Composable
internal fun ProgressOverview(
    data: HabitProgress,
    screen: ProgressScreen,
    onSelect: (ProgressSelection) -> Unit,
    onOpen: (ProgressOpen) -> Unit,
    onHome: () -> Unit,
    onSummary: (String) -> Unit,
    contextOnly: Boolean
) {
    val history = data.selected
    if (history == null) {
        EmptyProgress(data, onHome) { onOpen(ProgressOpen(ProgressScreen.ARCHIVE)) }
        return
    }
    val historical = screen == ProgressScreen.CYCLE
    if (!contextOnly) {
        ProgressSelectionContext(data, history.entry.selection, onSelect)
    } else {
        ProgressContext(history)
    }
    key(history.cycle.id) {
        if (screen == ProgressScreen.STATISTICS) {
            ProgressStatisticsCards(history, data.capacity)
        } else {
            CycleOverview(history, onOpen, onSummary, historical)
        }
    }
}

@Composable
internal fun ProgressContext(history: ProgressHistory) {
    Text(
        stringResource(
            R.string.progress_context,
            history.habit.name,
            stringResource(R.string.progress_cycle, history.entry.number)
        ),
        Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center
    )
}

@Composable
internal fun ProgressSelectionContext(
    data: HabitProgress,
    selection: ProgressSelection,
    onSelect: (ProgressSelection) -> Unit
) {
    val choices = data.habits.filter { it.cycles.isNotEmpty() }
    val habit = choices.firstOrNull { it.habit.id == selection.habitId } ?: return
    val entry =
        habit.cycles.firstOrNull { it.cycle.id == selection.cycleId } ?: habit.cycles.first()
    ProgressSelector(
        habit.habit.name,
        habit.habit.id,
        choices.map { ProgressChoice(it.habit.id, it.habit.name) },
        { onSelect(ProgressSelection(habitId = it)) },
        entry.cycle.schedule.progressIllustration
    )
    CycleSelector(entry, habit.cycles, onSelect)
}

@Composable
private fun CycleSelector(
    entry: ProgressCycle,
    cycles: List<ProgressCycle>,
    onSelect: (ProgressSelection) -> Unit
) {
    ProgressSelector(
        entry.title(),
        entry.cycle.id,
        cycles.map {
            ProgressChoice(
                it.cycle.id,
                it.title(),
                it.endDate?.let { end -> rangeLabel(it.cycle.startDate, end) }
                    ?: stringResource(R.string.progress_starts, dateLabel(it.cycle.startDate))
            )
        },
        { onSelect(ProgressSelection(entry.cycle.habitId, it)) }
    )
}

@Composable
private fun EmptyProgress(data: HabitProgress, onHome: () -> Unit, onArchive: () -> Unit) {
    Box(Modifier.padding(top = 24.dp)) {
        ProgressCard {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EmptyProgressCalendar()
                val hasHistory = data.habits.any {
                    it.cycles.isNotEmpty() ||
                        it.habit.archivedAt != null
                }
                Text(
                    stringResource(
                        when {
                            hasHistory -> R.string.progress_archive
                            data.habits.isNotEmpty() -> R.string.progress_no_cycle
                            else -> R.string.progress_no_history
                        }
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(
                        if (hasHistory) {
                            R.string.progress_archived_only
                        } else {
                            R.string.progress_no_history_detail
                        }
                    ),
                    textAlign = TextAlign.Center
                )
                HomeCozyCta(
                    stringResource(
                        if (hasHistory) R.string.progress_archive else R.string.progress_home
                    ),
                    null,
                    if (hasHistory) onArchive else onHome,
                    Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CycleOverview(
    history: ProgressHistory,
    onOpen: (ProgressOpen) -> Unit,
    onSummary: (String) -> Unit,
    historical: Boolean
) {
    val open: (ProgressScreen, LocalDate?) -> Unit = { screen, date ->
        onOpen(ProgressOpen(screen, history.entry.selection, date))
    }
    CycleProgressCard(history)
    if (history.entry.finalDate != null) {
        ProgressLink(stringResource(R.string.progress_view_summary), R.drawable.ic_cozy_calendar) {
            onSummary(history.cycle.id)
        }
    }
    if (history.isWeekly) {
        WeeklyOverview(history) { open(ProgressScreen.WEEK, it) }
    }
    ProgressCalendar(history) { open(ProgressScreen.DAY, it) }
    ProgressLink(stringResource(R.string.progress_points_history), R.drawable.ic_progress_star) {
        open(ProgressScreen.POINTS, null)
    }
    ProgressLink(stringResource(R.string.progress_stats), R.drawable.ic_nav_progress_filled) {
        onOpen(
            ProgressOpen(
                ProgressScreen.STATISTICS,
                history.entry.selection.takeIf {
                    historical
                }
            )
        )
    }
    if (!historical) {
        ProgressLink(stringResource(R.string.progress_archive), R.drawable.ic_progress_folder) {
            onOpen(ProgressOpen(ProgressScreen.ARCHIVE))
        }
    }
}

@Composable
private fun CycleProgressCard(history: ProgressHistory) {
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_cycle_progress),
            R.drawable.ic_nav_progress_filled
        )
        ProgressRatio(
            stringResource(R.string.progress_ratio, history.activeDays, HabitCycleLengthDays),
            stringResource(R.string.progress_active_days_caption)
        )
        ProgressMeter(history.activeDays.toFloat() / HabitCycleLengthDays)
        val lifecycle = when (history.entry.status) {
            ProgressCycleStatus.PAUSED -> history.cycle.pauses.lastOrNull()?.let {
                stringResource(R.string.progress_paused_since, dateLabel(it.startDate))
            }

            ProgressCycleStatus.SCHEDULED ->
                stringResource(R.string.progress_starts, dateLabel(history.cycle.startDate))

            ProgressCycleStatus.FINALIZING -> stringResource(R.string.progress_finalizing)

            ProgressCycleStatus.ARCHIVED -> stringResource(R.string.progress_read_only)

            else -> null
        }
        lifecycle?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        ProgressDivider()
        val count = history.completedDates.size
        val completionCaption = if (progressCompact()) {
            stringResource(R.string.progress_execution_compact_caption)
        } else {
            pluralStringResource(R.plurals.progress_execution_caption, count)
        }
        ProgressMetricColumns(
            first = {
                ProgressMetric(
                    stringResource(R.string.progress_metric_number, count),
                    completionCaption
                ) {
                    Box(
                        Modifier.size(36.dp).clearAndSetSemantics {},
                        contentAlignment = Alignment.Center
                    ) {
                        ProgressBadge(ProgressMark.CHECK)
                    }
                }
            },
            second = {
                ProgressMetric(
                    stringResource(R.string.progress_metric_number, history.balance),
                    stringResource(R.string.progress_points)
                ) {
                    ProgressIllustration(R.drawable.ic_progress_star, Modifier.size(36.dp))
                }
            }
        )
    }
}

@Composable
private fun ProgressStatisticsCards(history: ProgressHistory, capacity: HabitCapacity) {
    val stats = CalculateProgressStatisticsUseCase()(history.periods)
    SuccessRateCard(history, stats)
    ProgressCard {
        ProgressHeading(stringResource(R.string.progress_streak), R.drawable.ic_progress_sprout)
        if (stats.assessed == 0) {
            Text(stringResource(R.string.progress_no_assessed))
        } else {
            val unit = if (history.isWeekly) {
                R.plurals.progress_streak_weeks
            } else {
                R.plurals.progress_streak_days
            }
            ProgressPair(
                first = {
                    StreakMetric(
                        pluralStringResource(unit, stats.current, stats.current),
                        if (history.entry.endDate?.let { history.today > it } == true ||
                            history.entry.status == ProgressCycleStatus.ARCHIVED
                        ) {
                            R.string.progress_streak_final
                        } else {
                            R.string.progress_streak_current
                        },
                        R.drawable.ic_habit_check
                    )
                },
                second = {
                    StreakMetric(
                        pluralStringResource(unit, stats.longest, stats.longest),
                        R.string.progress_streak_best,
                        R.drawable.ic_progress_crown
                    )
                }
            )
            ProgressDivider()
            Text(
                stringResource(R.string.progress_streak_info),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
    CapacityCard(capacity)
}

@Composable
private fun SuccessRateCard(history: ProgressHistory, stats: ProgressStatistics) {
    val ratio = stats.percentage
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_success_rate),
            R.drawable.ic_nav_progress_filled
        )
        if (ratio == null) {
            Text(stringResource(R.string.progress_no_assessed))
        } else {
            val fraction = stats.full.toFloat() / stats.assessed
            ProgressNumber(percentLabel(fraction))
            ProgressMeter(fraction)
            ProgressDivider()
            Text(
                stringResource(
                    if (history.isWeekly) {
                        R.string.progress_assessed_weekly
                    } else {
                        R.string.progress_assessed_daily
                    },
                    stats.full,
                    stats.assessed
                ),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                stringResource(R.string.progress_neutral_excluded),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun StreakMetric(value: String, description: Int, icon: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (icon == R.drawable.ic_habit_check) {
            ProgressMetric(value, stringResource(description)) {
                Box(Modifier.clearAndSetSemantics {}) { ProgressBadge(ProgressMark.CHECK) }
            }
        } else {
            ProgressMetric(value, stringResource(description)) {
                ProgressIllustration(icon, Modifier.size(36.dp))
            }
        }
    }
}

@Composable
private fun CapacityCard(capacity: HabitCapacity) {
    ProgressCard {
        ProgressHeading(stringResource(R.string.progress_capacity), R.drawable.ic_progress_lock)
        CardHeading(
            pluralStringResource(
                R.plurals.progress_slots,
                capacity.grantedSlots,
                capacity.grantedSlots
            )
        )
        ProgressPair(
            first = { Text(stringResource(R.string.progress_occupied, capacity.occupiedSlots)) },
            second = { Text(stringResource(R.string.progress_free, capacity.freeSlots)) }
        )
        ProgressDivider()
        val threshold = capacity.nextThreshold
        if (threshold == null) {
            Text(stringResource(R.string.progress_all_slots))
        } else {
            val total = capacity.qualifyingDays + threshold.remainingDays
            ProgressRatio(
                stringResource(R.string.progress_ratio, capacity.qualifyingDays, total),
                stringResource(R.string.progress_profile_days_caption)
            )
            ProgressMeter(capacity.qualifyingDays.toFloat() / total)
            Text(stringResource(R.string.progress_profile_remainder, threshold.remainingDays))
        }
        Text(stringResource(R.string.progress_profile), style = MaterialTheme.typography.labelLarge)
    }
}
