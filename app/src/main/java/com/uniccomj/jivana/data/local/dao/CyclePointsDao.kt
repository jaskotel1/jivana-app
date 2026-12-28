package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.uniccomj.jivana.data.local.entity.CyclePointsEpochEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsEventEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsPeriodEntity

@Dao
@Suppress("TooManyFunctions") // Keep ledger operations and their projections together.
interface CyclePointsDao {
    @Query(
        """
        SELECT COALESCE(SUM(cursor.creditedPoints), 0)
        FROM cycle_points_periods AS cursor
        JOIN habit_periods AS period
          ON period.cycleId = cursor.cycleId AND period.startEpochDay = cursor.periodEpochDay
        WHERE cursor.cycleId = :cycleId AND cursor.epoch = :epoch
          AND period.settledEpochDay <= :throughEpochDay
        """
    )
    suspend fun resettableBalance(cycleId: String, epoch: Long, throughEpochDay: Long): Long

    @Query(
        """
        UPDATE cycle_points_periods
        SET creditedPoints = CASE
            WHEN epoch != :previousEpoch OR periodEpochDay IN (
                SELECT startEpochDay FROM habit_periods
                WHERE cycleId = :cycleId AND settledEpochDay <= :throughEpochDay
            ) THEN 0 ELSE creditedPoints END,
            epoch = :nextEpoch
        WHERE cycleId = :cycleId
        """
    )
    suspend fun advanceEpoch(
        cycleId: String,
        previousEpoch: Long,
        nextEpoch: Long,
        throughEpochDay: Long
    )

    @Query("SELECT * FROM cycle_points_events WHERE cycleId = :cycleId ORDER BY sequence")
    suspend fun history(cycleId: String): List<CyclePointsEventEntity>

    @Query("SELECT * FROM cycle_points_periods WHERE cycleId = :cycleId")
    suspend fun periodContributions(cycleId: String): List<CyclePointsPeriodEntity>

    @Query("SELECT * FROM cycle_points_events WHERE id = :id")
    suspend fun event(id: String): CyclePointsEventEntity?

    @Query("SELECT COALESCE(SUM(delta), 0) FROM cycle_points_events WHERE cycleId = :cycleId")
    suspend fun balance(cycleId: String): Long

    @Query(
        "SELECT COALESCE(SUM(delta), 0) FROM cycle_points_events " +
            "WHERE cycleId = :cycleId AND periodEpochDay = :periodEpochDay"
    )
    suspend fun periodPoints(cycleId: String, periodEpochDay: Long): Long

    @Insert
    suspend fun insertEvent(event: CyclePointsEventEntity)

    @Query(
        "SELECT * FROM cycle_points_periods WHERE cycleId = :cycleId AND periodEpochDay = :epochDay"
    )
    suspend fun period(cycleId: String, epochDay: Long): CyclePointsPeriodEntity?

    @Upsert
    suspend fun savePeriod(period: CyclePointsPeriodEntity)

    @Query("SELECT * FROM cycle_points_epochs WHERE cycleId = :cycleId")
    suspend fun epoch(cycleId: String): CyclePointsEpochEntity?

    @Upsert
    suspend fun saveEpoch(epoch: CyclePointsEpochEntity)
}
