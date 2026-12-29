package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.HabitProgress
import com.uniccomj.jivana.domain.model.ProgressSelection
import kotlinx.coroutines.flow.Flow

internal interface HabitProgressRepository {
    fun observe(selection: ProgressSelection, preferredHabit: String?): Flow<HabitProgress>
}
