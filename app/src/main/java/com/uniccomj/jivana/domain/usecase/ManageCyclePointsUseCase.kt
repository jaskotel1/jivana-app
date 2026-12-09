package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.repository.CyclePointsRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
class ManageCyclePointsUseCase @Inject constructor(
    private val repository: CyclePointsRepository,
    private val clock: Clock
) {
    fun observe(cycleId: String, dates: Flow<LocalDate>) =
        dates.flatMapLatest { repository.observe(cycleId, it) }

    suspend fun synchronize(cycleId: String) = repository.synchronize(cycleId, LocalDate.now(clock))

    suspend fun reset(cycleId: String, requestId: String) =
        repository.reset(cycleId, requestId, LocalDate.now(clock))
}
