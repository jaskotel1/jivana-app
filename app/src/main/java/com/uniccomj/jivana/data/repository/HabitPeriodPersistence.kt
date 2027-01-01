package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CycleFinalizationEntity
import com.uniccomj.jivana.data.local.entity.HabitCycleObservationEntity
import com.uniccomj.jivana.data.local.entity.JiveReturnEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.data.mapper.toEntity
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkipChange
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
    private val pointsPolicy: CyclePointsPolicy,
    private val createdAt: Instant
) {
    private val dao get() = database.habitPeriodDao()

    suspend fun refresh(
        cycleId: String,
        onDate: LocalDate,
        correctedDate: LocalDate? = null,
        attestClosure: Boolean = correctedDate == null
    ): HabitSkipState? = refreshBatch(
        listOf(cycleId),
        onDate,
        correctedDate,
        attestClosure
    )[cycleId]

    suspend fun refreshAll(
        cycleIds: List<String>,
        onDate: LocalDate,
        attestClosure: Boolean = true
    ): Map<String, HabitSkipState> = refreshBatch(cycleIds, onDate, null, attestClosure)

    private suspend fun refreshBatch(
        cycleIds: List<String>,
        onDate: LocalDate,
        correctedDate: LocalDate?,
        attestClosure: Boolean
    ): Map<String, HabitSkipState> {
        val evidence = JiveReturnPersistence(database)
        val before = if (attestClosure) evidence.beforeSettlement(onDate) else emptyList()
        val changes = cycleIds.mapNotNull { refreshCycle(it, onDate, correctedDate) }
        if (changes.any { it.changed }) {
            if (attestClosure) {
                evidence.finishSettlement(
                    before,
                    changes.associate { it.state.cycleId to it.sources },
                    onDate
                )
            } else {
                database.jiveReturnDao().invalidate()
            }
        }
        return changes.associate { it.state.cycleId to it.state }
    }

    private suspend fun refreshCycle(
        cycleId: String,
        onDate: LocalDate,
        correctedDate: LocalDate?
    ): PeriodRefresh? {
        val cycles = database.habitCycleDao()
        val cycle = cycles.getById(cycleId)?.toDomain() ?: return null
        val history = dao.changes(cycle.id).map { it.toDomain() }
        return if (cycles.finalization(cycleId) == null) {
            settle(cycle, history, onDate, correctedDate)
        } else {
            PeriodRefresh(
                skipState(
                    cycle,
                    history,
                    dao.periods(cycleId).map {
                        it.toDomain()
                    },
                    onDate,
                    false,
                    false
                )
            )
        }
    }

    private suspend fun settle(
        cycle: HabitCycle,
        history: List<HabitSkipChange>,
        onDate: LocalDate,
        correctedDate: LocalDate?
    ): PeriodRefresh {
        val habit = checkNotNull(database.habitDao().getById(cycle.habitId)).toDomain()
        val observed = dao.observedThrough(cycle.id)
        val through = maxOf(onDate.toEpochDay(), observed ?: Long.MIN_VALUE)
        val throughDate = LocalDate.ofEpochDay(through)
        if (observed != through) {
            dao.recordObservation(HabitCycleObservationEntity(cycle.id, through))
        }
        val active = history.activeSkipChanges().map { it.skip }
        val projection = SettleHabitPeriodsUseCase()(
            cycle,
            cycle.schedule,
            completedDatesWithin(cycle, throughDate),
            active,
            throughDate
        )
        val saved = dao.periods(cycle.id).map { it.toDomain() }.associateBy { it.id }
        val correctionStart = correctedDate?.let { periodStart(cycle.schedule, it) }
        val (inserted, corrected) = saveClosedPeriods(projection, saved, correctionStart)
        val periods = (
            dao.periods(cycle.id).map { it.toDomain() } +
                projection.filter { it.settledOn == null }
            ).sortedBy { it.id.startDate }
        CyclePointsPersistence(database, pointsPolicy).synchronize(cycle.id, createdAt)
        val recovery = FailureRecoveryPersistence(database).synchronize(cycle.id, createdAt)
        val finalized =
            finalizeIfClosed(cycle, throughDate, projection.none { it.settledOn == null })
        val lastSaved = saved.values.maxOfOrNull { it.id.startDate } ?: LocalDate.MIN
        val observedStatus = cycle.progressOn(throughDate).status
        return PeriodRefresh(
            skipState(
                cycle,
                history,
                periods,
                onDate,
                habit.archivedAt == null &&
                    observedStatus in setOf(HabitCycleStatus.ACTIVE, HabitCycleStatus.PAUSED),
                observedStatus == HabitCycleStatus.ACTIVE
            ),
            changed = inserted.isNotEmpty() || corrected || finalized,
            sources = closedReturnSources(cycle, inserted, lastSaved, recovery)
        )
    }

    private suspend fun saveClosedPeriods(
        projection: List<HabitPeriod>,
        saved: Map<HabitPeriodId, HabitPeriod>,
        correctionStart: LocalDate?
    ): Pair<List<HabitPeriod>, Boolean> {
        val inserted = mutableListOf<HabitPeriod>()
        var corrected = false
        for (period in projection.filter { it.settledOn != null }) {
            val existing = saved[period.id]
            if (existing == null) {
                if (dao.insertPeriod(period.toEntity()) != -1L) {
                    inserted += period
                    database.recordAchievementSettlement(
                        achievementPeriodKey(period.id.cycleId, period.id.startDate),
                        period.endDate,
                        createdAt,
                        period.id.startDate == correctionStart
                    )
                }
            } else if (period.id.startDate == correctionStart) {
                dao.correctPeriod(
                    period.copy(
                        settledOn = existing.settledOn,
                        revision = existing.revision + 1
                    ).toEntity()
                )
                if (existing.outcome != period.outcome) {
                    database.recordAchievementSettlement(
                        achievementPeriodKey(period.id.cycleId, period.id.startDate),
                        period.endDate,
                        createdAt,
                        corrected = true
                    )
                }
                corrected = true
            }
        }
        return inserted to corrected
    }

    private suspend fun finalizeIfClosed(
        cycle: HabitCycle,
        throughDate: LocalDate,
        settled: Boolean
    ): Boolean {
        val end = cycle.calendar.endDate
        if (end == null || !settled || throughDate <= end) return false
        database.materializeCyclePlans(cycle, end)
        database.habitCycleDao().insertFinalization(
            CycleFinalizationEntity(
                cycle.id,
                end.toEpochDay(),
                createdAt.toEpochMilli(),
                database.cyclePointsDao().balance(cycle.id)
            )
        )
        database.habitCycleDao().close(cycle.id, end.toEpochDay())
        database.recordAchievementSettlement(
            achievementFinalizationKey(cycle.id),
            end,
            createdAt,
            corrected = false
        )
        return true
    }

    private fun skipState(
        cycle: HabitCycle,
        history: List<HabitSkipChange>,
        periods: List<HabitPeriod>,
        onDate: LocalDate,
        canChange: Boolean,
        canAdd: Boolean
    ): HabitSkipState {
        val current = periods.firstOrNull {
            onDate >= it.id.startDate && onDate <= it.endDate
        }?.takeIf { onDate in cycle.calendar.activeDates }
        val localStatus = cycle.progressOn(onDate).status
        return HabitSkipState(
            cycleId = cycle.id,
            limit = cycle.policy.skipLimit,
            periods = periods,
            history = history,
            currentPeriod = current,
            onDate = onDate,
            canChange = canChange,
            canAdd = canAdd && localStatus == HabitCycleStatus.ACTIVE
        )
    }

    private suspend fun completedDatesWithin(
        cycle: HabitCycle,
        throughDate: LocalDate
    ): List<LocalDate> {
        val lastActiveDate = cycle.calendar.activeDates.lastOrNull() ?: return emptyList()
        val through = minOf(throughDate, lastActiveDate).toEpochDay()
        return database.habitHistoryDao().cycleCompletedDays(cycle.id)
            .filter { it <= through }.map(LocalDate::ofEpochDay)
    }

    private data class PeriodRefresh(
        val state: HabitSkipState,
        val changed: Boolean = false,
        val sources: List<JiveReturnEntity> = emptyList()
    )
}

internal fun periodStart(schedule: HabitSchedule, date: LocalDate): LocalDate =
    if (schedule is HabitSchedule.WeeklyTarget) {
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    } else {
        date
    }
