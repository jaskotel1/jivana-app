package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitSkipState
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface HabitSkipRepository {
    fun observe(habitId: String, onDate: LocalDate): Flow<HabitSkipState?>

    /** A request ID identifies the entire operation, including retries after subsequent corrections. */
    suspend fun setSkip(skip: HabitSkip, enabled: Boolean, requestId: String, onDate: LocalDate)
}

enum class HabitSkipRejection { INACTIVE_CYCLE, INELIGIBLE_PERIOD, LIMIT_REACHED, REQUEST_CONFLICT }

class HabitSkipException(val reason: HabitSkipRejection) : IllegalArgumentException(reason.name)
