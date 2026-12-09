package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.uniccomj.jivana.domain.model.FailureEffectKind

@Entity(
    tableName = "failure_effects",
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        ),
        ForeignKey(
            entity = HabitPeriodEntity::class,
            parentColumns = ["cycleId", "startEpochDay"],
            childColumns = ["cycleId", "triggerEpochDay"]
        )
    ],
    indices = [
        Index(value = ["cycleId", "kind", "triggerEpochDay"], unique = true),
        Index(value = ["cycleId", "triggerEpochDay"])
    ]
)
data class FailureEffectEntity(
    @PrimaryKey val id: String,
    val cycleId: String,
    val kind: FailureEffectKind,
    val triggerEpochDay: Long,
    val sourceRevision: Int,
    val createdAtEpochMillis: Long,
    val firstFailureEpochDay: Long,
    val lastFailureEpochDay: Long
)
