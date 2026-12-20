package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.LocalProfileId
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomHabitCapacityRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val clock: Clock,
    policy: HabitCapacityPolicy,
    availability: HabitCapacityAvailability,
    private val time: BusinessTime = BusinessTime(clock)
) : HabitCapacityRepository {
    private val persistence = HabitCapacityPersistence(database, policy, availability)

    override fun observe(): Flow<HabitCapacity> = database.invalidationTracker.createFlow(
        "profile_habit_capacity",
        "profile_active_dates",
        "profile_habit_slot_grants",
        "habits",
        "habit_cycles",
        "habit_cycle_pauses"
    ).map { time.write { refresh() } }.distinctUntilChanged()

    override suspend fun refresh(): HabitCapacity = database.withTransaction {
        persistence.snapshot(persistence.reconcile(LocalDate.now(clock)))
    }

    override suspend fun acknowledgePresented(grants: Set<HabitSlotGrantId>) {
        require(grants.all { it.profileId == LocalProfileId })
        database.withTransaction {
            val presentedAt = clock.millis()
            grants.forEach {
                database.habitCapacityDao().acknowledge(
                    it.profileId,
                    it.thresholdNumber,
                    presentedAt
                )
            }
        }
    }
}
