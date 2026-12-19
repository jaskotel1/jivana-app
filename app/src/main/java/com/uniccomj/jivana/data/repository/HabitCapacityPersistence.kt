package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitCapacityEntity
import com.uniccomj.jivana.data.local.entity.HabitSlotGrantEntity
import com.uniccomj.jivana.data.local.entity.LocalProfileId
import com.uniccomj.jivana.data.local.entity.ProfileActiveDateEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCreationBlock
import com.uniccomj.jivana.domain.model.HabitSlotGrant
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import java.time.LocalDate

/** Call inside the same Room transaction as the write or capacity snapshot. */
internal class HabitCapacityPersistence(
    private val database: JivanaDatabase,
    private val policy: HabitCapacityPolicy,
    private val availability: HabitCapacityAvailability
) {
    private val dao get() = database.habitCapacityDao()

    suspend fun reconcile(today: LocalDate): HabitCapacityEntity {
        val through = today.toEpochDay() - 1
        val stored = dao.profile(LocalProfileId) ?: HabitCapacityEntity(
            LocalProfileId,
            policy.initialSlots,
            null,
            through,
            policy,
            null
        ).also { dao.insertProfile(it) }
        val processed = stored.closedThroughEpochDay
        val reconciled = if (processed == null || through > processed) {
            countWindow(stored, processed?.plus(1) ?: Long.MIN_VALUE, through)
        } else {
            stored
        }
        // All closed dates at the first observation of a changed policy use the saved policy.
        val updated = if (reconciled.policy == policy) {
            reconciled
        } else {
            reconciled.copy(
                policy = policy,
                policyAppliedThroughEpochDay = maxOf(
                    through,
                    reconciled.closedThroughEpochDay ?: through
                )
            )
        }
        if (updated != stored) dao.updateProfile(updated)
        return updated
    }

    private suspend fun countWindow(
        profile: HabitCapacityEntity,
        from: Long,
        through: Long
    ): HabitCapacityEntity {
        val dates = sortedSetOf<Long>()
        database.habitCycleDao().calendarsInWindow(from, through).forEach { row ->
            val end = minOf(through, row.cycle.closedThroughEpochDay ?: through)
            row.toDomain().calendar.activeDates.forEach { date ->
                val epochDay = date.toEpochDay()
                if (epochDay in from..end) dates.add(epochDay)
            }
        }
        val inserted = dates.toList().zip(
            dao.insertDates(dates.map { ProfileActiveDateEntity(LocalProfileId, it) })
        ).mapNotNull { (date, rowId) -> date.takeIf { rowId != -1L } }
        return award(profile, inserted).copy(closedThroughEpochDay = through)
    }

    private suspend fun award(
        profile: HabitCapacityEntity,
        dates: List<Long>
    ): HabitCapacityEntity {
        if (dates.isEmpty()) return profile
        val existing = dao.grants(LocalProfileId)
        var granted = profile.initialSlotsGranted + existing.sumOf { it.addedSlots }
        var threshold = profile.threshold
        var number = existing.lastOrNull()?.thresholdNumber ?: 0L
        val earned = mutableListOf<HabitSlotGrantEntity>()
        for (date in dates) {
            val available = profile.policy.maxSlots - granted
            if (available <= 0) break // Retain a blocked threshold, but do not bank these dates.
            val snapshot = threshold ?: profile.policy.startThreshold()
            val progress = snapshot.copy(completedDays = snapshot.completedDays + 1)
            threshold = if (progress.remainingDays == 0) {
                val added = minOf(available, progress.slotsPerGrant)
                granted += added
                earned += HabitSlotGrantEntity(
                    LocalProfileId,
                    ++number,
                    added,
                    date,
                    progress.policyVersion,
                    progress.requiredDays,
                    progress.slotsPerGrant
                )
                null
            } else {
                progress
            }
        }
        if (earned.isNotEmpty()) dao.insertGrants(earned)
        return profile.copy(threshold = threshold)
    }

    suspend fun snapshot(profile: HabitCapacityEntity): HabitCapacity {
        val grants = dao.grants(LocalProfileId)
        val granted = profile.initialSlotsGranted + grants.sumOf { it.addedSlots }
        val occupied = database.habitDao().countActive()
        val next = if (granted < profile.policy.maxSlots) {
            profile.threshold ?: profile.policy.startThreshold()
        } else {
            null
        }
        return HabitCapacity(
            granted,
            occupied,
            dao.countDates(LocalProfileId),
            next,
            next?.let { minOf(it.slotsPerGrant, profile.policy.maxSlots - granted) },
            grants.filter { it.presentedAtEpochMillis == null }.map {
                HabitSlotGrant(
                    HabitSlotGrantId(it.profileId, it.thresholdNumber),
                    it.addedSlots,
                    LocalDate.ofEpochDay(it.qualifyingEpochDay)
                )
            },
            creationBlock(granted, occupied)
        )
    }

    private fun creationBlock(granted: Int, occupied: Int): HabitCreationBlock? = when {
        occupied > granted -> HabitCreationBlock.OVER_CAPACITY

        occupied == granted -> HabitCreationBlock.FULL

        occupied > 0 && !availability.multipleHabitsAvailable ->
            HabitCreationBlock.MULTIPLE_HABITS_UNAVAILABLE

        else -> null
    }
}

/** Previously committed calendar operations should return before this check. */
internal suspend fun JivanaDatabase.isClosedProfileDate(date: LocalDate): Boolean {
    val cutoff = habitCapacityDao().profile(LocalProfileId)?.closedThroughEpochDay ?: return false
    return date.toEpochDay() <= cutoff
}
