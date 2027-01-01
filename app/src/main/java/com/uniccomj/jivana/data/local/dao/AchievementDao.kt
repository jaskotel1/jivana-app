package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.uniccomj.jivana.data.local.entity.AchievementClosureEntity
import com.uniccomj.jivana.data.local.entity.AchievementHomePresentationEntity
import com.uniccomj.jivana.data.local.entity.AchievementRecordEntity
import com.uniccomj.jivana.data.local.entity.AchievementSourceEntity
import com.uniccomj.jivana.data.local.entity.CycleCompletionEntity
import com.uniccomj.jivana.data.local.entity.HabitCompletionEntity
import com.uniccomj.jivana.data.local.entity.HabitPeriodEntity
import kotlinx.coroutines.flow.Flow

@Dao
@Suppress("TooManyFunctions")
interface AchievementDao {
    @Query("SELECT * FROM achievement_records WHERE profileId = :profile")
    suspend fun records(profile: String): List<AchievementRecordEntity>

    @Upsert
    suspend fun save(records: List<AchievementRecordEntity>)

    @Query(
        """
        DELETE FROM achievement_records
        WHERE profileId = :profile AND badgeId = :badge AND scopeKey = :scope AND earnedAt IS NULL
        """
    )
    suspend fun discardCandidate(profile: String, badge: String, scope: String)

    @Query("SELECT * FROM achievement_closure WHERE profileId = :profile")
    suspend fun closure(profile: String): AchievementClosureEntity?

    @Upsert
    suspend fun saveClosure(closure: AchievementClosureEntity)

    @Query("SELECT * FROM achievement_home_presentations WHERE profileId = :profile")
    suspend fun homePresentations(profile: String): List<AchievementHomePresentationEntity>

    @Upsert
    suspend fun markHomePresented(presentation: AchievementHomePresentationEntity)

    @Query("SELECT * FROM achievement_sources")
    suspend fun sources(): List<AchievementSourceEntity>

    @Upsert
    suspend fun saveSource(source: AchievementSourceEntity)

    @Query("DELETE FROM achievement_sources WHERE sourceKey = :sourceKey")
    suspend fun removeSource(sourceKey: String)

    @Query("SELECT * FROM cycle_completions")
    suspend fun executions(): List<CycleCompletionEntity>

    @Query(
        """
        SELECT execution.* FROM habit_completions AS execution
        JOIN habits AS habit ON habit.id = execution.habitId
        WHERE execution.dateEpochDay >= habit.startEpochDay
        AND (habit.scheduleType = 'WEEKLY_TARGET' OR EXISTS (
            SELECT 1 FROM habit_schedules AS scheduled
            WHERE scheduled.habitId = execution.habitId AND scheduled.dateEpochDay = execution.dateEpochDay
        ))
        """
    )
    suspend fun legacyExecutions(): List<HabitCompletionEntity>

    @Query("SELECT * FROM habit_periods")
    suspend fun periods(): List<HabitPeriodEntity>

    @Query(
        """
        UPDATE achievement_records SET homeNotice = 0
        WHERE profileId = :profile AND badgeId = :badge AND scopeKey = :scope
        """
    )
    suspend fun acknowledgeHome(profile: String, badge: String, scope: String)

    @Query(
        """
        UPDATE achievement_records SET newGrant = 0
        WHERE profileId = :profile AND badgeId = :badge AND scopeKey = :scope
        """
    )
    suspend fun acknowledgeCollection(profile: String, badge: String, scope: String)

    @Query(
        """
        SELECT * FROM achievement_records WHERE profileId = :profile AND celebrationPending = 1
        ORDER BY earnedAt, badgeId, scopeKey
        """
    )
    fun observeCelebrations(profile: String): Flow<List<AchievementRecordEntity>>

    @Query(
        """
        UPDATE achievement_records SET celebrationPending = 0
        WHERE profileId = :profile AND badgeId = :badge AND scopeKey = :scope
        """
    )
    suspend fun acknowledgeCelebration(profile: String, badge: String, scope: String)
}
