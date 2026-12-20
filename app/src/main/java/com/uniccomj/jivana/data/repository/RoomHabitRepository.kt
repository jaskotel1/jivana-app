package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitScheduleType
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.data.mapper.toEntity
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitScheduleProgress
import com.uniccomj.jivana.domain.repository.HabitHistoryRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitRepository
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomHabitRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val history: HabitHistoryRepository,
    private val newCyclePolicy: HabitCyclePolicySnapshot,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy(),
    capacityPolicy: HabitCapacityPolicy = HabitCapacityPolicy(),
    private val availability: HabitCapacityAvailability = HabitCapacityAvailability(),
    private val clock: Clock = Clock.systemDefaultZone()
) : HabitRepository {
    private val dao get() = database.habitDao()
    private val cycles get() = database.habitCycleDao()
    private val capacity = HabitCapacityPersistence(database, capacityPolicy, availability)

    override suspend fun create(habit: Habit, initialDates: Set<LocalDate>): Habit =
        createForDate(habit, initialDates, LocalDate.now(clock), habit.startDate)

    override suspend fun createForDate(
        habit: Habit,
        initialDates: Set<LocalDate>,
        today: LocalDate,
        requestedStart: LocalDate?
    ): Habit = database.withTransaction {
        val existing = dao.getById(habit.id)?.toDomain()
        if (existing != null) {
            val sameDefinition = existing.name == habit.name &&
                existing.description == habit.description && existing.schedule == habit.schedule
            val sameStart = requestedStart == null || existing.startDate == requestedStart
            if (!sameDefinition || !sameStart) {
                throw HabitOperationException.RequestTokenConflict()
            }
            existing
        } else {
            val profile = capacity.reconcile(today)
            if (habit.archivedAt != null || capacity.snapshot(profile).canCreate) {
                createNew(habit, initialDates)
            } else {
                null
            }
        }
    } ?: throw HabitOperationException.ActiveHabitLimitReached()

    private suspend fun createNew(habit: Habit, initialDates: Set<LocalDate>): Habit {
        val expectedDates = if (habit.schedule.isPlannedOn(habit.startDate.dayOfWeek)) {
            setOf(habit.startDate)
        } else {
            emptySet()
        }
        require(initialDates == expectedDates)
        if (habit.archivedAt == null && database.isClosedProfileDate(habit.startDate)) {
            throw HabitOperationException.ClosedProfileDate()
        }
        val entity = habit.toEntity(scheduledThrough = habit.startDate)
        dao.insert(entity)
        val cycle = if (habit.archivedAt == null) {
            cycles.insertCycle(entity, habit.startDate, newCyclePolicy)
        } else {
            null
        }
        if (initialDates.isNotEmpty()) history.scheduleHabit(habit.id, initialDates)
        if (cycle != null && habit.schedule !is HabitSchedule.WeeklyTarget) {
            cycles.updateScheduleProgress(cycle.id, habit.startDate.toEpochDay())
        }
        return habit
    }

    override suspend fun getById(id: String): Habit? = dao.getById(id)?.toDomain()

    override fun observeActiveHabits(): Flow<List<Habit>> =
        dao.observeActiveHabits().map { habits ->
            habits.map { it.toDomain() }
        }.distinctUntilChanged()

    override suspend fun archive(id: String, archivedAt: ZonedDateTime): Habit =
        database.withTransaction {
            val current = dao.getById(id) ?: throw HabitOperationException.ActiveHabitsChanged()
            if (current.archivedAtEpochMillis != null) return@withTransaction current.toDomain()
            if (cycles.countForHabit(id) > 1) throw HabitOperationException.ActiveHabitsChanged()
            capacity.reconcile(archivedAt.toLocalDate())
            database.archiveHabitAndCycle(id, archivedAt, pointsPolicy)
            checkNotNull(dao.getById(id)).toDomain()
        }

    override suspend fun resolveActiveHabitConflict(
        keepId: String,
        expectedActiveIds: Set<String>,
        archivedAt: ZonedDateTime
    ) = database.withTransaction {
        if (availability.multipleHabitsAvailable) {
            throw HabitOperationException.ActiveHabitsChanged()
        }
        val activeIds = dao.getActiveIds().toSet()
        if (activeIds.size <= MaxActiveHabits || activeIds != expectedActiveIds ||
            keepId !in activeIds
        ) {
            throw HabitOperationException.ActiveHabitsChanged()
        }
        capacity.reconcile(archivedAt.toLocalDate())
        (activeIds - keepId).forEach { database.archiveHabitAndCycle(it, archivedAt, pointsPolicy) }
    }

    override suspend fun getPendingSchedules(throughDate: LocalDate): List<HabitScheduleProgress> =
        database.withTransaction {
            dao.getActiveIds().mapNotNull { id ->
                val habit = checkNotNull(dao.getById(id))
                val saved = cycles.getLatestCycle(id)
                if (saved == null) {
                    if (habit.scheduleType ==
                        HabitScheduleType.WEEKLY_TARGET
                    ) {
                        return@mapNotNull null
                    }
                    return@mapNotNull HabitScheduleProgress(
                        habit.toDomain(),
                        LocalDate.ofEpochDay(habit.scheduledThroughEpochDay)
                    ).takeIf { it.scheduledThrough < throughDate }
                }
                val cycle = saved.toDomain()
                if (cycle.closedThrough != null ||
                    saved.cycle.scheduleType == HabitScheduleType.WEEKLY_TARGET
                ) {
                    return@mapNotNull null
                }
                val end = cycle.calendar.settlementEndDate
                HabitScheduleProgress(
                    habit.toDomain().copy(schedule = cycle.schedule, startDate = cycle.startDate),
                    saved.cycle.scheduledThroughEpochDay?.let(LocalDate::ofEpochDay)
                        ?: cycle.startDate.minusDays(1),
                    cycle.id,
                    end
                ).takeIf {
                    throughDate >= cycle.startDate &&
                        it.scheduledThrough < minOf(throughDate, end ?: throughDate)
                }
            }
        }

    override suspend fun advanceSchedule(
        progress: HabitScheduleProgress,
        throughDate: LocalDate,
        dates: Set<LocalDate>
    ): Boolean = database.withTransaction {
        val current = dao.getById(progress.habit.id) ?: return@withTransaction false
        if (progress.cycleId != null) {
            return@withTransaction advanceCycleSchedule(progress, throughDate, dates)
        }
        val hasCycle = cycles.getLatestCycle(current.id) != null
        val unavailable = current.archivedAtEpochMillis != null ||
            current.scheduleType == HabitScheduleType.WEEKLY_TARGET || hasCycle
        if (current.scheduledThroughEpochDay != progress.scheduledThrough.toEpochDay() ||
            unavailable
        ) {
            false
        } else {
            require(throughDate > progress.scheduledThrough)
            history.scheduleHabit(progress.habit.id, dates)
            dao.updateScheduleProgress(progress.habit.id, throughDate.toEpochDay())
            true
        }
    }

    private suspend fun advanceCycleSchedule(
        progress: HabitScheduleProgress,
        throughDate: LocalDate,
        dates: Set<LocalDate>
    ): Boolean {
        val saved = cycles.getById(checkNotNull(progress.cycleId)) ?: return false
        val cycle = saved.toDomain()
        val cursor = saved.cycle.scheduledThroughEpochDay?.let(LocalDate::ofEpochDay)
            ?: cycle.startDate.minusDays(1)
        val unavailable =
            cycle.closedThrough != null || cycle.schedule is HabitSchedule.WeeklyTarget
        return if (cycle.habitId != progress.habit.id || unavailable ||
            cursor != progress.scheduledThrough
        ) {
            false
        } else {
            if (cycles.countForHabit(cycle.habitId) == 1) {
                // Preserve the existing transaction hook for the single-cycle schedule writer.
                history.scheduleHabit(
                    cycle.habitId,
                    dates.filterTo(mutableSetOf()) {
                        it <=
                            throughDate
                    }
                )
            }
            database.materializeCyclePlans(cycle, throughDate)
            true
        }
    }

    private companion object {
        const val MaxActiveHabits = 1
    }
}

