package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.uniccomj.jivana.data.local.entity.CycleContinuationRequestEntity
import com.uniccomj.jivana.data.local.entity.CycleEaseRatingEntity
import com.uniccomj.jivana.data.local.entity.CycleFinalizationEntity
import com.uniccomj.jivana.data.local.entity.HabitCycleEntity
import com.uniccomj.jivana.data.local.entity.HabitCyclePauseEntity
import kotlinx.coroutines.flow.Flow

data class HabitCycleWithPauses(
    @Embedded val cycle: HabitCycleEntity,
    @Relation(parentColumn = "id", entityColumn = "cycleId") val pauses: List<HabitCyclePauseEntity>
)

data class CompletedCycleRow(
    val cycleId: String,
    val habitName: String,
    val startEpochDay: Long,
    val lastActiveEpochDay: Long
)

@Dao
@Suppress("TooManyFunctions") // Keep lifecycle queries and their one Room relation together.
interface HabitCycleDao {
    @Transaction
    @Query(
        """
        SELECT * FROM habit_cycles WHERE startEpochDay <= :throughEpochDay
        AND (closedThroughEpochDay IS NULL OR closedThroughEpochDay >= :fromEpochDay)
        """
    )
    suspend fun calendarsInWindow(
        fromEpochDay: Long,
        throughEpochDay: Long
    ): List<HabitCycleWithPauses>

    @Transaction
    @Query("SELECT * FROM habit_cycles WHERE id = :id")
    suspend fun getById(id: String): HabitCycleWithPauses?

    @Insert
    suspend fun insert(cycle: HabitCycleEntity)

    @Insert
    suspend fun insertPause(pause: HabitCyclePauseEntity)

    @Query(
        """
        UPDATE habit_cycle_pauses SET resumeEpochDay = :resumeEpochDay
        WHERE cycleId = :cycleId AND startEpochDay = :startEpochDay AND resumeEpochDay IS NULL
        """
    )
    suspend fun closePause(cycleId: String, startEpochDay: Long, resumeEpochDay: Long)

    @Query(
        """
        SELECT EXISTS (
            SELECT 1 FROM cycle_completions WHERE cycleId = :cycleId AND dateEpochDay >= :epochDay
        )
        """
    )
    suspend fun hasCompletionOnOrAfter(cycleId: String, epochDay: Long): Boolean

    @Transaction
    @Query(
        "SELECT * FROM habit_cycles WHERE habitId = :habitId ORDER BY startEpochDay DESC, id LIMIT 1"
    )
    suspend fun getLatestCycle(habitId: String): HabitCycleWithPauses?

    @Transaction
    @Query(
        "SELECT * FROM habit_cycles WHERE habitId = :habitId ORDER BY startEpochDay DESC, id LIMIT 1"
    )
    fun observeCycle(habitId: String): Flow<HabitCycleWithPauses?>

    @Transaction
    @Query("SELECT * FROM habit_cycles WHERE habitId = :habitId ORDER BY startEpochDay DESC, id")
    fun observeHistory(habitId: String): Flow<List<HabitCycleWithPauses>>

    @Transaction
    @Query("SELECT * FROM habit_cycles WHERE habitId = :habitId ORDER BY startEpochDay, id LIMIT 1")
    suspend fun getFirstCycle(habitId: String): HabitCycleWithPauses?

    @Query("SELECT COUNT(*) FROM habit_cycles WHERE habitId = :habitId")
    suspend fun countForHabit(habitId: String): Int

    @Query(
        """
        UPDATE habit_cycles
        SET archivedEpochDay = :epochDay, closedThroughEpochDay = :epochDay, openSlot = NULL
        WHERE id = :cycleId AND openSlot = 1
        """
    )
    suspend fun archive(cycleId: String, epochDay: Long)

    @Query(
        """
        UPDATE habit_cycles SET closedThroughEpochDay = :epochDay, openSlot = NULL
        WHERE id = :cycleId
        """
    )
    suspend fun close(cycleId: String, epochDay: Long)

    @Query("UPDATE habit_cycles SET scheduledThroughEpochDay = :epochDay WHERE id = :cycleId")
    suspend fun updateScheduleProgress(cycleId: String, epochDay: Long)

    @Query("SELECT * FROM cycle_finalizations WHERE cycleId = :cycleId")
    suspend fun finalization(cycleId: String): CycleFinalizationEntity?

    @Query("SELECT * FROM cycle_finalizations")
    suspend fun allFinalizations(): List<CycleFinalizationEntity>

    @Query(
        """
        SELECT c.id AS cycleId, h.name AS habitName, c.startEpochDay, f.lastActiveEpochDay
        FROM cycle_finalizations f
        JOIN habit_cycles c ON c.id = f.cycleId
        JOIN habits h ON h.id = c.habitId
        ORDER BY f.lastActiveEpochDay DESC, c.id
        """
    )
    fun observeCompletedCycles(): Flow<List<CompletedCycleRow>>

    @Query("SELECT rating FROM cycle_ease_ratings WHERE cycleId = :cycleId")
    suspend fun easeRating(cycleId: String): String?

    @Insert
    suspend fun insertEaseRating(rating: CycleEaseRatingEntity)

    @Insert
    suspend fun insertFinalization(finalization: CycleFinalizationEntity)

    @Query("SELECT * FROM habit_cycles WHERE predecessorCycleId = :cycleId")
    suspend fun successor(cycleId: String): HabitCycleEntity?

    @Insert
    suspend fun insertContinuationRequest(request: CycleContinuationRequestEntity)

    @Query("SELECT * FROM cycle_continuation_requests WHERE requestId = :requestId")
    suspend fun continuationRequest(requestId: String): CycleContinuationRequestEntity?
}
