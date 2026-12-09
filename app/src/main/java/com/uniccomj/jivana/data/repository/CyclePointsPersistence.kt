package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CyclePointsEpochEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsEventEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsPeriodEntity
import com.uniccomj.jivana.data.local.entity.HabitPeriodEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import java.time.Instant

internal enum class PointsRevisionResult { APPLIED, DUPLICATE, STALE }

/** All calls belong to the Room transaction that reads or corrects the source periods. */
internal class CyclePointsPersistence(
    private val database: JivanaDatabase,
    private val policy: CyclePointsPolicy = CyclePointsPolicy()
) {
    private val dao get() = database.cyclePointsDao()

    suspend fun synchronize(cycleId: String, createdAt: Instant) {
        val cycle = checkNotNull(database.habitCycleDao().getById(cycleId))
        val habit = checkNotNull(database.habitDao().getById(cycle.cycle.habitId)).toDomain()
        val reward = policy.fullReward(habit.schedule)
        for (period in database.habitPeriodDao().periods(cycleId)) {
            apply(period, reward, createdAt)
        }
    }

    suspend fun apply(
        source: HabitPeriodEntity,
        configuredReward: Long,
        createdAt: Instant
    ): PointsRevisionResult {
        val previous = dao.period(source.cycleId, source.startEpochDay)
        if (previous != null && source.revision <= previous.sourceRevision) {
            return if (source.revision == previous.sourceRevision) {
                PointsRevisionResult.DUPLICATE
            } else {
                PointsRevisionResult.STALE
            }
        }
        val epoch = dao.epoch(source.cycleId) ?: CyclePointsEpochEntity(source.cycleId)
        val fullReward = previous?.fullReward ?: configuredReward
        val suppressed = epoch.resetThroughEpochDay?.let { source.settledEpochDay <= it } ?: false
        val target = if (suppressed) 0 else policy.reward(source.toDomain(), fullReward)
        val credited = previous?.takeIf { it.epoch == epoch.epoch }?.creditedPoints ?: 0
        val delta = target - credited
        val operation = if (previous == null && target > 0) {
            CyclePointsOperation.AWARD
        } else {
            CyclePointsOperation.ADJUSTMENT
        }
        dao.insertEvent(
            CyclePointsEventEntity(
                id = "period/${source.cycleId}/${source.startEpochDay}/${source.revision}",
                cycleId = source.cycleId, operation = operation, delta = delta,
                createdAtEpochMillis = createdAt.toEpochMilli(), epoch = epoch.epoch,
                periodEpochDay = source.startEpochDay, sourceRevision = source.revision,
                sourceOutcome = source.toDomain().outcome
            )
        )
        dao.savePeriod(
            CyclePointsPeriodEntity(
                source.cycleId,
                source.startEpochDay,
                source.revision,
                fullReward,
                target,
                epoch.epoch
            )
        )
        return PointsRevisionResult.APPLIED
    }
}
