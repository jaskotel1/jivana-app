package com.uniccomj.jivana.domain.model

import java.time.LocalDate

data class HabitCapacityPolicy(
    val version: Int = 1,
    val initialSlots: Int = 1,
    val maxSlots: Int = 5,
    val daysPerThreshold: Int = 60,
    val slotsPerGrant: Int = 1
) {
    init {
        require(version > 0)
        require(initialSlots > 0 && maxSlots >= initialSlots)
        require(daysPerThreshold > 0 && slotsPerGrant > 0)
    }

    internal fun startThreshold() = HabitCapacityThreshold(version, daysPerThreshold, slotsPerGrant)
}

/** Enabled only after Home can deal with multiple habits, including restored navigation. */
data class HabitCapacityAvailability(val multipleHabitsAvailable: Boolean = false)

data class HabitCapacityThreshold(
    val policyVersion: Int,
    val requiredDays: Int,
    val slotsPerGrant: Int,
    val completedDays: Int = 0
) {
    val remainingDays: Int get() = requiredDays - completedDays
}

data class HabitSlotGrantId(val profileId: String, val thresholdNumber: Long)

data class HabitSlotGrant(
    val id: HabitSlotGrantId,
    val addedSlots: Int,
    val qualifyingDate: LocalDate
)

enum class HabitCreationBlock { FULL, OVER_CAPACITY, MULTIPLE_HABITS_UNAVAILABLE }

data class HabitCapacity(
    val grantedSlots: Int,
    val occupiedSlots: Int,
    val qualifyingDays: Long,
    val nextThreshold: HabitCapacityThreshold?,
    val nextGrantSlots: Int?,
    val pendingGrants: List<HabitSlotGrant>,
    val creationBlock: HabitCreationBlock?
) {
    val freeSlots: Int get() = (grantedSlots - occupiedSlots).coerceAtLeast(0)
    val canCreate: Boolean get() = creationBlock == null
}
