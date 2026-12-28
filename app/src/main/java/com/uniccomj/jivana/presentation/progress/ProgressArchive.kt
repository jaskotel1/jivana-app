package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitProgress
import com.uniccomj.jivana.domain.model.ProgressCycle
import com.uniccomj.jivana.domain.model.ProgressHabit
import com.uniccomj.jivana.domain.model.ProgressSelection

@Composable
internal fun ProgressArchive(
    data: HabitProgress,
    groupedHabit: String?,
    onOpen: (ProgressOpen) -> Unit,
    onSummary: (String) -> Unit
) {
    var savedFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val habits = data.habits.filter {
        it.cycles.any { cycle -> cycle.finalDate != null } ||
            it.habit.archivedAt != null
    }
    val filter = savedFilter?.takeIf { id -> habits.any { it.habit.id == id } }
    val all = stringResource(R.string.progress_all_habits)
    val selectedGroup = habits.firstOrNull { it.habit.id == groupedHabit }
    if (groupedHabit != null) {
        if (selectedGroup == null) {
            ProgressAnnouncement(stringResource(R.string.progress_selection_missing))
        } else {
            ArchiveGroup(selectedGroup, onOpen, onSummary)
        }
        return
    }
    ProgressSelector(
        habits.firstOrNull { it.habit.id == filter }?.habit?.name ?: all,
        filter,
        listOf(ProgressChoice<String?>(null, all)) + habits.map {
            ProgressChoice<String?>(it.habit.id, it.habit.name)
        },
        { savedFilter = it },
        R.drawable.ic_progress_filter,
        stringResource(R.string.progress_habit)
    )
    val matches = habits.filter { filter == null || it.habit.id == filter }
    val completed = matches.flatMap { group ->
        group.cycles.filter { it.finalDate != null }.map { group to it }
    }.sortedByDescending { it.second.finalDate }
    ProgressCard {
        ProgressHeading(stringResource(R.string.cycle_history_list), R.drawable.ic_cozy_calendar)
        if (completed.isEmpty()) ProgressAnnouncement(stringResource(R.string.progress_no_archive))
        completed.forEach { (group, cycle) ->
            ProgressDivider()
            ArchiveCycleRow(group, cycle, onOpen, onSummary)
        }
    }
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_archived_habits),
            R.drawable.ic_progress_folder
        )
        val archived = matches.filter { it.habit.archivedAt != null }
        if (archived.isEmpty()) ProgressAnnouncement(stringResource(R.string.progress_no_archive))
        archived.forEach { group ->
            ProgressLink(group.habit.name, R.drawable.ic_progress_folder) {
                onOpen(ProgressOpen(ProgressScreen.GROUP, ProgressSelection(group.habit.id)))
            }
        }
    }
    ProgressCard {
        ProgressHeading(stringResource(R.string.progress_read_only), R.drawable.ic_progress_lock)
    }
}

@Composable
private fun ArchiveGroup(
    group: ProgressHabit,
    onOpen: (ProgressOpen) -> Unit,
    onSummary: (String) -> Unit
) {
    ProgressCard {
        ProgressHeading(group.habit.name, R.drawable.ic_progress_folder)
        if (group.cycles.isEmpty()) {
            ProgressAnnouncement(
                stringResource(R.string.progress_no_archive)
            )
        }
        group.cycles.forEach { cycle ->
            ProgressDivider()
            ArchiveCycleRow(group, cycle, onOpen, onSummary)
        }
    }
}

@Composable
private fun ArchiveCycleRow(
    group: ProgressHabit,
    cycle: ProgressCycle,
    onOpen: (ProgressOpen) -> Unit,
    onSummary: (String) -> Unit
) {
    Column {
        CardHeading(group.habit.name)
        TextLine(cycle.title())
        if (group.habit.archivedAt != null) TextLine(stringResource(R.string.progress_archived))
        cycle.endDate?.let { TextLine(rangeLabel(cycle.cycle.startDate, it)) }
        val count = cycle.completionCount
        if (count != null) {
            TextLine(
                stringResource(
                    R.string.progress_active_days,
                    HabitCycleLengthDays,
                    HabitCycleLengthDays
                )
            )
            TextLine(pluralStringResource(R.plurals.progress_executions, count, count))
            SecondaryButton(
                stringResource(R.string.cycle_view_summary),
                { onSummary(cycle.cycle.id) },
                Modifier.fillMaxWidth().testTag("cycle_history_${cycle.cycle.id}")
            )
        } else {
            TextLine(
                stringResource(
                    R.string.progress_active_days,
                    cycle.cycle.calendar.activeDates.size,
                    HabitCycleLengthDays
                )
            )
        }
        SecondaryButton(
            stringResource(R.string.progress_browse_cycle),
            { onOpen(ProgressOpen(ProgressScreen.CYCLE, cycle.selection)) },
            Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TextLine(label: String) {
    androidx.compose.material3.Text(
        label,
        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
    )
}
