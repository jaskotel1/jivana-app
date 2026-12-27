package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CycleContinuationRequestEntity
import com.uniccomj.jivana.data.local.entity.CycleFinalizationEntity
import com.uniccomj.jivana.data.local.entity.LocalProfileId
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitCycleSummary
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.activeSkipChanges
import com.uniccomj.jivana.domain.repository.CycleContinuationException
import com.uniccomj.jivana.domain.repository.CycleContinuationRejection
import com.uniccomj.jivana.domain.usecase.CalculateFailureRecoveryUseCase
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Call inside a Room transaction so history, actions and finalization share one snapshot. */
internal class CycleLifecyclePersistence(
    private val database: JivanaDatabase,
    private val pointsPolicy: CyclePointsPolicy,
    private val clock: Clock
) {
    private val cycles get() = database.habitCycleDao()

    suspend fun readResult(cycleId: String): HabitCycleResult? {
        val now = clock.instant()
        val today = now.atZone(clock.zone).toLocalDate()
        val cycle = cycles.getById(cycleId)?.toDomain() ?: return null
        val end = cycle.calendar.endDate
        val observed = database.habitPeriodDao().observedThrough(
            cycleId
        )?.let(LocalDate::ofEpochDay)
        val closedDate = end != null && maxOf(today, observed ?: today) > end
        if (closedDate && cycles.finalization(cycleId) == null) {
            HabitPeriodPersistence(database, pointsPolicy, now).refresh(cycleId, today)
        }
        val current = checkNotNull(cycles.getById(cycleId)).toDomain()
        val finalization = cycles.finalization(cycleId)
        val status = resultStatus(current, closedDate, finalization != null)
        val habit = checkNotNull(database.habitDao().getById(current.habitId)).toDomain()
        val successor = cycles.successor(cycleId)?.let { cycles.getById(it.id)?.toDomain() }
        val canDecide = status == HabitCycleResultStatus.FINALIZED && successor == null &&
            habit.archivedAt == null
        return HabitCycleResult(
            cycle = current,
            habit = habit,
            status = status,
            summary = finalization?.let { summarize(current, it) },
            successor = successor,
            earliestStart = finalization?.takeIf { canDecide }?.let { earliestStart(it, today) },
            easeRating = cycles.easeRating(cycleId)?.let(CycleEaseRating::valueOf),
            canContinue = canDecide,
            canArchive = canDecide
        )
    }

    private fun resultStatus(
        cycle: HabitCycle,
        closedDate: Boolean,
        finalized: Boolean
    ): HabitCycleResultStatus = when {
        finalized -> HabitCycleResultStatus.FINALIZED
        closedDate -> HabitCycleResultStatus.FINALIZING
        cycle.archivedOn == null -> HabitCycleResultStatus.IN_PROGRESS
        cycle.calendar.endDate == null -> HabitCycleResultStatus.INTERRUPTED
        else -> HabitCycleResultStatus.FINALIZING
    }

    suspend fun continueHabit(
        habitId: String,
        previousCycleId: String,
        startDate: LocalDate,
        requestId: String,
        policy: HabitCyclePolicySnapshot
    ): HabitCycle {
        require(requestId.isNotBlank())
        val retry = cycles.continuationRequest(requestId)
        if (retry != null) {
            val saved = checkNotNull(cycles.getById(retry.successorCycleId))
            val matchesSource = saved.cycle.habitId == habitId &&
                saved.cycle.predecessorCycleId == previousCycleId
            if (!matchesSource || retry.requestedStartEpochDay != startDate.toEpochDay()) {
                throw CycleContinuationException(CycleContinuationRejection.REQUEST_CONFLICT)
            }
            return saved.toDomain()
        }
        val source = cycles.getById(previousCycleId)?.takeIf { it.cycle.habitId == habitId }
            ?: throw CycleContinuationException(CycleContinuationRejection.STALE_SOURCE)
        val successor = cycles.successor(previousCycleId)
        val result = if (successor != null) {
            checkNotNull(cycles.getById(successor.id)).toDomain()
        } else {
            startNext(source.toDomain(), startDate, policy)
        }
        cycles.insertContinuationRequest(
            CycleContinuationRequestEntity(requestId, startDate.toEpochDay(), result.id)
        )
        return result
    }

    private suspend fun startNext(
        source: HabitCycle,
        startDate: LocalDate,
        policy: HabitCyclePolicySnapshot
    ): HabitCycle {
        val habit = database.habitDao().getById(source.habitId)?.takeIf {
            it.archivedAtEpochMillis == null && source.archivedOn == null &&
                cycles.getLatestCycle(it.id)?.cycle?.id == source.id
        } ?: reject(CycleContinuationRejection.STALE_SOURCE)
        val final =
            cycles.finalization(source.id) ?: reject(CycleContinuationRejection.NOT_FINALIZED)
        if (startDate < earliestStart(final, LocalDate.now(clock))) {
            reject(CycleContinuationRejection.START_DATE)
        }
        return cycles.insertCycle(habit, startDate, policy, source.id)
    }

    private suspend fun earliestStart(final: CycleFinalizationEntity, today: LocalDate): LocalDate {
        val observed = database.habitPeriodDao().observedThrough(
            final.cycleId
        )?.let(LocalDate::ofEpochDay)
        val profileCutoff = database.habitCapacityDao().profile(
            LocalProfileId
        )?.closedThroughEpochDay
        return maxOf(
            today,
            observed ?: today,
            LocalDate.ofEpochDay(final.lastActiveEpochDay).plusDays(1),
            profileCutoff?.let { LocalDate.ofEpochDay(it).plusDays(1) } ?: today
        )
    }

    private fun reject(reason: CycleContinuationRejection): Nothing =
        throw CycleContinuationException(reason)

    private suspend fun summarize(
        cycle: HabitCycle,
        final: CycleFinalizationEntity
    ): HabitCycleSummary {
        val end = LocalDate.ofEpochDay(final.lastActiveEpochDay)
        val periods = database.habitPeriodDao().periods(cycle.id).map { it.toDomain() }
            .filter { it.id.startDate <= end && it.endDate >= cycle.startDate && it.endDate <= end }
        val failure = CalculateFailureRecoveryUseCase()(periods)
        var currentSuccesses = 0
        var longestSuccesses = 0
        for (period in periods) {
            when (period.outcome) {
                HabitPeriodOutcome.FULL_SUCCESS -> {
                    currentSuccesses++
                    longestSuccesses = maxOf(longestSuccesses, currentSuccesses)
                }

                HabitPeriodOutcome.FAILURE -> currentSuccesses = 0

                else -> Unit
            }
        }
        val skips = database.habitPeriodDao().changes(cycle.id).map { it.toDomain() }
            .activeSkipChanges().size
        val lastPeriodPoints = periods.lastOrNull()?.let {
            database.cyclePointsDao().periodPoints(cycle.id, it.id.startDate.toEpochDay())
        } ?: 0L
        return HabitCycleSummary(
            end, Instant.ofEpochMilli(final.finalizedAtEpochMillis),
            database.habitHistoryDao().cycleCompletedDays(cycle.id).map(LocalDate::ofEpochDay)
                .filter {
                    it in cycle.calendar.activeDates &&
                        (
                            cycle.schedule !is HabitSchedule.LegacyWeekdays ||
                                cycle.schedule.isPlannedOn(it.dayOfWeek)
                            )
                },
            periods, final.finalBalance, longestSuccesses, failure.consecutiveFailures,
            failure.episodes.maxOfOrNull { it.failures.size } ?: 0,
            HabitAllowance(cycle.policy.skipLimit, skips),
            HabitAllowance(cycle.policy.pauseStartLimit, cycle.pauses.size),
            ChronoUnit.DAYS.between(cycle.startDate, end) + 1 - cycle.calendar.activeDates.size,
            lastPeriodPoints
        )
    }
}
