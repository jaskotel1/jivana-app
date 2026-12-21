package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.repository.HabitHistoryRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.time.DeviceClock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class ObserveJiveConditionUseCase(
    private val habitHistoryRepository: HabitHistoryRepository,
    private val scorer: JiveConditionScorer,
    private val ensureHabitSchedules: EnsureHabitSchedulesUseCase,
    private val time: BusinessTime = BusinessTime(DeviceClock())
) {
    private val periodAdapter = JivePeriodConditionAdapter(scorer)
    operator fun invoke(throughDate: LocalDate): Flow<JiveCondition> = flow {
        time.write { ensureHabitSchedules(throughDate) }
        emitAll(
            habitHistoryRepository.observeJiveScoringSnapshot(throughDate)
                .map { snapshot ->
                    // A creation started before midnight may commit after the day refresh.
                    // If it introduced overdue progress, reload after catching up before scoring.
                    if (time.write { ensureHabitSchedules(throughDate) }) {
                        habitHistoryRepository.observeJiveScoringSnapshot(throughDate).first()
                    } else {
                        snapshot
                    }
                }
                .map { snapshot ->
                    periodAdapter.apply(
                        scorer.score(snapshot.activity),
                        snapshot.cycles,
                        throughDate
                    )
                }
                .distinctUntilChanged()
        )
    }
}
