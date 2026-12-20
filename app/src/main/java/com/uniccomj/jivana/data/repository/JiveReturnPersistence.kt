package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.JiveReturnEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.FailureEffectKind
import com.uniccomj.jivana.domain.model.FailureRecoveryPolicy
import com.uniccomj.jivana.domain.model.FailureRecoverySnapshot
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.JiveCycleCondition
import com.uniccomj.jivana.domain.model.JiveReturnEvidence
import com.uniccomj.jivana.domain.model.uniqueJiveReturn
import com.uniccomj.jivana.domain.usecase.CalculateFailureRecoveryUseCase
import com.uniccomj.jivana.domain.usecase.qualifiesForJiveCondition
import java.time.LocalDate

/** Read and write evidence in the same Room transaction as the canonical periods. */
internal class JiveReturnPersistence(private val database: JivanaDatabase) {
    private val dao get() = database.jiveReturnDao()
    private val failurePolicy = FailureRecoveryPolicy()
    private val projectRecovery = CalculateFailureRecoveryUseCase()

    suspend fun beforeSettlement(onDate: LocalDate): List<JiveCycleCondition> =
        database.readJiveCycleConditions(onDate, includeUnfinalizedEndingCycles = true)

    suspend fun finishSettlement(
        before: List<JiveCycleCondition>,
        sources: Map<String, List<JiveReturnEntity>>,
        onDate: LocalDate
    ) {
        val hiddenBefore = before.hiddenCycles()
        val hiddenAfter = database.readJiveCycleConditions(onDate).hiddenCycles()
        if (hiddenBefore.isEmpty() || hiddenAfter.isNotEmpty() || sources.isEmpty()) {
            if (hiddenBefore.isNotEmpty() || hiddenAfter.isNotEmpty()) dao.invalidate()
            return
        }

        // Hold eligibility fixed to distinguish the effect of success from removal at cycle end.
        val hiddenBeforeFinalization = before.mapNotNull { state ->
            val periods = database.habitPeriodDao().periods(state.cycle.id).map { it.toDomain() }
            state.cycle.id.takeIf { projectRecovery(periods).hidden }
        }.toSet()
        val evidence =
            uniqueJiveReturn(hiddenBefore, hiddenBeforeFinalization, hiddenAfter, sources)
        if (evidence == null) {
            dao.invalidate()
        } else {
            dao.keepLatest(dao.insert(evidence))
        }
    }

    suspend fun read(hidden: Boolean, onDate: LocalDate): Pair<Long, JiveReturnEvidence?> {
        val latest = dao.latest() ?: return 0L to null
        val proof = latest.takeIf { it.valid && !hidden }?.let { validate(it, onDate) }
        return latest.id to proof
    }

    private suspend fun validate(latest: JiveReturnEntity, onDate: LocalDate): JiveReturnEvidence? {
        val habit = database.habitDao().getById(latest.habitId)
        val cycle = database.habitCycleDao().getLatestCycle(latest.habitId)
        if (habit == null || habit.archivedAtEpochMillis != null ||
            cycle?.cycle?.id != latest.cycleId
        ) {
            return null
        }

        val id = HabitPeriodId(latest.cycleId, LocalDate.ofEpochDay(latest.periodEpochDay))
        val effect = database.failureRecoveryDao().effect(latest.effectId)
        val matchesEffect = effect != null && effect.kind == FailureEffectKind.RESTORE &&
            effect.sourceRevision == latest.sourceRevision
        val matchesPeriod = effect?.cycleId == latest.cycleId &&
            effect.triggerEpochDay == latest.periodEpochDay
        return JiveReturnEvidence(
            latest.id,
            latest.habitId,
            id,
            latest.sourceRevision,
            latest.effectId
        )
            .takeIf { matchesEffect && matchesPeriod && confirmsRecovery(it, onDate) }
    }

    private suspend fun confirmsRecovery(evidence: JiveReturnEvidence, onDate: LocalDate): Boolean {
        val cycleId = evidence.periodId.cycleId
        val periods = database.habitPeriodDao().periods(cycleId).map { it.toDomain() }
        val recovery = projectRecovery(periods)
        return recovery.episodes.any { episode ->
            val success = episode.recoveredBy ?: return@any false
            val sameSource =
                success.id == evidence.periodId && success.revision == evidence.revision
            val alreadyClosed = success.settledOn?.isAfter(onDate) == false
            episode.failures.size >= failurePolicy.hideAfter && sameSource && alreadyClosed
        }
    }

    private fun List<JiveCycleCondition>.hiddenCycles(): Set<String> =
        filter { it.failures.hidden }.map { it.cycle.id }.toSet()
}

internal fun closedReturnSources(
    cycle: HabitCycle,
    inserted: List<HabitPeriod>,
    lastSaved: LocalDate,
    recovery: FailureRecoverySnapshot
): List<JiveReturnEntity> = inserted.mapNotNull { period ->
    if (period.outcome != HabitPeriodOutcome.FULL_SUCCESS || period.id.startDate <= lastSaved) {
        return@mapNotNull null
    }
    val effect = recovery.events.singleOrNull {
        it.active && it.kind == FailureEffectKind.RESTORE &&
            it.triggerPeriod == period.id && it.sourceRevision == period.revision
    } ?: return@mapNotNull null
    JiveReturnEntity(
        cycle.habitId,
        cycle.id,
        period.id.startDate.toEpochDay(),
        period.revision,
        effect.id
    )
}

internal suspend fun JivanaDatabase.readJiveCycleConditions(
    onDate: LocalDate,
    includeUnfinalizedEndingCycles: Boolean = false
): List<JiveCycleCondition> = habitDao().getActiveIds().mapNotNull { habitId ->
    val cycle = habitCycleDao().getLatestCycle(habitId)?.toDomain() ?: return@mapNotNull null
    val lastActiveDate = cycle.calendar.endDate
    val qualificationDate = if (
        includeUnfinalizedEndingCycles && cycle.closedThrough == null && lastActiveDate != null
    ) {
        minOf(onDate, lastActiveDate)
    } else {
        onDate
    }
    if (!cycle.qualifiesForJiveCondition(qualificationDate)) return@mapNotNull null
    val periods: List<HabitPeriod> = habitPeriodDao().periods(cycle.id).map { it.toDomain() }
    JiveCycleCondition(cycle, CalculateFailureRecoveryUseCase()(periods))
}
