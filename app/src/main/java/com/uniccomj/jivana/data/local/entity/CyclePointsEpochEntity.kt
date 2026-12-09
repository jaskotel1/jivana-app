package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "cycle_points_epochs",
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ]
)
data class CyclePointsEpochEntity(
    @PrimaryKey val cycleId: String,
    val epoch: Long = 0,
    val resetThroughEpochDay: Long? = null
)
