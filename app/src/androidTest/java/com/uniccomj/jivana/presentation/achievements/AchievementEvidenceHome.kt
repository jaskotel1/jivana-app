package com.uniccomj.jivana.presentation.achievements

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementRecord
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCreationBlock
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.presentation.home.HomeHabitPanel
import com.uniccomj.jivana.presentation.home.HomeScreen
import com.uniccomj.jivana.presentation.home.HomeUiState
import java.time.LocalDate
import java.time.ZoneId

internal val EvidenceDate: LocalDate = LocalDate.of(2026, 12, 31)

@Composable
internal fun AchievementEvidenceHome(language: String, onOpen: () -> Unit) {
    var completed by remember { mutableStateOf(false) }
    val habitName = if (language == "pl") "Spacer" else "Walk"
    val state = remember(habitName, completed) { evidenceHomeState(habitName, completed) }
    val record = AchievementRecord(AchievementKey(AchievementBadge.FIRST), null, null, true, false)
    HomeScreen(condition = JiveCondition(), onAboutCondition = {}) {
        HomeHabitPanel(
            state = state,
            onCreateHabit = {},
            onSelect = {},
            onAction = { _, action ->
                if (action is HomeHabitAction.Completion) {
                    completed =
                        action.completed
                }
            },
            onRetry = {},
            achievementNotice = {
                if (completed) AchievementHomeNotice(listOf(record), onOpen)
            }
        )
    }
}

private fun evidenceHomeState(habitName: String, completed: Boolean): HomeUiState {
    val habit = Habit("walk", habitName, null, HabitSchedule.Daily, EvidenceDate)
    val cycle = HabitCycle("walk-cycle", habit.id, EvidenceDate, HabitCyclePolicySnapshot(5, 1))
    val progress = HomeHabitCycle(
        cycle,
        HabitCycleState(cycle.id, cycle.progressOn(EvidenceDate), HabitAllowance(1, 0), null, null),
        HabitSkipState(cycle.id, 5, emptyList(), emptyList(), null, EvidenceDate, true, true),
        if (completed) setOf(EvidenceDate) else emptySet(),
        EvidenceDate,
        0,
        null,
        0
    )
    return HomeUiState(
        HomeHabitSnapshot(
            EvidenceDate,
            listOf(HomeHabit(habit, progress, canArchive = true, canStartFirstCycle = false)),
            HabitCapacity(1, 1, 0, null, null, emptyList(), HabitCreationBlock.FULL),
            JiveCondition(),
            0,
            null,
            ZoneId.of("Europe/Warsaw"),
            emptyMap()
        ),
        reading = false
    )
}
