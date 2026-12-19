package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.repository.HabitHistoryRepository
import java.time.LocalDate
import javax.inject.Inject

class SetHabitCompletionUseCase @Inject constructor(private val history: HabitHistoryRepository) {
    suspend operator fun invoke(
        habitId: String,
        date: LocalDate,
        completed: Boolean,
        cycleId: String? = null
    ) {
        history.setHabitCompletedWithSchedule(habitId, date, completed, cycleId)
    }
}
