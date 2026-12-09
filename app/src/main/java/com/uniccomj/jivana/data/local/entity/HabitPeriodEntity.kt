package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "habit_periods",
    primaryKeys = ["cycleId", "startEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ]
)
data class HabitPeriodEntity(
    val cycleId: String,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val activeDays: Int,
    val completedDays: Int,
    val effectiveTarget: Int,
    val skipCount: Int,
    val settledEpochDay: Long,
    val revision: Int
)
