package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.CyclePointsSnapshot
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface CyclePointsRepository {
    /** Reconstructs from saved period results on first access, then follows explicit revisions. */
    fun observe(cycleId: String, throughDate: LocalDate): Flow<CyclePointsSnapshot>

    suspend fun synchronize(cycleId: String, throughDate: LocalDate)

    /** A reset request ID remains idempotent even after later awards. */
    suspend fun reset(cycleId: String, requestId: String, throughDate: LocalDate)
}

enum class CyclePointsRejection { UNKNOWN_CYCLE, RESET_REQUEST_CONFLICT, FINALIZED_CYCLE }

class CyclePointsException(val reason: CyclePointsRejection) : IllegalArgumentException(reason.name)
