package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.uniccomj.jivana.data.local.entity.HabitCompletionEntity
import com.uniccomj.jivana.data.local.entity.HabitDayInteractionEntity
import com.uniccomj.jivana.data.local.entity.HabitScheduleEntity
import kotlinx.coroutines.flow.Flow

private const val IsPausedDate = """
    EXISTS (
        SELECT 1 FROM habit_cycles AS cycle
        JOIN habit_cycle_pauses AS pause ON pause.cycleId = cycle.id
        WHERE cycle.habitId = schedule.habitId
          AND schedule.dateEpochDay >= pause.startEpochDay
          AND (pause.resumeEpochDay IS NULL OR schedule.dateEpochDay < pause.resumeEpochDay)
    )
"""

private const val IsNeutralSkippedDate = """
    EXISTS (
        SELECT 1 FROM habit_cycles AS skipCycle
        JOIN habit_skip_changes AS change ON change.cycleId = skipCycle.id
        JOIN habits AS skipHabit ON skipHabit.id = skipCycle.habitId
        WHERE skipCycle.habitId = schedule.habitId
          AND skipHabit.scheduleType != 'WEEKLY_TARGET'
          AND change.periodEpochDay = schedule.dateEpochDay
          AND change.enabled = 1
          AND NOT EXISTS (
              SELECT 1 FROM habit_skip_changes AS newer
              WHERE newer.cycleId = change.cycleId AND newer.periodEpochDay = change.periodEpochDay
                AND newer.unit = change.unit AND newer.sequence > change.sequence
          )
          AND NOT EXISTS (
              SELECT 1 FROM habit_completions AS actual
              WHERE actual.habitId = schedule.habitId AND actual.dateEpochDay = schedule.dateEpochDay
          )
    )
"""

// Weekly goals have no assigned weekdays. Only actual completions contribute activity;
// settling a week, Skip, and Resume never synthesize an execution or a daily obligation.
private const val ScoringDates = """
    scoring_dates AS (
        SELECT schedule.habitId, schedule.dateEpochDay FROM habit_schedules AS schedule
        LEFT JOIN habits AS habit ON habit.id = schedule.habitId
        WHERE NOT :includeWeeklyActivity
            OR habit.scheduleType IS NULL OR habit.scheduleType != 'WEEKLY_TARGET'
        UNION ALL
        SELECT completion.habitId, completion.dateEpochDay FROM habit_completions AS completion
        JOIN habits AS habit ON habit.id = completion.habitId
        WHERE :includeWeeklyActivity AND habit.scheduleType = 'WEEKLY_TARGET'
    )
"""

@Dao
abstract class HabitHistoryDao {
    @Query(
        """
        WITH $ScoringDates, daily AS (
            SELECT
                schedule.dateEpochDay AS dateEpochDay,
                COUNT(*) AS plannedHabitCount,
                SUM(CASE WHEN completion.habitId IS NULL THEN 0 ELSE 1 END)
                    AS completedHabitCount,
                MAX(CASE WHEN interaction.dateEpochDay IS NULL THEN 0 ELSE 1 END)
                    AS activityRecorded
            FROM scoring_dates AS schedule
            LEFT JOIN habit_completions AS completion
                ON completion.habitId = schedule.habitId
                AND completion.dateEpochDay = schedule.dateEpochDay
            LEFT JOIN habit_day_interactions AS interaction
                ON interaction.dateEpochDay = schedule.dateEpochDay
            WHERE schedule.dateEpochDay <= :throughEpochDay AND NOT $IsPausedDate
              AND NOT $IsNeutralSkippedDate
            GROUP BY schedule.dateEpochDay
        ),
        energy_boundary AS (
            SELECT MAX(candidate.dateEpochDay) AS startEpochDay
            FROM daily AS candidate
            WHERE (
                SELECT COUNT(*)
                FROM (
                    SELECT
                        subsequent.completedHabitCount,
                        subsequent.plannedHabitCount
                    FROM daily AS subsequent
                    WHERE subsequent.dateEpochDay >= candidate.dateEpochDay
                    ORDER BY subsequent.dateEpochDay ASC
                    LIMIT :energyFullRecoveryDays
                )
                WHERE completedHabitCount * 1.0 / plannedHabitCount >=
                    :energyRecoveryThreshold
            ) = :energyFullRecoveryDays
            OR (
                SELECT COUNT(*)
                FROM (
                    SELECT
                        subsequent.completedHabitCount,
                        subsequent.plannedHabitCount
                    FROM daily AS subsequent
                    WHERE subsequent.dateEpochDay >= candidate.dateEpochDay
                    ORDER BY subsequent.dateEpochDay ASC
                    LIMIT :exhaustedAfterWeakDays
                )
                WHERE completedHabitCount * 1.0 / plannedHabitCount <=
                    :weakEnergyThreshold
            ) = :exhaustedAfterWeakDays
        ),
        sleepiness_boundary AS (
            SELECT MAX(candidate.dateEpochDay) AS startEpochDay
            FROM daily AS candidate
            WHERE (
                SELECT COUNT(*)
                FROM (
                    SELECT
                        subsequent.completedHabitCount,
                        subsequent.plannedHabitCount
                    FROM daily AS subsequent
                    WHERE subsequent.dateEpochDay >= candidate.dateEpochDay
                    ORDER BY subsequent.dateEpochDay ASC
                    LIMIT :sleepinessFullRecoveryDays
                )
                WHERE completedHabitCount * 1.0 / plannedHabitCount >=
                    :sleepinessRecoveryThreshold
            ) = :sleepinessFullRecoveryDays
            OR (
                SELECT COUNT(*)
                FROM (
                    SELECT subsequent.activityRecorded
                    FROM daily AS subsequent
                    WHERE subsequent.dateEpochDay >= candidate.dateEpochDay
                    ORDER BY subsequent.dateEpochDay ASC
                    LIMIT :sleepingAfterInactiveDays
                )
                WHERE activityRecorded = 0
            ) = :sleepingAfterInactiveDays
        ),
        mood_boundary AS (
            SELECT MIN(dateEpochDay) AS startEpochDay
            FROM (
                SELECT dateEpochDay
                FROM daily
                ORDER BY dateEpochDay DESC
                LIMIT :moodRollingWindowDays
            )
        )
        SELECT CASE
            WHEN energy_boundary.startEpochDay IS NULL
                OR sleepiness_boundary.startEpochDay IS NULL
                OR mood_boundary.startEpochDay IS NULL
            THEN NULL
            ELSE MIN(
                energy_boundary.startEpochDay,
                sleepiness_boundary.startEpochDay,
                mood_boundary.startEpochDay
            )
        END
        FROM energy_boundary, sleepiness_boundary, mood_boundary
        """
    )
    abstract fun observeJiveHistoryStartEpochDay(
        throughEpochDay: Long,
        moodRollingWindowDays: Int,
        weakEnergyThreshold: Double,
        energyRecoveryThreshold: Double,
        exhaustedAfterWeakDays: Int,
        energyFullRecoveryDays: Int,
        sleepinessRecoveryThreshold: Double,
        sleepingAfterInactiveDays: Int,
        sleepinessFullRecoveryDays: Int,
        includeWeeklyActivity: Boolean = false
    ): Flow<Long?>

