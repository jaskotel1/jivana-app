package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.repository.HabitRepository
import java.time.Clock
import java.time.LocalDate

class EnsureHabitSchedulesUseCase(
    private val repository: HabitRepository,
    private val clock: Clock,
    private val capacity: HabitCapacityRepository? = null
) {
    /** Returns whether unfinished progress was found, including work committed by another caller. */
    suspend operator fun invoke(throughDate: LocalDate = LocalDate.now(clock)): Boolean {
        capacity?.refresh()
        return materializeSchedules { minOf(throughDate, LocalDate.now(clock)) }
    }

    internal suspend fun ensureOnDate(throughDate: LocalDate): Boolean =
        materializeSchedules { throughDate }

    private suspend fun materializeSchedules(throughDate: () -> LocalDate): Boolean {
        var hadPendingSchedules = false
        do {
            val pending = repository.getPendingSchedules(throughDate())
            if (pending.isNotEmpty()) hadPendingSchedules = true
            for (progress in pending) {
                // Bounded transactions also allow cancellation during a long absence.
                val batchEnd = progress.nextBatchEnd(throughDate())
                if (batchEnd <= progress.scheduledThrough) continue
                repository.advanceSchedule(
                    progress,
                    batchEnd,
                    progress.plannedDatesThrough(batchEnd)
                )
            }
        } while (pending.isNotEmpty())
        return hadPendingSchedules
    }
}
