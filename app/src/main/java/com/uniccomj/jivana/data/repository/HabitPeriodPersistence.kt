package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitCycleObservationEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.data.mapper.toEntity
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.model.activeSkipChanges
import com.uniccomj.jivana.domain.usecase.SettleHabitPeriodsUseCase
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Call inside the same Room transaction as the source read or explicit correction. */
internal class HabitPeriodPersistence(
    private val database: JivanaDatabase,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy(),
    private val createdAt: Instant = Instant.now()
) {
    private val dao get() = database.habitPeriodDao()

    suspend fun refresh(
        cycleId: String,
        onDate: LocalDate,
        correctedDate: LocalDate? = null
    ): HabitSkipState? {
        val cycle = database.habitCycleDao().getById(cycleId)?.toDomain() ?: return null
        val habit = checkNotNull(database.habitDao().getById(cycle.habitId)).toDomain()
        val observed = dao.observedThrough(cycle.id)
        val through = maxOf(onDate.toEpochDay(), observed ?: Long.MIN_VALUE)
        val throughDate = LocalDate.ofEpochDay(through)
        if (observed != through) {
            dao.recordObservation(HabitCycleObservationEntity(cycle.id, through))
        }
        val history = dao.changes(cycle.id).map { it.toDomain() }
        val active = history.activeSkipChanges().map { it.skip }
        val projection = SettleHabitPeriodsUseCase()(
            cycle,
            habit.schedule,
            completedDatesWithin(cycle, throughDate),
            active,
            throughDate
        )
        val saved = dao.periods(cycle.id).map { it.toDomain() }.associateBy { it.id }
        val correctionStart = correctedDate?.let { periodStart(habit.schedule, it) }
        for (period in projection.filter { it.settledOn != null }) {
            val existing = saved[period.id]
            when {
                existing == null -> dao.insertPeriod(period.toEntity())

                period.id.startDate == correctionStart -> dao.correctPeriod(
                    period.copy(
                        settledOn = existing.settledOn,
                        revision = existing.revision + 1
                    ).toEntity()
                )
            }
        }
        val periods = (
            dao.periods(cycle.id).map { it.toDomain() } +
                projection.filter { it.settledOn == null }
            ).sortedBy { it.id.startDate }
        val current = periods.firstOrNull {
            onDate >= it.id.startDate && onDate <= it.endDate
        }?.takeIf { onDate in cycle.calendar.activeDates }
        CyclePointsPersistence(database, pointsPolicy).synchronize(cycle.id, createdAt)
        FailureRecoveryPersistence(database).synchronize(cycle.id, createdAt)
        val observedStatus = cycle.progressOn(throughDate).status
        val localStatus = cycle.progressOn(onDate).status
        return HabitSkipState(
            cycleId = cycle.id,
            limit = cycle.policy.skipLimit,
            periods = periods,
            history = history,
            currentPeriod = current,
            onDate = onDate,
            canChange = habit.archivedAt == null &&
                observedStatus in setOf(HabitCycleStatus.ACTIVE, HabitCycleStatus.PAUSED),
            canAdd = localStatus == HabitCycleStatus.ACTIVE &&
                observedStatus == HabitCycleStatus.ACTIVE
        )
    }

    private suspend fun completedDatesWithin(
        cycle: HabitCycle,
        throughDate: LocalDate
    ): List<LocalDate> {
        val lastActiveDate = cycle.calendar.activeDates.lastOrNull() ?: return emptyList()
        return dao.completedDates(
            cycle.habitId,
            cycle.startDate.toEpochDay(),
            minOf(throughDate, lastActiveDate).toEpochDay()
        ).map(LocalDate::ofEpochDay)
    }
}

internal fun periodStart(schedule: HabitSchedule, date: LocalDate): LocalDate =
    if (schedule is HabitSchedule.WeeklyTarget) {
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    } else {
        date
    }
