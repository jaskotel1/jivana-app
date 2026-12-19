package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.dao.HabitCycleDao
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitCycleEntity
import com.uniccomj.jivana.data.local.entity.HabitCyclePauseEntity
import com.uniccomj.jivana.data.local.entity.HabitEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.activeSkipChanges
import com.uniccomj.jivana.domain.repository.HabitCycleRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException.ActiveHabitsChanged
import com.uniccomj.jivana.domain.repository.HabitOperationException.PauseChangeRejected
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.usecase.SettleHabitPeriodsUseCase
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomHabitCycleRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val newCyclePolicy: HabitCyclePolicySnapshot,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy()
) : HabitCycleRepository {
    private val cycles get() = database.habitCycleDao()
    private val habits get() = database.habitDao()
    private val periods get() = database.habitPeriodDao()

    override fun observeCycle(habitId: String): Flow<HabitCycle?> =
        cycles.observeCycle(habitId).map { it?.toDomain() }.distinctUntilChanged()

    override fun observeProgress(habitId: String, onDate: LocalDate): Flow<HabitCycleState?> =
        database.invalidationTracker.createFlow(
            "habits",
            "habit_cycles",
            "habit_cycle_pauses",
            "habit_completions",
            "habit_skip_changes",
            "habit_cycle_observations"
        ).map {
            database.withTransaction {
                val cycle = cycles.getCycle(habitId)?.toDomain() ?: return@withTransaction null
                val habit = checkNotNull(habits.getById(habitId))
                val progress = cycle.progressOn(onDate)
                HabitCycleState(
                    cycle.id,
                    progress,
                    cycle.pauseAllowance(),
                    pauseRejection(cycle, habit, onDate),
                    progress.pause?.let { resumeRejection(cycle, it.startDate, onDate) }
                )
            }
        }.distinctUntilChanged()

    override suspend fun startFirstCycle(habitId: String, onDate: LocalDate): HabitCycle =
        database.withTransaction {
            cycles.getCycle(habitId)?.let { return@withTransaction it.toDomain() }
            val habit = habits.getById(habitId)?.takeIf { it.archivedAtEpochMillis == null }
                ?: throw ActiveHabitsChanged()
            cycles.insertCycle(
                habitId,
                maxOf(onDate, LocalDate.ofEpochDay(habit.startEpochDay)),
                newCyclePolicy
            )
        }

    override suspend fun pause(habitId: String, onDate: LocalDate, cycleId: String?) =
        database.withTransaction {
            val habit = habits.getById(habitId)?.takeIf { it.archivedAtEpochMillis == null }
                ?: throw PauseChangeRejected(HabitPauseRejection.INACTIVE_CYCLE)
            val cycle = cycleForWrite(habitId, cycleId)
                ?: throw PauseChangeRejected(HabitPauseRejection.INACTIVE_CYCLE)
            if (cycle.hasPauseAlready(onDate)) return@withTransaction
            pauseRejection(cycle, habit, onDate)?.let { throw PauseChangeRejected(it) }
            HabitPeriodPersistence(database, pointsPolicy).refresh(cycle.id, onDate)
            cycles.insertPause(HabitCyclePauseEntity(cycle.id, onDate.toEpochDay(), null))
        }

    override suspend fun resume(
        habitId: String,
        pauseStart: LocalDate,
        onDate: LocalDate,
        cycleId: String?
    ) = database.withTransaction {
        val cycle = cycleForWrite(habitId, cycleId) ?: return@withTransaction
        val open = cycle.pauses.any { it.startDate == pauseStart && it.resumeDate == null }
        if (!open) return@withTransaction
        resumeRejection(cycle, pauseStart, onDate)?.let { throw PauseChangeRejected(it) }
        cycles.closePause(cycle.id, pauseStart.toEpochDay(), onDate.toEpochDay())
    }

    private suspend fun cycleForWrite(habitId: String, cycleId: String?): HabitCycle? {
        if (cycleId == null) return cycles.getCycle(habitId)?.toDomain()
        return cycles.getById(cycleId)?.takeIf { it.cycle.habitId == habitId }?.toDomain()
            ?: throw PauseChangeRejected(HabitPauseRejection.INACTIVE_CYCLE)
    }

    private suspend fun pauseRejection(
        cycle: HabitCycle,
        habit: HabitEntity,
        onDate: LocalDate
    ): HabitPauseRejection? {
        val epochDay = onDate.toEpochDay()
        return when {
            habit.archivedAtEpochMillis != null || cycle.archivedOn != null ||
                cycle.progressOn(onDate).status != HabitCycleStatus.ACTIVE ->
                HabitPauseRejection.INACTIVE_CYCLE

            cycle.hasPauseAlready(onDate) -> HabitPauseRejection.DATE_CONFLICT

            cycles.hasCompletionOnOrAfter(
                cycle.habitId,
                epochDay
            ) -> HabitPauseRejection.COMPLETION_EXISTS

            epochDay < maxOf(
                habit.scheduledThroughEpochDay,
                periods.observedThrough(cycle.id) ?: Long.MIN_VALUE
            ) ||
                cycle.pauses.any { it.resumeDate != null && it.resumeDate >= onDate } ->
                HabitPauseRejection.DATE_CONFLICT

            cycle.pauseAllowance().remaining == 0 -> HabitPauseRejection.LIMIT_REACHED

            hasSkipConflict(cycle, habit, onDate) -> HabitPauseRejection.SKIP_CONFLICT

            else -> null
        }
    }

    private suspend fun resumeRejection(
        cycle: HabitCycle,
        pauseStart: LocalDate,
        onDate: LocalDate
    ): HabitPauseRejection? {
        if (cycle.archivedOn != null) return HabitPauseRejection.INACTIVE_CYCLE
        val observed = periods.observedThrough(cycle.id)
        return if (onDate < pauseStart || (observed != null && onDate.toEpochDay() < observed)) {
            HabitPauseRejection.DATE_CONFLICT
        } else {
            null
        }
    }

    private suspend fun hasSkipConflict(
        cycle: HabitCycle,
        habit: HabitEntity,
        onDate: LocalDate
    ): Boolean {
        val latest = periods.changes(cycle.id).map { it.toDomain() }.activeSkipChanges()
        if (latest.isEmpty()) return false
        val paused = cycle.copy(pauses = cycle.pauses + HabitCyclePause(onDate))
        val projected = SettleHabitPeriodsUseCase()(
            paused,
            habit.toDomain().schedule,
            emptyList(),
            latest.map { it.skip },
            onDate
        )
        return latest.any { change ->
            change.date >= onDate || projected.none {
                it.id == change.skip.periodId && change.skip.unit <= it.effectiveTarget
            }
        }
    }
}

private fun HabitCycle.pauseAllowance() = HabitAllowance(policy.pauseStartLimit, pauses.size)

private fun HabitCycle.hasPauseAlready(onDate: LocalDate): Boolean =
    pauses.any { it.resumeDate == null || it.startDate == onDate }

internal suspend fun HabitCycleDao.insertCycle(
    habitId: String,
    start: LocalDate,
    policy: HabitCyclePolicySnapshot
): HabitCycle {
    val id = UUID.randomUUID().toString()
    insert(
        HabitCycleEntity(id, habitId, start.toEpochDay(), policy.skipLimit, policy.pauseStartLimit)
    )
    return HabitCycle(id, habitId, start, policy)
}
