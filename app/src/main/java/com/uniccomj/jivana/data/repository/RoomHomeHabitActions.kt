package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.repository.HabitOperationException.ActiveHabitsChanged
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.domain.repository.HomeHabitActionResult
import com.uniccomj.jivana.domain.repository.HomeHabitActions
import com.uniccomj.jivana.domain.repository.HomeHabitContext
import com.uniccomj.jivana.domain.time.BusinessTime
import java.time.ZonedDateTime
import javax.inject.Inject

/** Validates the card and performs its write against the same Room state. */
class RoomHomeHabitActions @Inject constructor(
    private val database: JivanaDatabase,
    private val time: BusinessTime,
    private val habits: RoomHabitRepository,
    private val cycles: RoomHabitCycleRepository,
    private val history: RoomHabitHistoryRepository,
    private val skips: RoomHabitSkipRepository
) : HomeHabitActions {
    override suspend fun execute(
        context: HomeHabitContext,
        action: HomeHabitAction
    ): HomeHabitActionResult = time.write {
        database.withTransaction {
            val now = time.clock.instant().atZone(time.clock.zone)
            verifyContext(context, now)
            applyAction(context, action, now)
        }
    }

    private suspend fun verifyContext(context: HomeHabitContext, now: ZonedDateTime) {
        if (now.toLocalDate() != context.date ||
            now.zone != context.zone
        ) {
            throw ActiveHabitsChanged()
        }
        val active = database.habitDao().getById(context.habitId)
            ?.let { it.archivedAtEpochMillis == null } == true
        val currentCycleId = database.habitCycleDao().getLatestCycle(context.habitId)?.cycle?.id
        if (!active || currentCycleId != context.cycleId) {
            throw ActiveHabitsChanged()
        }
    }

    private suspend fun applyAction(
        context: HomeHabitContext,
        action: HomeHabitAction,
        now: ZonedDateTime
    ): HomeHabitActionResult {
        val habitId = context.habitId
        val cycleId = context.cycleId
        when (action) {
            is HomeHabitAction.Completion -> {
                val recorded = history.setCardCompletion(
                    habitId,
                    context.requireCycleId(),
                    action.date,
                    action.completed,
                    now
                )
                if (recorded) {
                    return HomeHabitActionResult.RECORDED
                }
            }

            is HomeHabitAction.Skip -> {
                if (action.skip.periodId.cycleId != cycleId) throw ActiveHabitsChanged()
                skips.setSkip(action.skip, action.enabled, action.requestId, context.date)
            }

            HomeHabitAction.Pause -> cycles.pause(
                habitId,
                context.date,
                context.requireCycleId()
            )

            is HomeHabitAction.Resume -> cycles.resume(
                habitId,
                action.pauseStart,
                context.date,
                context.requireCycleId()
            )

            HomeHabitAction.Archive -> if (cycleId == null) {
                habits.archive(habitId, now)
            } else {
                cycles.archiveCycle(habitId, cycleId, now)
            }

            HomeHabitAction.StartFirstCycle -> {
                if (cycleId != null) throw ActiveHabitsChanged()
                cycles.startFirstCycle(habitId, context.date)
            }
        }
        return HomeHabitActionResult.APPLIED
    }

    private fun HomeHabitContext.requireCycleId(): String = cycleId ?: throw ActiveHabitsChanged()
}