    @Query(
        """
        WITH $ScoringDates
        SELECT
            schedule.dateEpochDay AS dateEpochDay,
            COUNT(*) AS plannedHabitCount,
            SUM(CASE WHEN completion.habitId IS NULL THEN 0 ELSE 1 END) AS completedHabitCount,
            MAX(CASE WHEN interaction.dateEpochDay IS NULL THEN 0 ELSE 1 END) AS activityRecorded
        FROM scoring_dates AS schedule
        LEFT JOIN habit_completions AS completion
            ON completion.habitId = schedule.habitId
            AND completion.dateEpochDay = schedule.dateEpochDay
        LEFT JOIN habit_day_interactions AS interaction
            ON interaction.dateEpochDay = schedule.dateEpochDay
        WHERE schedule.dateEpochDay BETWEEN :fromEpochDay AND :throughEpochDay
          AND NOT $IsPausedDate
          AND NOT $IsNeutralSkippedDate
        GROUP BY schedule.dateEpochDay
        ORDER BY schedule.dateEpochDay ASC
        """
    )
    abstract fun observeDailyPerformance(
        fromEpochDay: Long,
        throughEpochDay: Long,
        includeWeeklyActivity: Boolean = false
    ): Flow<List<DailyHabitPerformanceRow>>

    @Query(
        """
        SELECT dateEpochDay FROM habit_completions
        WHERE habitId = :habitId AND dateEpochDay BETWEEN :fromEpochDay AND :throughEpochDay
        ORDER BY dateEpochDay
        """
    )
    abstract fun observeCompletedEpochDays(
        habitId: String,
        fromEpochDay: Long,
        throughEpochDay: Long
    ): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSchedules(schedules: List<HabitScheduleEntity>)

    @Query(
        """
        DELETE FROM habit_schedules
        WHERE habitId = :habitId AND dateEpochDay > :lastActiveEpochDay
          AND dateEpochDay NOT IN (
              SELECT dateEpochDay FROM habit_completions WHERE habitId = :habitId
          )
        """
    )
    abstract suspend fun deleteUncompletedSchedulesAfter(habitId: String, lastActiveEpochDay: Long)

    @Query(
        """
        SELECT EXISTS (
            SELECT 1 FROM habit_schedules WHERE habitId = :habitId AND dateEpochDay = :dateEpochDay
        )
        """
    )
    abstract suspend fun hasPlannedDate(habitId: String, dateEpochDay: Long): Boolean

    /** Writes a validated completion and returns whether its stored state changed. */
    @Transaction
    internal open suspend fun writeHabitCompletion(
        habitId: String,
        dateEpochDay: Long,
        completed: Boolean
    ): Boolean {
        val entry = HabitCompletionEntity(habitId, dateEpochDay)
        val changed = if (completed) {
            insertCompletion(entry) != -1L
        } else {
            deleteCompletion(entry) != 0
        }
        insertInteraction(HabitDayInteractionEntity(dateEpochDay))
        return changed
    }

    @Transaction
    open suspend fun recordDailyCheckIn(dateEpochDay: Long) {
        insertInteraction(HabitDayInteractionEntity(dateEpochDay))
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertCompletion(completion: HabitCompletionEntity): Long

    @Delete
    protected abstract suspend fun deleteCompletion(completion: HabitCompletionEntity): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertInteraction(interaction: HabitDayInteractionEntity)
}
