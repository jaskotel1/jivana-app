package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CyclePointsEpochEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.CyclePointsSnapshot
import com.uniccomj.jivana.domain.repository.CyclePointsException
import com.uniccomj.jivana.domain.repository.CyclePointsRejection
import com.uniccomj.jivana.domain.repository.CyclePointsRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomCyclePointsRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val clock: Clock,
    private val policy: CyclePointsPolicy = CyclePointsPolicy(),
    private val time: BusinessTime = BusinessTime(clock)
) : CyclePointsRepository {
    private val dao get() = database.cyclePointsDao()

    override fun observe(cycleId: String, throughDate: LocalDate): Flow<CyclePointsSnapshot> =
        database.invalidationTracker.createFlow(
            "habits", "habit_cycles", "habit_cycle_pauses", "cycle_completions",
            "habit_skip_changes", "habit_periods", "habit_cycle_observations",
            "cycle_points_events", "cycle_points_epochs"
        ).map {
            database.withBusinessTime(time) {
                refresh(cycleId, throughDate)
                snapshot(cycleId)
            }
        }.distinctUntilChanged()

    override suspend fun synchronize(cycleId: String, throughDate: LocalDate) =
        database.withTransaction { refresh(cycleId, throughDate) }

    override suspend fun reset(cycleId: String, requestId: String, throughDate: LocalDate) =
        database.withTransaction {
            require(requestId.isNotBlank())
            val id = "reset/$requestId"
            val existing = dao.event(id)
            if (existing != null) {
                if (existing.cycleId != cycleId) {
                    throw CyclePointsException(CyclePointsRejection.RESET_REQUEST_CONFLICT)
                }
                return@withTransaction
            }
            refresh(cycleId, throughDate)
            if (database.habitCycleDao().finalization(cycleId) != null) {
                throw CyclePointsException(CyclePointsRejection.FINALIZED_CYCLE)
            }
            val boundary = checkNotNull(database.habitPeriodDao().observedThrough(cycleId))
            CyclePointsPersistence(
                database,
                policy
            ).reset(cycleId, requestId, boundary, clock.instant())
        }

    private suspend fun refresh(cycleId: String, throughDate: LocalDate) {
        val now = clock.instant()
        val today = now.atZone(clock.zone).toLocalDate()
        HabitPeriodPersistence(database, policy, now)
            .refresh(cycleId, minOf(throughDate, today), attestClosure = throughDate >= today)
            ?: throw CyclePointsException(CyclePointsRejection.UNKNOWN_CYCLE)
    }

    private suspend fun snapshot(cycleId: String): CyclePointsSnapshot {
        val history = dao.history(cycleId).map { it.toDomain() }
        val epoch = dao.epoch(cycleId) ?: CyclePointsEpochEntity(cycleId)
        return CyclePointsSnapshot(
            cycleId,
            dao.balance(cycleId),
            history,
            history.lastOrNull()?.createdAt,
            epoch.epoch,
            epoch.resetThroughEpochDay?.let(LocalDate::ofEpochDay)
        )
    }
}
