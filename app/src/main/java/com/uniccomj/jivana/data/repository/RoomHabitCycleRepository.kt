package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.dao.HabitCycleDao
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CycleEaseRatingEntity
import com.uniccomj.jivana.data.local.entity.HabitCycleEntity
import com.uniccomj.jivana.data.local.entity.HabitCyclePauseEntity
import com.uniccomj.jivana.data.local.entity.HabitEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CompletedCycleEntry
import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.activeSkipChanges
import com.uniccomj.jivana.domain.repository.HabitCycleRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException.ActiveHabitsChanged
import com.uniccomj.jivana.domain.repository.HabitOperationException.ClosedProfileDate
import com.uniccomj.jivana.domain.repository.HabitOperationException.PauseChangeRejected
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.usecase.SettleHabitPeriodsUseCase
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Suppress("TooManyFunctions") // Thin transactional entry points for the cycle repository contract.
class RoomHabitCycleRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val newCyclePolicy: HabitCyclePolicySnapshot,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy(),
    private val clock: Clock = Clock.systemDefaultZone(),
    capacityPolicy: HabitCapacityPolicy = HabitCapacityPolicy(),
    availability: HabitCapacityAvailability = HabitCapacityAvailability()
) : HabitCycleRepository {
    private val cycles get() = database.habitCycleDao()
    private val habits get() = database.habitDao()
    private val periods get() = database.habitPeriodDao()
    private val capacity = HabitCapacityPersistence(database, capacityPolicy, availability)

    override fun observeCycle(habitId: String): Flow<HabitCycle?> =
        cycles.observeCycle(habitId).map { it?.toDomain() }.distinctUntilChanged()

    override fun observeHistory(habitId: String): Flow<List<HabitCycle>> =
        cycles.observeHistory(habitId).map { rows ->
            rows.map { it.toDomain() }
        }.distinctUntilChanged()

    override suspend fun readCycleResult(cycleId: String): HabitCycleResult? =
        database.withTransaction {
            CycleLifecyclePersistence(database, pointsPolicy, clock).readResult(cycleId)
        }

    override fun observeCompletedCycles(): Flow<List<CompletedCycleEntry>> =
        cycles.observeCompletedCycles().map { rows ->
            rows.map {
                CompletedCycleEntry(
                    it.cycleId,
                    it.habitName,
                    LocalDate.ofEpochDay(it.startEpochDay),
                    LocalDate.ofEpochDay(it.lastActiveEpochDay)
                )
            }
        }.distinctUntilChanged()

    override suspend fun saveEaseRating(habitId: String, cycleId: String, rating: CycleEaseRating) {
        database.withTransaction {
            val habit = habits.getById(habitId)
            if (habit == null || cycles.getById(cycleId)?.cycle?.habitId != habitId) {
                throw ActiveHabitsChanged()
            }
            // The first committed rating wins, including retries after continuation.
            if (cycles.easeRating(cycleId) != null) return@withTransaction
            if (habit.archivedAtEpochMillis != null || cycles.successor(cycleId) != null ||
                cycles.finalization(cycleId) == null
            ) {
                throw ActiveHabitsChanged()
            }
            cycles.insertEaseRating(CycleEaseRatingEntity(cycleId, rating.name))
        }
    }

    override suspend fun archiveCompletedCycle(habitId: String, cycleId: String) {
        database.withTransaction {
            val cycle = cycles.getLatestCycle(habitId)?.cycle ?: throw ActiveHabitsChanged()
            if (cycle.id != cycleId || cycles.finalization(cycleId) == null) {
                throw ActiveHabitsChanged()
            }
            archiveCycle(habitId, cycleId, archivedAt = null)
        }
    }

    override suspend fun archiveCycle(habitId: String, cycleId: String) =
        archiveCycle(habitId, cycleId, archivedAt = null)

    internal suspend fun archiveCycle(
        habitId: String,
        cycleId: String,
        archivedAt: ZonedDateTime?
    ) {
        database.withTransaction {
            val habit = habits.getById(habitId) ?: throw ActiveHabitsChanged()
            if (habit.archivedAtEpochMillis == null) {
                val timestamp = archivedAt ?: ZonedDateTime.now(clock)
                capacity.reconcile(timestamp.toLocalDate())
                database.archiveHabitAndCycle(
                    habitId,
                    timestamp,
                    pointsPolicy,
                    cycleId
                )
            }
        }
    }

    override suspend fun continueHabit(
        habitId: String,
        previousCycleId: String,
        startDate: LocalDate,
        requestId: String
    ): HabitCycle = database.withTransaction {
        CycleLifecyclePersistence(database, pointsPolicy, clock)
            .continueHabit(habitId, previousCycleId, startDate, requestId, newCyclePolicy)
    }

    override fun observeProgress(habitId: String, onDate: LocalDate): Flow<HabitCycleState?> =
        database.invalidationTracker.createFlow(
            "habits",
            "habit_cycles",
            "habit_cycle_pauses",
            "cycle_completions",
            "habit_skip_changes",
            "habit_cycle_observations",
            "profile_habit_capacity"
        ).map {
            database.withTransaction {
                val cycle =
                    cycles.getLatestCycle(habitId)?.toDomain() ?: return@withTransaction null
                val habit = checkNotNull(habits.getById(habitId))
                readProgress(cycle, habit, onDate)
            }
        }.distinctUntilChanged()

    internal suspend fun readProgress(
        cycle: HabitCycle,
        habit: HabitEntity,
        onDate: LocalDate
    ): HabitCycleState {
        val progress = cycle.progressOn(onDate)
        return HabitCycleState(
            cycle.id,
            progress,
            cycle.pauseAllowance(),
            pauseRejection(cycle, habit, onDate),
            progress.pause?.let { resumeRejection(cycle, it.startDate, onDate) }
        )
    }

    override suspend fun startFirstCycle(habitId: String, onDate: LocalDate): HabitCycle =
        database.withTransaction {
            cycles.getFirstCycle(habitId)?.let { return@withTransaction it.toDomain() }
            val habit = habits.getById(habitId)?.takeIf { it.archivedAtEpochMillis == null }
                ?: throw ActiveHabitsChanged()
            val start = maxOf(onDate, LocalDate.ofEpochDay(habit.startEpochDay))
            if (database.isClosedProfileDate(start)) throw ClosedProfileDate()
            cycles.insertCycle(habit, start, newCyclePolicy)
        }

    override suspend fun pause(habitId: String, onDate: LocalDate, cycleId: String?) =
        database.withTransaction {
            val habit = habits.getById(habitId)?.takeIf { it.archivedAtEpochMillis == null }
                ?: throw PauseChangeRejected(HabitPauseRejection.INACTIVE_CYCLE)
            val cycle = cycleForWrite(habitId, cycleId)
                ?: throw PauseChangeRejected(HabitPauseRejection.INACTIVE_CYCLE)
            if (cycle.hasPauseAlready(onDate)) return@withTransaction
            pauseRejection(cycle, habit, onDate)?.let { throw PauseChangeRejected(it) }
            HabitPeriodPersistence(database, pointsPolicy, clock.instant())
                .refresh(cycle.id, onDate, attestClosure = false)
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
        val resumed = checkNotNull(cycles.getById(cycle.id))
        // A resume can restore planned dates behind the already processed schedule cursor.
        val scheduledThrough = resumed.cycle.scheduledThroughEpochDay?.let(LocalDate::ofEpochDay)
        database.materializeCyclePlans(
            resumed.toDomain(),
            maxOf(onDate, scheduledThrough ?: onDate)
        )
    }

    private suspend fun cycleForWrite(habitId: String, cycleId: String?): HabitCycle? {
        if (cycleId == null) {
            if (cycles.countForHabit(habitId) > 1) {
                throw PauseChangeRejected(HabitPauseRejection.INACTIVE_CYCLE)
            }
            return cycles.getLatestCycle(habitId)?.toDomain()
        }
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
                cycle.id,
                epochDay
            ) -> HabitPauseRejection.COMPLETION_EXISTS

            hasPauseDateConflict(cycle, onDate) -> HabitPauseRejection.DATE_CONFLICT

            cycle.pauseAllowance().remaining == 0 -> HabitPauseRejection.LIMIT_REACHED

            hasSkipConflict(cycle, onDate) -> HabitPauseRejection.SKIP_CONFLICT

            else -> null
        }
    }

    private suspend fun hasPauseDateConflict(cycle: HabitCycle, onDate: LocalDate): Boolean {
        val protectedThrough = maxOf(
            cycles.getById(cycle.id)?.cycle?.scheduledThroughEpochDay ?: Long.MIN_VALUE,
            periods.observedThrough(cycle.id) ?: Long.MIN_VALUE
        )
        return database.isClosedProfileDate(onDate) || onDate.toEpochDay() < protectedThrough ||
            cycle.pauses.any { it.resumeDate != null && it.resumeDate >= onDate }
    }

    private suspend fun resumeRejection(
        cycle: HabitCycle,
        pauseStart: LocalDate,
        onDate: LocalDate
    ): HabitPauseRejection? {
        if (cycle.archivedOn != null) return HabitPauseRejection.INACTIVE_CYCLE
        val observed = periods.observedThrough(cycle.id) ?: Long.MIN_VALUE
        return if (onDate < pauseStart || database.isClosedProfileDate(onDate) ||
            onDate.toEpochDay() < observed
        ) {
            HabitPauseRejection.DATE_CONFLICT
        } else {
            null
        }
    }

    private suspend fun hasSkipConflict(cycle: HabitCycle, onDate: LocalDate): Boolean {
        val latest = periods.changes(cycle.id).map { it.toDomain() }.activeSkipChanges()
        if (latest.isEmpty()) return false
        val paused = cycle.copy(pauses = cycle.pauses + HabitCyclePause(onDate))
        val projected = SettleHabitPeriodsUseCase()(
            paused,
            cycle.schedule,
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
    habit: HabitEntity,
    start: LocalDate,
    policy: HabitCyclePolicySnapshot,
    predecessorCycleId: String? = null
): HabitCycle {
    val id = UUID.randomUUID().toString()
    insert(
        HabitCycleEntity(
            id, habit.id, start.toEpochDay(), policy.skipLimit, policy.pauseStartLimit,
            scheduleType = habit.scheduleType,
            scheduledDaysMask = habit.scheduledDaysMask,
            weeklyTarget = habit.weeklyTarget,
            scheduledThroughEpochDay = null,
            predecessorCycleId = predecessorCycleId
        )
    )
    return HabitCycle(id, habit.id, start, policy, schedule = habit.toDomain().schedule)
}
