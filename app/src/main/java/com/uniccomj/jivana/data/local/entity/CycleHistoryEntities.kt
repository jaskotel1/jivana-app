package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cycle_completions",
    primaryKeys = ["cycleId", "dateEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ]
)
data class CycleCompletionEntity(val cycleId: String, val dateEpochDay: Long)

@Entity(
    tableName = "cycle_schedules",
    primaryKeys = ["cycleId", "dateEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ]
)
data class CycleScheduleEntity(val cycleId: String, val dateEpochDay: Long)

@Entity(
    tableName = "cycle_finalizations",
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ]
)
data class CycleFinalizationEntity(
    @PrimaryKey val cycleId: String,
    val lastActiveEpochDay: Long,
    val finalizedAtEpochMillis: Long,
    val finalBalance: Long
)

@Entity(
    tableName = "cycle_ease_ratings",
    foreignKeys = [
        ForeignKey(
            entity = CycleFinalizationEntity::class,
            parentColumns = ["cycleId"],
            childColumns = ["cycleId"]
        )
    ]
)
data class CycleEaseRatingEntity(@PrimaryKey val cycleId: String, val rating: String)

@Entity(
    tableName = "cycle_continuation_requests",
    indices = [Index("successorCycleId")],
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["successorCycleId"]
        )
    ]
)
data class CycleContinuationRequestEntity(
    @PrimaryKey val requestId: String,
    val requestedStartEpochDay: Long,
    val successorCycleId: String
)
