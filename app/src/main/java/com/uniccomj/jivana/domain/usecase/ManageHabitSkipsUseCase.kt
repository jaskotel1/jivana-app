package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.repository.HabitSkipRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
class ManageHabitSkipsUseCase @Inject constructor(
    private val repository: HabitSkipRepository,
    private val clock: Clock
) {
    fun observe(habitId: String, dates: Flow<LocalDate>) =
        dates.flatMapLatest { repository.observe(habitId, it) }

    suspend fun setSkip(skip: HabitSkip, enabled: Boolean, requestId: String) =
        repository.setSkip(skip, enabled, requestId, LocalDate.now(clock))
}
