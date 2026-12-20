package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import kotlinx.coroutines.flow.Flow

interface HabitCapacityRepository {
    /** A committed snapshot for Home and cycle completion. Observing never acknowledges a grant. */
    fun observe(): Flow<HabitCapacity>

    suspend fun refresh(): HabitCapacity

    suspend fun acknowledgePresented(grants: Set<HabitSlotGrantId>)
}
