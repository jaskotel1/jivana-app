package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

/** The last consumed revision and its remaining contribution within a reset epoch. */
@Entity(
    tableName = "cycle_points_periods",
    primaryKeys = ["cycleId", "periodEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitPeriodEntity::class,
            parentColumns = ["cycleId", "startEpochDay"],
            childColumns = ["cycleId", "periodEpochDay"]
        )
    ]
)
data class CyclePointsPeriodEntity(
    val cycleId: String,
    val periodEpochDay: Long,
    val sourceRevision: Int,
    val fullReward: Long,
    val creditedPoints: Long,
    val epoch: Long
)
