package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.uniccomj.jivana.data.local.entity.HabitCycleObservationEntity
import com.uniccomj.jivana.data.local.entity.HabitPeriodEntity
import com.uniccomj.jivana.data.local.entity.HabitSkipChangeEntity

@Dao
interface HabitPeriodDao {
    @Query("SELECT * FROM habit_skip_changes WHERE cycleId = :cycleId ORDER BY sequence")
    suspend fun changes(cycleId: String): List<HabitSkipChangeEntity>

    @Query("SELECT * FROM habit_skip_changes WHERE requestId = :requestId")
    suspend fun request(requestId: String): HabitSkipChangeEntity?

    @Insert
    suspend fun insertChange(change: HabitSkipChangeEntity)

    @Query("SELECT * FROM habit_periods WHERE cycleId = :cycleId ORDER BY startEpochDay")
    suspend fun periods(cycleId: String): List<HabitPeriodEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPeriod(period: HabitPeriodEntity): Long

    @Update
    suspend fun correctPeriod(period: HabitPeriodEntity)

    @Query("SELECT throughEpochDay FROM habit_cycle_observations WHERE cycleId = :cycleId")
    suspend fun observedThrough(cycleId: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordObservation(observation: HabitCycleObservationEntity)

    @Query(
        """
        SELECT dateEpochDay FROM habit_completions
        WHERE habitId = :habitId AND dateEpochDay BETWEEN :fromEpochDay AND :throughEpochDay
        UNION
        SELECT entry.dateEpochDay FROM cycle_completions AS entry
        JOIN habit_cycles AS cycle ON cycle.id = entry.cycleId
        WHERE cycle.habitId = :habitId AND entry.dateEpochDay BETWEEN :fromEpochDay AND :throughEpochDay
        ORDER BY dateEpochDay
        """
    )
    suspend fun completedDates(
        habitId: String,
        fromEpochDay: Long,
        throughEpochDay: Long
    ): List<Long>
}
