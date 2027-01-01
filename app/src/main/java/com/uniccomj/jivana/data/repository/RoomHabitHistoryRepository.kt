package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CycleScheduleEntity
import com.uniccomj.jivana.data.local.entity.HabitScheduleEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.AchievementOrigin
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
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.CalculateFailureRecoveryUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions") // Includes compatibility entry points for pre-cycle history.
class RoomHabitHistoryRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val scoringConfig: JiveScoringConfig,
    private val completionEvents: HabitCompletionEvents,
    private val clock: Clock,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy(),
    private val time: BusinessTime = BusinessTime(clock)
) : HabitHistoryRepository {
    private val dao get() = database.habitHistoryDao()

    override fun observeJiveScoringSnapshot(throughDate: LocalDate): Flow<JiveScoringSnapshot> =
        database.invalidationTracker.createFlow(
            "habits", "habit_cycles", "habit_cycle_pauses", "habit_schedules",
            "habit_completions", "cycle_completions", "cycle_schedules",
            "habit_day_interactions", "habit_skip_changes",
            "habit_periods", "habit_cycle_observations"
        ).map {
            database.withBusinessTime(time) {
                val now = clock.instant()
                val today = now.atZone(clock.zone).toLocalDate()
                val cycleDao = database.habitCycleDao()
                val ids = database.habitDao().getActiveIds().mapNotNull { habitId ->
                    cycleDao.getLatestCycle(habitId)?.cycle?.id
                }
                val states = HabitPeriodPersistence(database, pointsPolicy, now).refreshAll(
                    ids,
                    minOf(throughDate, today),
                    attestClosure = throughDate >= today
                )
                val projections = states.values.map { state ->
                    val cycle = checkNotNull(cycleDao.getById(state.cycleId)).toDomain()
                    JiveCycleCondition(cycle, CalculateFailureRecoveryUseCase()(state.periods))
                }
                // Both the optimized boundary and its rows belong to this transaction.
                val activity = readJiveActivity(throughDate)
                JiveScoringSnapshot(activity, projections)
            }
        }.distinctUntilChanged()

    internal suspend fun readJiveActivity(throughDate: LocalDate): List<DailyHabitPerformance> =
        dailyPerformance(throughDate, includeWeeklyActivity = true).first()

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
        dao.observeHabitCompletedEpochDays(habitId, fromDate.toEpochDay(), throughDate.toEpochDay())
            .asLocalDates()

    override fun observeCycleCompletedDates(
        cycleId: String,
        fromDate: LocalDate,
        throughDate: LocalDate
    ): Flow<List<LocalDate>> =
        dao.observeCycleCompletedEpochDays(cycleId, fromDate.toEpochDay(), throughDate.toEpochDay())
            .asLocalDates()

    override fun observeLegacyCompletedDates(
        habitId: String,
        fromDate: LocalDate,
        throughDate: LocalDate
    ): Flow<List<LocalDate>> = dao.observeLegacyCompletedEpochDays(
        habitId,
        fromDate.toEpochDay(),
        throughDate.toEpochDay()
    )
        .asLocalDates()

    private fun Flow<List<Long>>.asLocalDates(): Flow<List<LocalDate>> =
        distinctUntilChanged().map { dates -> dates.map(LocalDate::ofEpochDay) }

    override suspend fun scheduleHabit(habitId: String, dates: Set<LocalDate>) {
        require(habitId.isNotBlank()) { "Habit id cannot be blank" }
        database.withTransaction {
            val cycle = cycleForCompletion(habitId, null)
            if (cycle == null) {
                dao.insertSchedules(dates.map { HabitScheduleEntity(habitId, it.toEpochDay()) })
            } else if (cycle.closedThrough == null) {
                dao.insertCycleSchedules(
                    dates.filter {
                        it in cycle.calendar.activeDates &&
                            cycle.schedule.isPlannedOn(it.dayOfWeek)
                    }
                        .map { CycleScheduleEntity(cycle.id, it.toEpochDay()) }
                )
            }
        }
    }

    override suspend fun setHabitCompleted(habitId: String, date: LocalDate, completed: Boolean) =
        setCompletion(habitId, date, completed, materializeSchedule = false)

    override suspend fun setHabitCompletedWithSchedule(
        habitId: String,
        date: LocalDate,
        completed: Boolean,
        cycleId: String?
    ) = setCompletion(habitId, date, completed, materializeSchedule = true, cycleId = cycleId)

    /** The caller owns commit and supplies the same time used to verify the card. */
    internal suspend fun setCardCompletion(
        habitId: String,
        cycleId: String,
        date: LocalDate,
        completed: Boolean,
        verifiedAt: ZonedDateTime
    ): Boolean = writeCompletion(habitId, date, completed, true, cycleId, verifiedAt) && completed

    private suspend fun setCompletion(
        habitId: String,
        date: LocalDate,
        completed: Boolean,
        materializeSchedule: Boolean,
        cycleId: String? = null
    ) {
        val changed = writeCompletion(habitId, date, completed, materializeSchedule, cycleId)
        if (changed && completed) completionEvents.notifyCompletion()
    }

    private suspend fun writeCompletion(
        habitId: String,
        date: LocalDate,
        completed: Boolean,
        materializeSchedule: Boolean,
        cycleId: String?,
        verifiedAt: ZonedDateTime? = null
    ): Boolean {
        require(habitId.isNotBlank()) { "Habit id cannot be blank" }
        return database.withTransaction {
            val now = verifiedAt ?: ZonedDateTime.now(clock)
            val instant = now.toInstant()
            val today = now.toLocalDate()
            val entity = database.habitDao().getById(habitId)
            val cycle = cycleForCompletion(habitId, cycleId)
            val habit = entity?.toDomain()?.let {
                if (cycle == null) it else it.copy(schedule = cycle.schedule)
            }
            val observedThrough = cycle?.let {
                database.habitPeriodDao().observedThrough(it.id)?.let(LocalDate::ofEpochDay)
            }
            val epochDay = date.toEpochDay()
            val progress = if (cycle == null && materializeSchedule) {
                entity?.let {
                    HabitScheduleProgress(
                        it.toDomain(),
                        LocalDate.ofEpochDay(it.scheduledThroughEpochDay)
                    )
                        .takeIf { batch ->
                            batch.scheduledThrough < date &&
                                batch.habit.schedule !is HabitSchedule.WeeklyTarget
                        }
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
                hasPlan = progress != null || hasPlan(habitId, cycle, epochDay, materializeSchedule)
            )
            if (rejection != null) throw HabitOperationException.CompletionRejected(rejection)
            if (progress != null) materializeScheduleThrough(progress, date)
            val changed = if (cycle == null) {
                dao.writeHabitCompletion(habitId, epochDay, completed)
            } else {
                writeCycleCompletion(cycle, date, completed, today, instant, materializeSchedule)
            }
            if (changed) {
                updateAchievementSource(habitId, cycle?.id, date, completed, verifiedAt, now)
            }
            changed
        }
    }

    private suspend fun updateAchievementSource(
        habitId: String,
        cycleId: String?,
        date: LocalDate,
        completed: Boolean,
        verifiedAt: ZonedDateTime?,
        now: ZonedDateTime
    ) {
        val key = achievementExecutionKey(habitId, cycleId, date)
        if (!completed) {
            database.achievementDao().removeSource(key)
            return
        }
        val origin = if (verifiedAt != null && date == now.toLocalDate()) {
            AchievementOrigin.LIVE
        } else {
            AchievementOrigin.CORRECTION
        }
        database.recordAchievementSource(key, now.toInstant(), origin)
    }

    private suspend fun hasPlan(
        habitId: String,
        cycle: HabitCycle?,
        epochDay: Long,
        materializeSchedule: Boolean
    ): Boolean = if (cycle == null) {
        dao.hasPlannedDate(habitId, epochDay)
    } else {
        materializeSchedule || dao.hasCyclePlan(cycle.id, epochDay)
    }

    private suspend fun cycleForCompletion(habitId: String, cycleId: String?): HabitCycle? {
        val cycles = database.habitCycleDao()
        if (cycleId == null && cycles.countForHabit(habitId) <= 1) {
            return cycles.getLatestCycle(habitId)?.toDomain()
        }
        if (cycleId == null) {
            throw HabitOperationException.CompletionRejected(HabitCompletionRejection.NOT_FOUND)
        }
        return cycles.getById(cycleId)?.takeIf { it.cycle.habitId == habitId }?.toDomain()
            ?: throw HabitOperationException.CompletionRejected(HabitCompletionRejection.NOT_FOUND)
    }

    private suspend fun writeCycleCompletion(
        cycle: HabitCycle,
        date: LocalDate,
        completed: Boolean,
        today: LocalDate,
        instant: java.time.Instant,
        materializeSchedule: Boolean
    ): Boolean {
        if (materializeSchedule) database.materializeCyclePlans(cycle, date)
        val periods = HabitPeriodPersistence(database, pointsPolicy, instant)
        periods.refresh(cycle.id, today, attestClosure = date == today && completed)
        val changed = dao.writeCycleCompletion(cycle.id, date.toEpochDay(), completed)
        if (changed) periods.refresh(cycle.id, today, correctedDate = date)
        return changed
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
