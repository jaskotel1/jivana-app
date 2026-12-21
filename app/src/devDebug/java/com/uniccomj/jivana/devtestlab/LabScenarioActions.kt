package com.uniccomj.jivana.devtestlab

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.repository.RoomHabitHistoryRepository
import com.uniccomj.jivana.data.repository.RoomHabitRepository
import com.uniccomj.jivana.data.repository.RoomHomeHabitSnapshotRepository
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.repository.HabitCycleRepository
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.ManageCyclePointsUseCase
import com.uniccomj.jivana.domain.usecase.ManageHabitSkipsUseCase
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject

internal data class LabCycle(val habitId: String, val cycleId: String)

internal enum class LabAction {
    COMPLETE,
    PAUSE,
    RESUME,
    SKIP,
    UNDO_SKIP,
    RESET_POINTS,
    CONTINUE
}

/** Scenario inputs use the normal write paths and repository guards. */
@Suppress("LongParameterList", "TooManyFunctions")
internal class LabScenarioActions @Inject constructor(
    database: JivanaDatabase,
    private val environment: AppEnvironment,
    scoring: JiveScoringConfig,
    pointsPolicy: CyclePointsPolicy,
    capacityPolicy: HabitCapacityPolicy,
    cyclePolicy: HabitCyclePolicySnapshot,
    private val cycles: HabitCycleRepository,
    private val snapshots: RoomHomeHabitSnapshotRepository,
    private val skips: ManageHabitSkipsUseCase,
    private val points: ManageCyclePointsUseCase
) {
    private val clock get() = environment.labClock

    // Replayed input does not deliver interactive animation cues during preparation.
    private val history = RoomHabitHistoryRepository(
        database,
        scoring,
        HabitCompletionEvents(),
        clock,
        pointsPolicy
    )

    // Enable the creation path for scenarios, retaining the actual capacity guard and policy.
    private val createHabit = CreateHabitUseCase(
        RoomHabitRepository(
            database,
            history,
            cyclePolicy,
            pointsPolicy,
            capacityPolicy,
            HabitCapacityAvailability(multipleHabitsAvailable = true),
            clock
        ),
        clock
    )

    suspend fun at(time: ZonedDateTime, action: suspend () -> Unit) = clock.at(time, action)

    suspend fun settle(): HomeHabitSnapshot = snapshots.snapshot()

    suspend fun create(name: String, schedule: HabitSchedule, key: String): LabCycle {
        val habit = createHabit.createWithSchedule(name, "", schedule, key, today())
        val cycle = cycles.startFirstCycle(habit.id, today())
        return LabCycle(habit.id, cycle.id)
    }

    suspend fun complete(cycle: LabCycle) {
        history.setHabitCompletedWithSchedule(cycle.habitId, today(), true, cycle.cycleId)
    }

    suspend fun continueCycle(cycle: LabCycle, key: String): LabCycle {
        val next = cycles.continueHabit(cycle.habitId, cycle.cycleId, today(), key)
        return LabCycle(cycle.habitId, next.id)
    }

    suspend fun apply(habit: HomeHabit, action: LabAction, key: String) {
        val current = checkNotNull(habit.currentCycle)
        val cycle = LabCycle(habit.habitId, current.cycle.id)
        when (action) {
            LabAction.COMPLETE -> complete(cycle)

            LabAction.PAUSE -> cycles.pause(cycle.habitId, today(), cycle.cycleId)

            LabAction.RESUME -> cycles.resume(
                cycle.habitId,
                checkNotNull(current.state.progress.pause).startDate,
                today(),
                cycle.cycleId
            )

            LabAction.SKIP -> skips.setSkip(checkNotNull(current.skips.nextSkip), true, key)

            LabAction.UNDO_SKIP -> skips.setSkip(
                current.skips.activeSkips.last { current.skips.canUndo(it) },
                false,
                key
            )

            LabAction.RESET_POINTS -> points.reset(cycle.cycleId, key)

            LabAction.CONTINUE -> continueCycle(cycle, key)
        }
    }

    private fun today(): LocalDate = clock.reading().toLocalDate()
}
