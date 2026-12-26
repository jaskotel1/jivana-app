package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.uniccomj.jivana.data.local.entity.OnboardingEntity

@Dao
interface OnboardingDao {
    @Query("SELECT * FROM onboarding WHERE id = 0")
    suspend fun read(): OnboardingEntity?

    @Upsert
    suspend fun write(record: OnboardingEntity)

    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM habits)
            OR EXISTS(SELECT 1 FROM habit_schedules)
            OR EXISTS(SELECT 1 FROM habit_completions)
            OR EXISTS(SELECT 1 FROM habit_day_interactions)
            OR EXISTS(SELECT 1 FROM profile_active_dates)
        """
    )
    suspend fun hasPriorActivity(): Boolean
}
