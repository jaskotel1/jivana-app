package com.uniccomj.jivana.presentation.cyclecompletion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import com.uniccomj.jivana.presentation.habitcreate.HabitDatePicker
import com.uniccomj.jivana.presentation.home.HabitSubtitle
import com.uniccomj.jivana.presentation.home.homeDate
import java.time.LocalDate

@Composable
internal fun NextCycleStep(
    result: HabitCycleResult,
    state: CycleCompletionUiState,
    model: CycleCompletionViewModel
) {
    val selected = checkNotNull(state.nextDate)
    val earliest = checkNotNull(result.earliestStart)
    NextCycleContent {
        CycleHabitHeading(result.habit.name)
        CycleInfoCard(
            stringResource(R.string.cycle_next_schedule, scheduleLabel(result.habit.schedule))
        ) {
            HabitSubtitle(stringResource(R.string.cycle_next_balance))
        }
        NextCycleDateControls(selected, earliest, state.saving, model)
        CycleActionError(state.error, model::refresh)
        PrimaryButton(
            stringResource(if (state.saving) R.string.home_saving else R.string.cycle_start_next),
            model::continueCycle,
            Modifier.fillMaxWidth().testTag("cycle_start_next"),
            busy = state.saving
        )
        SecondaryButton(
            stringResource(R.string.habit_cancel),
            model::closeContinuation,
            Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun NextCycleDateControls(
    selected: LocalDate,
    earliest: LocalDate,
    saving: Boolean,
    model: CycleCompletionViewModel
) {
    var pickerOpen by remember { mutableStateOf(false) }
    CardHeading(stringResource(R.string.habit_start_date))
    val defaultLabel = if (earliest == model.today) {
        R.string.cycle_start_today
    } else {
        R.string.cycle_earliest
    }
    val laterSelected = selected > earliest
    val laterLabel = if (laterSelected) {
        stringResource(R.string.cycle_start_later_selected, homeDate(selected))
    } else {
        stringResource(R.string.cycle_start_later)
    }
    Column(
        Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium)
    ) {
        CycleChoice(
            label = stringResource(defaultLabel, homeDate(earliest)),
            selected = selected == earliest,
            enabled = !saving,
            onClick = { model.selectDate(earliest) },
            modifier = Modifier.fillMaxWidth().testTag("cycle_start_today")
        )
        CycleChoice(
            label = laterLabel,
            selected = laterSelected,
            enabled = !saving,
            onClick = { pickerOpen = true },
            modifier = Modifier.fillMaxWidth().testTag("cycle_start_later")
        )
    }
    HabitSubtitle(stringResource(R.string.cycle_start_preview, homeDate(selected)))
    HabitSubtitle(stringResource(R.string.cycle_start_gap))
    if (pickerOpen) {
        HabitDatePicker(
            selectedDate = selected.takeIf { it > earliest },
            today = earliest.plusDays(1),
            onDismiss = { pickerOpen = false },
            onConfirm = {
                pickerOpen = false
                model.selectDate(it)
            }
        )
    }
}

@Composable
internal fun NextCycleSaved(
    result: HabitCycleResult,
    capacity: HabitCapacity?,
    addedHabitName: String?,
    onAddHabit: () -> Unit,
    onGrantsPresented: (Set<HabitSlotGrantId>) -> Unit,
    onOpenHabit: (String) -> Unit
) {
    val successor = checkNotNull(result.successor)
    NextCycleContent {
        CycleHabitHeading(result.habit.name)
        CycleInfoCard(stringResource(R.string.cycle_successor_saved), CycleInfoTone.Success) {
            HabitSubtitle(
                stringResource(R.string.cycle_start_preview, homeDate(successor.startDate))
            )
        }
        CycleCapacity(capacity, onGrantsPresented)
        AddedHabitNotice(addedHabitName)
        PrimaryButton(
            stringResource(R.string.cycle_go_to_habit),
            { onOpenHabit(result.habit.id) },
            Modifier.fillMaxWidth().testTag("cycle_go_to_habit")
        )
        if (capacity?.canCreate == true) {
            SecondaryButton(
                stringResource(R.string.home_add_habit),
                onAddHabit,
                Modifier.fillMaxWidth().testTag("cycle_add_habit")
            )
        }
    }
}

@Composable
private fun NextCycleContent(content: @Composable () -> Unit) {
    Column(
        Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxSize()
            .testTag("cycle_next_scroll").verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) { content() }
}

@Composable
private fun scheduleLabel(schedule: HabitSchedule): String = when (schedule) {
    HabitSchedule.Daily -> stringResource(R.string.home_daily)

    is HabitSchedule.WeeklyTarget -> pluralStringResource(
        R.plurals.cycle_schedule_weekly,
        schedule.completionsPerWeek,
        schedule.completionsPerWeek
    )

    is HabitSchedule.LegacyWeekdays -> stringResource(R.string.home_selected_days)
}
