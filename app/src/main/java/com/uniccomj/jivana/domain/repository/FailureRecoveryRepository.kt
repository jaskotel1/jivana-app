package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.FailureRecoverySnapshot
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface FailureRecoveryRepository {
    fun observe(cycleId: String, throughDate: LocalDate): Flow<FailureRecoverySnapshot>
}
