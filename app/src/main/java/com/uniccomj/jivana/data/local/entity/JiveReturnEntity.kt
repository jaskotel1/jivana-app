package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Only the latest proof is retained. The ID survives invalidation and orders committed proofs. */
@Entity(tableName = "jive_returns")
data class JiveReturnEntity(
    val habitId: String,
    val cycleId: String,
    val periodEpochDay: Long,
    val sourceRevision: Int,
    val effectId: String,
    val valid: Boolean = true,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)
