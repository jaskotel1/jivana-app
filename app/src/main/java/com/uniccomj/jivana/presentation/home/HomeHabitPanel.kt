package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.ErrorState
import com.uniccomj.jivana.core.ui.components.HomeCozyCta
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCreationBlock
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.domain.repository.HomeHabitContext

@Composable
internal fun HomeHabitPanel(
    state: HomeUiState,
    onCreateHabit: () -> Unit,
    onSelect: (String) -> Unit,
    onAction: (HomeHabitContext, HomeHabitAction) -> Unit,
    onRetry: () -> Unit,
    onGrantsPresented: (Set<HabitSlotGrantId>) -> Unit = {},
    active: Boolean = true,
    onViewSummary: (String) -> Unit = {},
    achievementNotice: @Composable () -> Unit = {}
) {
    Column(
        Modifier.widthIn(
            max = JivanaSpacing.ContentMaxWidth
        ).fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        val snapshot = state.snapshot
        val habit = state.selected
        val context = state.context
        if (state.readFailed) {
            ErrorState(stringResource(R.string.habit_management_error), Modifier.fillMaxWidth()) {
                SecondaryButton(
                    stringResource(R.string.habit_retry),
                    onRetry,
                    enabled = state.pending == null
                )
            }
        }
        when {
            snapshot == null -> if (!state.readFailed) {
                LoadingState(stringResource(R.string.habit_loading))
            }

            habit == null || context == null -> {
                FirstHabitCard(state.canWrite && snapshot.capacity.canCreate, onCreateHabit)
                if (active) HomeCapacityGrant(snapshot.capacity, onGrantsPresented)
            }

            else -> {
                if (snapshot.habits.size > 1) HabitSelector(snapshot.habits, habit, onSelect)
                key(context.habitId, context.cycleId, context.date, context.zone) {
                    SelectedHabitPanel(habit, context, state, onViewSummary, achievementNotice) {
                        onAction(context, it)
                    }
                }
                if (active) {
                    HomeCapacityGrant(snapshot.capacity, onGrantsPresented)
                }
                HabitCapacityCard(snapshot.capacity, state.canWrite, onCreateHabit)
            }
        }
    }
}

@Composable
private fun FirstHabitCard(enabled: Boolean, onCreateHabit: () -> Unit) {
    CozyCard(homePolish = true) {
        Icon(
            painterResource(R.drawable.ic_cozy_leaf),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(28.dp)
        )
        Text(
            stringResource(R.string.home_first_habit_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        HabitSubtitle(stringResource(R.string.home_first_habit_description))
        HomeCozyCta(
            stringResource(R.string.home_first_habit_action),
            R.drawable.ic_cozy_plus,
            onCreateHabit,
            Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("habit_create_open"),
            enabled = enabled
        )
    }
}

@Composable
private fun HabitSelector(
    habits: List<HomeHabit>,
    selectedHabit: HomeHabit,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        SecondaryButton(
            stringResource(R.string.home_selected_habit, selectorLabel(selectedHabit)),
            { expanded = true },
            Modifier.fillMaxWidth().testTag("habit_selector")
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 256.dp)
        ) {
            habits.forEach { habit ->
                DropdownMenuItem(
                    text = { Text(selectorLabel(habit)) },
                    onClick = {
                        expanded = false
                        onSelect(habit.habitId)
                    },
                    modifier = Modifier.testTag("habit_select_${habit.habitId}").semantics {
                        selected = habit.habitId == selectedHabit.habitId
                    }
                )
            }
        }
    }
}

@Composable
private fun selectorLabel(habit: HomeHabit): String =
    if (habit.currentCycle?.resultStatus == HabitCycleResultStatus.FINALIZED) {
        stringResource(R.string.cycle_selector_completed, habit.habit.name)
    } else {
        habit.habit.name
    }

@Composable
private fun HabitCapacityCard(
    capacity: HabitCapacity,
    enabled: Boolean,
    onCreateHabit: () -> Unit
) {
    CozyCard(Modifier.testTag("home_capacity"), homePolish = true) {
        CardHeading(stringResource(R.string.home_capacity_title))
        Text(
            stringResource(
                R.string.home_capacity_counts,
                capacity.grantedSlots,
                capacity.occupiedSlots,
                capacity.freeSlots
            )
        )
        capacity.nextThreshold?.let { threshold ->
            Text(
                stringResource(
                    R.string.home_capacity_progress,
                    threshold.completedDays,
                    threshold.requiredDays
                )
            )
        }
        val reason = when (capacity.creationBlock) {
            HabitCreationBlock.FULL -> R.string.home_capacity_full
            HabitCreationBlock.OVER_CAPACITY -> R.string.home_capacity_over
            HabitCreationBlock.MULTIPLE_HABITS_UNAVAILABLE -> R.string.home_capacity_unavailable
            null -> null
        }
        reason?.let { Text(stringResource(it)) }
        if (capacity.canCreate) {
            HomeCozyCta(
                stringResource(R.string.home_add_habit),
                R.drawable.ic_cozy_plus,
                onCreateHabit,
                Modifier.fillMaxWidth().testTag("habit_create_additional"),
                enabled = enabled
            )
        }
    }
}

@Composable
internal fun HomeActionError(message: Int) {
    Text(
        stringResource(message),
        Modifier.testTag("home_action_error").semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error
    )
}
