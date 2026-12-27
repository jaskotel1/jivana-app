package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.domain.repository.HabitCycleRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import java.time.LocalDate
import javax.inject.Inject

class ManageCompletedCycleUseCase @Inject constructor(
    private val cycles: HabitCycleRepository,
    private val time: BusinessTime
) {
    fun observeHistory() = cycles.observeCompletedCycles()

    suspend fun read(cycleId: String) = time.write { cycles.readCycleResult(cycleId) }

    suspend fun continueCycle(cycle: HabitCycleResult, date: LocalDate, requestId: String) =
        time.write {
            cycles.continueHabit(cycle.cycle.habitId, cycle.cycle.id, date, requestId)
        }

    suspend fun saveRating(cycle: HabitCycleResult, rating: CycleEaseRating) = time.write {
        cycles.saveEaseRating(cycle.cycle.habitId, cycle.cycle.id, rating)
    }

    suspend fun archive(cycle: HabitCycleResult) = time.write {
        cycles.archiveCompletedCycle(cycle.cycle.habitId, cycle.cycle.id)
    }
}
