package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.repository.HabitCycleRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
class TrackHabitCycleUseCase @Inject constructor(
    private val cycles: HabitCycleRepository,
    private val clock: Clock
) {
    fun observeProgress(habitId: String, dates: Flow<LocalDate>): Flow<HabitCycleState?> =
        dates.flatMapLatest { cycles.observeProgress(habitId, it) }

    suspend fun start(habitId: String) {
        cycles.startFirstCycle(habitId, LocalDate.now(clock))
    }

    suspend fun pause(habitId: String, cycleId: String? = null) =
        cycles.pause(habitId, LocalDate.now(clock), cycleId)

    suspend fun resume(habitId: String, pauseStart: LocalDate, cycleId: String? = null) =
        cycles.resume(habitId, pauseStart, LocalDate.now(clock), cycleId)
}
