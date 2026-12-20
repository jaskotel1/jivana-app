package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.FailureRecoverySnapshot
import com.uniccomj.jivana.domain.repository.CyclePointsException
import com.uniccomj.jivana.domain.repository.CyclePointsRejection
import com.uniccomj.jivana.domain.repository.FailureRecoveryRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomFailureRecoveryRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val clock: Clock,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy(),
    private val time: BusinessTime = BusinessTime(clock)
) : FailureRecoveryRepository {
    override fun observe(cycleId: String, throughDate: LocalDate): Flow<FailureRecoverySnapshot> =
        database.invalidationTracker.createFlow(
            "habits", "habit_cycles", "habit_cycle_pauses", "cycle_completions",
            "habit_skip_changes", "habit_periods", "habit_cycle_observations",
            "failure_effects", "failure_reconciliations"
        ).map {
            database.withBusinessTime(time) {
                val now = clock.instant()
                val today = now.atZone(clock.zone).toLocalDate()
                HabitPeriodPersistence(database, pointsPolicy, now)
                    .refresh(
                        cycleId,
                        minOf(throughDate, today),
                        attestClosure =
                            throughDate >= today
                    )
                    ?: throw CyclePointsException(CyclePointsRejection.UNKNOWN_CYCLE)
                FailureRecoveryPersistence(database).synchronize(cycleId, now)
            }
        }.distinctUntilChanged()
}
