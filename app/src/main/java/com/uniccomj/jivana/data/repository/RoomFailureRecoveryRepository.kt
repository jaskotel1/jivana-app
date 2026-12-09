package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.FailureRecoverySnapshot
import com.uniccomj.jivana.domain.repository.CyclePointsException
import com.uniccomj.jivana.domain.repository.CyclePointsRejection
import com.uniccomj.jivana.domain.repository.FailureRecoveryRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomFailureRecoveryRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val clock: Clock,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy()
) : FailureRecoveryRepository {
    override fun observe(cycleId: String, throughDate: LocalDate): Flow<FailureRecoverySnapshot> =
        database.invalidationTracker.createFlow(
            "habits", "habit_cycles", "habit_cycle_pauses", "habit_completions",
            "habit_skip_changes", "habit_periods", "habit_cycle_observations",
            "failure_effects", "failure_reconciliations"
        ).map {
            database.withTransaction {
                val cycle = database.habitCycleDao().getById(cycleId)
                    ?: throw CyclePointsException(CyclePointsRejection.UNKNOWN_CYCLE)
                val now = clock.instant()
                HabitPeriodPersistence(
                    database,
                    pointsPolicy,
                    now
                ).refresh(cycle.cycle.habitId, throughDate)
                FailureRecoveryPersistence(database).synchronize(cycleId, now)
            }
        }.distinctUntilChanged()
}
