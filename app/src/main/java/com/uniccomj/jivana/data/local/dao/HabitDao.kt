package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.uniccomj.jivana.data.local.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
@Suppress("TooManyFunctions") // These queries intentionally share the habit table and ordering.
abstract class HabitDao {
    @Transaction
    open suspend fun insert(habit: HabitEntity) {
        insertWithOrder(habit.copy(creationOrder = lastCreationOrder() + 1))
    }

    @Insert
    protected abstract suspend fun insertWithOrder(habit: HabitEntity)

    @Query("SELECT COALESCE(MAX(creationOrder), 0) FROM habits")
    protected abstract suspend fun lastCreationOrder(): Long

    @Query("SELECT * FROM habits WHERE id = :id")
    abstract suspend fun getById(id: String): HabitEntity?

    @Query("SELECT COUNT(*) FROM habits WHERE archivedAtEpochMillis IS NULL")
    abstract suspend fun countActive(): Int

    @Query("SELECT id FROM habits WHERE archivedAtEpochMillis IS NULL")
    abstract suspend fun getActiveIds(): List<String>

    @Query("SELECT * FROM habits WHERE archivedAtEpochMillis IS NULL ORDER BY creationOrder, id")
    abstract suspend fun getActiveInCreationOrder(): List<HabitEntity>

    @Query("SELECT * FROM habits ORDER BY creationOrder, id")
    abstract suspend fun allInCreationOrder(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE archivedAtEpochMillis IS NULL ORDER BY startEpochDay, id")
    abstract fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query(
        """
        UPDATE habits SET archivedAtEpochMillis = :archivedAt
        WHERE id = :id AND archivedAtEpochMillis IS NULL
        """
    )
    abstract suspend fun archive(id: String, archivedAt: Long)

    @Query(
        """
        SELECT * FROM habits
        WHERE archivedAtEpochMillis IS NULL
          AND scheduleType != 'WEEKLY_TARGET'
          AND scheduledThroughEpochDay < :throughEpochDay
        """
    )
    abstract suspend fun getPendingSchedules(throughEpochDay: Long): List<HabitEntity>

    @Query("UPDATE habits SET scheduledThroughEpochDay = :throughEpochDay WHERE id = :id")
    abstract suspend fun updateScheduleProgress(id: String, throughEpochDay: Long)
}
