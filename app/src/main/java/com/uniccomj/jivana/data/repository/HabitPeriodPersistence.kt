package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitCycleObservationEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.data.mapper.toEntity
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkipPolicy
import com.uniccomj.jivana.domain.model.HabitSkipState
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
        habitId: String,
        onDate: LocalDate,
        policy: HabitSkipPolicy = HabitSkipPolicy(),
        correctedDate: LocalDate? = null
    ): HabitSkipState? {
        val cycle = database.habitCycleDao().getCycle(habitId)?.toDomain() ?: return null
        val habit = checkNotNull(database.habitDao().getById(habitId)).toDomain()
        val through = maxOf(onDate.toEpochDay(), dao.observedThrough(cycle.id) ?: Long.MIN_VALUE)
        if (dao.observedThrough(cycle.id) != through) {
            dao.recordObservation(HabitCycleObservationEntity(cycle.id, through))
        }
        val history = dao.changes(cycle.id).map { it.toDomain() }
        val active = history.groupBy { it.skip }.values.map { it.last() }
            .filter { it.enabled }.map { it.skip }
        val completions = dao.completedDates(habitId).map(LocalDate::ofEpochDay)
        val projection = SettleHabitPeriodsUseCase()(
            cycle,
            habit.schedule,
            completions,
            active,
            LocalDate.ofEpochDay(through)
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
        return HabitSkipState(
            cycle.id,
            (policy.neutralLimit - active.size).coerceAtLeast(0),
            periods,
            history,
            current,
            habit.archivedAt == null && canChange(cycle, LocalDate.ofEpochDay(through))
        )
    }

    private fun canChange(cycle: HabitCycle, through: LocalDate): Boolean =
        cycle.progressOn(through).status in setOf(HabitCycleStatus.ACTIVE, HabitCycleStatus.PAUSED)
}

internal fun periodStart(schedule: HabitSchedule, date: LocalDate): LocalDate =
    if (schedule is HabitSchedule.WeeklyTarget) {
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    } else {
        date
    }
