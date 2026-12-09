package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CyclePointsEpochEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsEventEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.CyclePointsSnapshot
import com.uniccomj.jivana.domain.repository.CyclePointsException
import com.uniccomj.jivana.domain.repository.CyclePointsRejection
import com.uniccomj.jivana.domain.repository.CyclePointsRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomCyclePointsRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val clock: Clock,
    private val policy: CyclePointsPolicy = CyclePointsPolicy()
) : CyclePointsRepository {
    private val dao get() = database.cyclePointsDao()

    override fun observe(cycleId: String, throughDate: LocalDate): Flow<CyclePointsSnapshot> =
        database.invalidationTracker.createFlow(
            "habits", "habit_cycles", "habit_cycle_pauses", "habit_completions",
            "habit_skip_changes", "habit_periods", "habit_cycle_observations",
            "cycle_points_events", "cycle_points_epochs"
        ).map {
            database.withTransaction {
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
            val previous = dao.epoch(cycleId) ?: CyclePointsEpochEntity(cycleId)
            val boundary = checkNotNull(database.habitPeriodDao().observedThrough(cycleId))
            val epoch = previous.copy(epoch = previous.epoch + 1, resetThroughEpochDay = boundary)
            dao.insertEvent(
                CyclePointsEventEntity(
                    id = id,
                    cycleId = cycleId,
                    operation = CyclePointsOperation.RESET,
                    delta = -dao.balance(cycleId),
                    createdAtEpochMillis = clock.instant().toEpochMilli(),
                    epoch = epoch.epoch
                )
            )
            dao.saveEpoch(epoch)
        }

    private suspend fun refresh(cycleId: String, throughDate: LocalDate) {
        val cycle = database.habitCycleDao().getById(cycleId)
            ?: throw CyclePointsException(CyclePointsRejection.UNKNOWN_CYCLE)
        HabitPeriodPersistence(database, policy, clock.instant())
            .refresh(cycle.cycle.habitId, throughDate)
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
