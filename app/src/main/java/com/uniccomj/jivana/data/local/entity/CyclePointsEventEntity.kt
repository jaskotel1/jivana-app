package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome

@Entity(
    tableName = "cycle_points_events",
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ],
    indices = [
        Index("cycleId"), Index(value = ["id"], unique = true),
        Index(value = ["cycleId", "periodEpochDay", "sourceRevision"], unique = true)
    ]
)
data class CyclePointsEventEntity(
    @PrimaryKey(autoGenerate = true) val sequence: Long = 0,
    val id: String,
    val cycleId: String,
    val operation: CyclePointsOperation,
    val delta: Long,
    val createdAtEpochMillis: Long,
    val epoch: Long,
    val periodEpochDay: Long? = null,
    val sourceRevision: Int? = null,
    val sourceOutcome: HabitPeriodOutcome? = null
)
