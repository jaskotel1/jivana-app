package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_skip_changes",
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ],
    indices = [Index("cycleId"), Index(value = ["requestId"], unique = true)]
)
data class HabitSkipChangeEntity(
    @PrimaryKey(autoGenerate = true) val sequence: Long = 0,
    val requestId: String,
    val cycleId: String,
    val periodEpochDay: Long,
    val unit: Int,
    val dateEpochDay: Long,
    val enabled: Boolean
)
