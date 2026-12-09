package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitSkipChangeEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitSkipPolicy
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.repository.HabitSkipException
import com.uniccomj.jivana.domain.repository.HabitSkipRejection
import com.uniccomj.jivana.domain.repository.HabitSkipRepository
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomHabitSkipRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val policy: HabitSkipPolicy = HabitSkipPolicy(),
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy()
) : HabitSkipRepository {
    private val dao get() = database.habitPeriodDao()

    override fun observe(habitId: String, onDate: LocalDate): Flow<HabitSkipState?> =
        database.invalidationTracker.createFlow(
            "habits",
            "habit_cycles",
            "habit_cycle_pauses",
            "habit_completions",
            "habit_skip_changes",
            "habit_periods",
            "habit_cycle_observations"
        ).map {
            database.withTransaction {
                HabitPeriodPersistence(database, pointsPolicy).refresh(habitId, onDate, policy)
            }
        }.distinctUntilChanged()

    override suspend fun setSkip(
        skip: HabitSkip,
        enabled: Boolean,
        requestId: String,
        onDate: LocalDate
    ) = database.withTransaction {
        require(requestId.isNotBlank())
        if (isRepeatedRequest(requestId, skip, enabled)) return@withTransaction
        val cycle = database.habitCycleDao().getById(skip.periodId.cycleId)?.toDomain()
            ?: throw HabitSkipException(HabitSkipRejection.INACTIVE_CYCLE)
        val state =
            HabitPeriodPersistence(database, pointsPolicy).refresh(cycle.habitId, onDate, policy)
                ?: throw HabitSkipException(HabitSkipRejection.INACTIVE_CYCLE)
        if (!state.canChange) throw HabitSkipException(HabitSkipRejection.INACTIVE_CYCLE)
        if (enabled && cycle.progressOn(onDate).status == HabitCycleStatus.PAUSED) {
            throw HabitSkipException(HabitSkipRejection.INELIGIBLE_PERIOD)
        }
        val period = state.periods.firstOrNull { it.id == skip.periodId }
        if (period == null || onDate < skip.periodId.startDate ||
            skip.unit !in 1..period.effectiveTarget
        ) {
            throw HabitSkipException(HabitSkipRejection.INELIGIBLE_PERIOD)
        }
        val currentlyEnabled = skip in state.activeSkips
        if (enabled && !currentlyEnabled && state.remaining == 0) {
            throw HabitSkipException(HabitSkipRejection.LIMIT_REACHED)
        }
        dao.insertChange(
            HabitSkipChangeEntity(
                requestId = requestId,
                cycleId = cycle.id,
                periodEpochDay = skip.periodId.startDate.toEpochDay(),
                unit = skip.unit,
                dateEpochDay = onDate.toEpochDay(),
                enabled = enabled
            )
        )
        if (currentlyEnabled != enabled) {
            HabitPeriodPersistence(database, pointsPolicy).refresh(
                cycle.habitId,
                onDate,
                policy,
                correctedDate = skip.periodId.startDate
            )
        }
    }

    private suspend fun isRepeatedRequest(
        requestId: String,
        skip: HabitSkip,
        enabled: Boolean
    ): Boolean {
        val previous = dao.request(requestId)?.toDomain() ?: return false
        if (previous.skip != skip || previous.enabled != enabled) {
            throw HabitSkipException(HabitSkipRejection.REQUEST_CONFLICT)
        }
        return true
    }
}
