package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitSkipChangeEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.repository.HabitSkipException
import com.uniccomj.jivana.domain.repository.HabitSkipRejection
import com.uniccomj.jivana.domain.repository.HabitSkipRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class RoomHabitSkipRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val pointsPolicy: CyclePointsPolicy = CyclePointsPolicy(),
    private val clock: Clock = Clock.systemDefaultZone(),
    private val time: BusinessTime = BusinessTime(clock)
) : HabitSkipRepository {
    private val dao get() = database.habitPeriodDao()

    override fun observe(habitId: String, onDate: LocalDate): Flow<HabitSkipState?> =
        database.invalidationTracker.createFlow(
            "habits",
            "habit_cycles",
            "habit_cycle_pauses",
            "cycle_completions",
            "habit_skip_changes",
            "habit_periods",
            "habit_cycle_observations"
        ).map {
            database.withBusinessTime(time) {
                val cycleId = database.habitCycleDao().getLatestCycle(habitId)?.cycle?.id
                    ?: return@withBusinessTime null
                val now = clock.instant()
                val today = now.atZone(clock.zone).toLocalDate()
                HabitPeriodPersistence(database, pointsPolicy, now)
                    .refresh(cycleId, minOf(onDate, today), attestClosure = onDate >= today)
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
        val now = clock.instant()
        if (onDate > now.atZone(clock.zone).toLocalDate()) {
            throw HabitSkipException(HabitSkipRejection.INELIGIBLE_PERIOD)
        }
        val cycleId = skip.periodId.cycleId
        val persistence = HabitPeriodPersistence(database, pointsPolicy, now)
        val state = persistence.refresh(cycleId, onDate, attestClosure = false)
            ?: throw HabitSkipException(HabitSkipRejection.INACTIVE_CYCLE)
        state.rejection(skip, enabled)?.let { throw HabitSkipException(it) }
        val currentlyEnabled = skip in state.activeSkips
        dao.insertChange(
            HabitSkipChangeEntity(
                requestId = requestId,
                cycleId = cycleId,
                periodEpochDay = skip.periodId.startDate.toEpochDay(),
                unit = skip.unit,
                dateEpochDay = onDate.toEpochDay(),
                enabled = enabled
            )
        )
        if (currentlyEnabled != enabled) {
            persistence.refresh(
                cycleId,
                onDate,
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
