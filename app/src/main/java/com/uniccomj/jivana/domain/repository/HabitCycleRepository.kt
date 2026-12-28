package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.CompletedCycleEntry
import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.domain.model.HabitCycleState
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions") // Lifecycle operations share the same identity and date boundaries.
interface HabitCycleRepository {
    /** The cycle remains readable by habit ID after completion or archival. */
    fun observeCycle(habitId: String): Flow<HabitCycle?>

    fun observeProgress(habitId: String, onDate: LocalDate): Flow<HabitCycleState?>

    fun observeHistory(habitId: String): Flow<List<HabitCycle>>

    suspend fun readCycleResult(cycleId: String): HabitCycleResult?

    fun observeCompletedCycles(): Flow<List<CompletedCycleEntry>>

    suspend fun saveEaseRating(habitId: String, cycleId: String, rating: CycleEaseRating)

    suspend fun archiveCompletedCycle(habitId: String, cycleId: String)

    suspend fun archiveCycle(habitId: String, cycleId: String)

    suspend fun continueHabit(
        habitId: String,
        previousCycleId: String,
        startDate: LocalDate,
        requestId: String
    ): HabitCycle

    /** Explicit opt-in for an existing habit. A retry returns the original cycle. */
    suspend fun startFirstCycle(habitId: String, onDate: LocalDate): HabitCycle

    /** Starts a pause on the given current local date. Repeated starts are idempotent. */
    suspend fun pause(habitId: String, onDate: LocalDate, cycleId: String? = null)

    /** Closes only the interval the caller observed, keeping later intervals safe from retries. */
    suspend fun resume(
        habitId: String,
        pauseStart: LocalDate,
        onDate: LocalDate,
        cycleId: String? = null
    )
}

enum class CycleContinuationRejection { STALE_SOURCE, NOT_FINALIZED, START_DATE, REQUEST_CONFLICT }

class CycleContinuationException(val reason: CycleContinuationRejection) :
    IllegalArgumentException(reason.name)