internal suspend fun JivanaDatabase.archiveHabitAndCycle(
    habitId: String,
    archivedAt: ZonedDateTime,
    policy: CyclePointsPolicy,
    expectedCycleId: String? = null
) {
    val cycles = habitCycleDao()
    val cycle = cycles.getLatestCycle(habitId)?.toDomain()
    if (expectedCycleId != null && cycle?.id != expectedCycleId) {
        throw HabitOperationException.ActiveHabitsChanged()
    }
    val date = archivedAt.toLocalDate()
    if (isClosedProfileDate(date)) throw HabitOperationException.ClosedProfileDate()
    if (cycle == null) {
        habitHistoryDao().deleteUncompletedSchedulesAfter(habitId, date.toEpochDay())
    } else if (cycle.closedThrough == null) {
        val end = cycle.calendar.endDate
        val observed = habitPeriodDao().observedThrough(cycle.id)?.let(LocalDate::ofEpochDay)
        if (end != null && maxOf(date, observed ?: date) > end) {
            HabitPeriodPersistence(this, policy, archivedAt.toInstant())
                .refresh(cycle.id, date, attestClosure = false)
            checkNotNull(cycles.finalization(cycle.id))
        } else {
            cycles.archive(cycle.id, date.toEpochDay())
            habitHistoryDao().deleteCyclePlansAfter(cycle.id, date.toEpochDay())
        }
    }
    habitDao().archive(habitId, archivedAt.toInstant().toEpochMilli())
    jiveReturnDao().invalidate()
}
