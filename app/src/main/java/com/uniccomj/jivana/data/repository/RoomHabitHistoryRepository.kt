package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitScheduleEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.DailyHabitPerformance
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitScheduleProgress
import com.uniccomj.jivana.domain.model.JiveCycleCondition
import com.uniccomj.jivana.domain.model.JiveScoringSnapshot
import com.uniccomj.jivana.domain.model.completionRejection
import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import com.uniccomj.jivana.domain.repository.HabitHistoryRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.usecase.CalculateFailureRecoveryUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class RoomHabitHistoryRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val scoringConfig: JiveScoringConfig,
    private val completionEvents: HabitCompletionEvents,
    private val clock: Clock,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy()
) : HabitHistoryRepository {
    private val dao get() = database.habitHistoryDao()

    override fun observeJiveScoringSnapshot(throughDate: LocalDate): Flow<JiveScoringSnapshot> =
        database.invalidationTracker.createFlow(
            "habits", "habit_cycles", "habit_cycle_pauses", "habit_schedules",
            "habit_completions", "habit_day_interactions", "habit_skip_changes",
            "habit_periods", "habit_cycle_observations"
        ).map {
            database.withTransaction {
                val projections = database.habitDao().getActiveIds().mapNotNull { habitId ->
                    val cycle = database.habitCycleDao().getCycle(habitId)?.toDomain()
                        ?: return@mapNotNull null
                    val state = HabitPeriodPersistence(database, pointsPolicy, clock.instant())
                        .refresh(cycle.id, throughDate) ?: return@mapNotNull null
                    JiveCycleCondition(cycle, CalculateFailureRecoveryUseCase()(state.periods))
                }
                // Both the optimized boundary and its rows belong to this transaction.
                val activity = dailyPerformance(throughDate, includeWeeklyActivity = true).first()
                JiveScoringSnapshot(activity, projections)
            }
        }.distinctUntilChanged()

    override fun observeDailyPerformance(
        throughDate: LocalDate
    ): Flow<List<DailyHabitPerformance>> =
        dailyPerformance(throughDate, includeWeeklyActivity = false)

    private fun dailyPerformance(
        throughDate: LocalDate,
        includeWeeklyActivity: Boolean
    ): Flow<List<DailyHabitPerformance>> {
        val throughEpochDay = throughDate.toEpochDay()
        return dao.observeJiveHistoryStartEpochDay(
            throughEpochDay = throughEpochDay,
            moodRollingWindowDays = scoringConfig.moodRollingWindowDays,
            weakEnergyThreshold = scoringConfig.weakEnergyThreshold,
            energyRecoveryThreshold = scoringConfig.energyRecoveryThreshold,
            exhaustedAfterWeakDays = scoringConfig.exhaustedAfterWeakDays,
            energyFullRecoveryDays = scoringConfig.energyFullRecoveryDays,
            sleepinessRecoveryThreshold = scoringConfig.sleepinessRecoveryThreshold,
            sleepingAfterInactiveDays = scoringConfig.sleepingAfterInactiveDays,
            sleepinessFullRecoveryDays = scoringConfig.sleepinessFullRecoveryDays,
            includeWeeklyActivity = includeWeeklyActivity
        ).combine(database.invalidationTracker.createFlow("habits")) { startEpochDay, _ ->
            // A new habit can commit without any planned day to invalidate the history tables.
            startEpochDay
        }.flatMapLatest { startEpochDay ->
            dao.observeDailyPerformance(
                fromEpochDay = startEpochDay ?: Long.MIN_VALUE,
                throughEpochDay = throughEpochDay,
                includeWeeklyActivity = includeWeeklyActivity
            )
        }.map { rows -> rows.map { row -> row.toDomain() } }
    }

    override fun observeCompletedDates(
        habitId: String,
        fromDate: LocalDate,
        throughDate: LocalDate
    ): Flow<List<LocalDate>> =
        dao.observeCompletedEpochDays(habitId, fromDate.toEpochDay(), throughDate.toEpochDay())
            .distinctUntilChanged()
            .map { dates -> dates.map(LocalDate::ofEpochDay) }

    override suspend fun scheduleHabit(habitId: String, dates: Set<LocalDate>) {
        require(habitId.isNotBlank()) { "Habit id cannot be blank" }
        dao.insertSchedules(
            dates.map { date -> HabitScheduleEntity(habitId, date.toEpochDay()) }
        )
    }

    override suspend fun setHabitCompleted(habitId: String, date: LocalDate, completed: Boolean) =
        setCompletion(habitId, date, completed, materializeSchedule = false)

    override suspend fun setHabitCompletedWithSchedule(
        habitId: String,
        date: LocalDate,
        completed: Boolean,
        cycleId: String?
    ) = setCompletion(habitId, date, completed, materializeSchedule = true, cycleId = cycleId)

    private suspend fun setCompletion(
        habitId: String,
        date: LocalDate,
        completed: Boolean,
        materializeSchedule: Boolean,
        cycleId: String? = null
    ) {
        require(habitId.isNotBlank()) { "Habit id cannot be blank" }
        val changed = database.withTransaction {
            val instant = clock.instant()
            val today = instant.atZone(clock.zone).toLocalDate()
            val entity = database.habitDao().getById(habitId)
            val habit = entity?.toDomain()
            val cycle = cycleForCompletion(habitId, cycleId)
            val observedThrough = cycle?.let {
                database.habitPeriodDao().observedThrough(it.id)?.let(LocalDate::ofEpochDay)
            }
            val epochDay = date.toEpochDay()
            val progress = if (materializeSchedule && entity != null && habit != null) {
                HabitScheduleProgress(habit, LocalDate.ofEpochDay(entity.scheduledThroughEpochDay))
                    .takeIf {
                        it.scheduledThrough < date && habit.schedule !is HabitSchedule.WeeklyTarget
                    }
            } else {
                null
            }
            val rejection = completionRejection(
                habit,
                cycle,
                date,
                today,
                observedThrough,
                hasPlan = progress != null || dao.hasPlannedDate(habitId, epochDay)
            )
            if (rejection != null) throw HabitOperationException.CompletionRejected(rejection)
            if (progress != null) materializeScheduleThrough(progress, date)

            val periods = HabitPeriodPersistence(database, pointsPolicy, instant)
            if (cycle != null) periods.refresh(cycle.id, today)
            val completionChanged = dao.writeHabitCompletion(habitId, epochDay, completed)
            if (completionChanged && cycle != null) {
                periods.refresh(cycle.id, today, correctedDate = date)
            }
            completionChanged
        }
        if (changed && completed) {
            completionEvents.notifyCompletion()
        }
    }

    private suspend fun cycleForCompletion(habitId: String, cycleId: String?): HabitCycle? {
        val cycles = database.habitCycleDao()
        // The habit-only path also serves legacy records that have no Room v9 cycle.
        if (cycleId == null) return cycles.getCycle(habitId)?.toDomain()
        return cycles.getById(cycleId)?.takeIf { it.cycle.habitId == habitId }?.toDomain()
            ?: throw HabitOperationException.CompletionRejected(HabitCompletionRejection.NOT_FOUND)
    }

    private suspend fun materializeScheduleThrough(
        progress: HabitScheduleProgress,
        throughDate: LocalDate
    ) {
        var batch = progress
        while (batch.scheduledThrough < throughDate) {
            val batchEnd = batch.nextBatchEnd(throughDate)
            scheduleHabit(batch.habit.id, batch.plannedDatesThrough(batchEnd))
            batch = batch.copy(scheduledThrough = batchEnd)
        }
        database.habitDao().updateScheduleProgress(progress.habit.id, throughDate.toEpochDay())
    }

    override suspend fun recordDailyCheckIn(date: LocalDate) {
        dao.recordDailyCheckIn(date.toEpochDay())
    }
}
