package com.uniccomj.jivana.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCapacityThreshold

internal const val LocalProfileId = "local"

/** Insertion and the first backfill are committed together. */
@Entity(tableName = "profile_habit_capacity")
data class HabitCapacityEntity(
    @PrimaryKey val profileId: String,
    val initialSlotsGranted: Int,
    val closedThroughEpochDay: Long?,
    val policyAppliedThroughEpochDay: Long,
    @Embedded(prefix = "policy_") val policy: HabitCapacityPolicy,
    @Embedded(prefix = "threshold_") val threshold: HabitCapacityThreshold?
)

@Entity(
    tableName = "profile_active_dates",
    primaryKeys = ["profileId", "localEpochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitCapacityEntity::class,
            parentColumns = ["profileId"],
            childColumns = ["profileId"]
        )
    ]
)
data class ProfileActiveDateEntity(val profileId: String, val localEpochDay: Long)

@Entity(
    tableName = "profile_habit_slot_grants",
    primaryKeys = ["profileId", "thresholdNumber"],
    foreignKeys = [
        ForeignKey(
            entity = HabitCapacityEntity::class,
            parentColumns = ["profileId"],
            childColumns = ["profileId"]
        )
    ]
)
data class HabitSlotGrantEntity(
    val profileId: String,
    val thresholdNumber: Long,
    val addedSlots: Int,
    val qualifyingEpochDay: Long,
    val policyVersion: Int,
    val requiredDays: Int,
    val slotsPerGrant: Int,
    val presentedAtEpochMillis: Long? = null
)
