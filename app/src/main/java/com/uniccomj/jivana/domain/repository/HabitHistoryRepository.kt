package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.DailyHabitPerformance
import com.uniccomj.jivana.domain.model.JiveScoringSnapshot
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface HabitHistoryRepository {
    fun observeDailyPerformance(throughDate: LocalDate): Flow<List<DailyHabitPerformance>>

    /** Implementations with period persistence must read both signals atomically. */
    fun observeJiveScoringSnapshot(throughDate: LocalDate): Flow<JiveScoringSnapshot> =
        observeDailyPerformance(throughDate).map { JiveScoringSnapshot(it) }

    /** Habit-wide history, including unattributed legacy entries. Use the cycle read for progress. */
    fun observeCompletedDates(
        habitId: String,
        fromDate: LocalDate,
        throughDate: LocalDate
    ): Flow<List<LocalDate>>

    /** Emits only dates owned by this cycle, in ascending order with both bounds included. */
    fun observeCycleCompletedDates(
        cycleId: String,
        fromDate: LocalDate,
        throughDate: LocalDate
    ): Flow<List<LocalDate>>

    /** Emits unattributed historical dates for this habit, including both bounds. */
    fun observeLegacyCompletedDates(
        habitId: String,
        fromDate: LocalDate,
        throughDate: LocalDate
    ): Flow<List<LocalDate>>

    suspend fun scheduleHabit(habitId: String, dates: Set<LocalDate>)

    /** Sets the desired state for a local date. Repeating the same state is safe. */
    suspend fun setHabitCompleted(habitId: String, date: LocalDate, completed: Boolean)

    /** Sets completion and materializes missing eligible plans. A supplied cycle must own the write. */
    suspend fun setHabitCompletedWithSchedule(
        habitId: String,
        date: LocalDate,
        completed: Boolean,
        cycleId: String? = null
    ) {
        if (cycleId != null) {
            throw HabitOperationException.CompletionRejected(HabitCompletionRejection.NOT_FOUND)
        }
        setHabitCompleted(habitId, date, completed)
    }

    suspend fun recordDailyCheckIn(date: LocalDate)
}
