package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.repository.FailureRecoveryRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveFailureRecoveryUseCase @Inject constructor(
    private val repository: FailureRecoveryRepository
) {
    operator fun invoke(cycleId: String, dates: Flow<LocalDate>) =
        dates.flatMapLatest { repository.observe(cycleId, it) }
}
