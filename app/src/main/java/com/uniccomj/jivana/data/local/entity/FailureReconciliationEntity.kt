package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "failure_reconciliations",
    foreignKeys = [
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"]
        )
    ],
    indices = [Index(value = ["cycleId", "signature"], unique = true)]
)
data class FailureReconciliationEntity(
    @PrimaryKey(autoGenerate = true) val sequence: Long = 0,
    val cycleId: String,
    val signature: String,
    val sourceHistory: String,
    val createdAtEpochMillis: Long,
    val consecutiveFailures: Int,
    val hidden: Boolean,
    val activeEffectIds: String
)
