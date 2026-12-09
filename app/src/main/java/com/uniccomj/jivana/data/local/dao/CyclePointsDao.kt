package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.uniccomj.jivana.data.local.entity.CyclePointsEpochEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsEventEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsPeriodEntity

@Dao
interface CyclePointsDao {
    @Query("SELECT * FROM cycle_points_events WHERE cycleId = :cycleId ORDER BY sequence")
    suspend fun history(cycleId: String): List<CyclePointsEventEntity>

    @Query("SELECT * FROM cycle_points_events WHERE id = :id")
    suspend fun event(id: String): CyclePointsEventEntity?

    @Query("SELECT COALESCE(SUM(delta), 0) FROM cycle_points_events WHERE cycleId = :cycleId")
    suspend fun balance(cycleId: String): Long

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
