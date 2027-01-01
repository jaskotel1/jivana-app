package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementCycle
import com.uniccomj.jivana.domain.model.AchievementFact
import com.uniccomj.jivana.domain.model.AchievementHistory
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementMetric
import com.uniccomj.jivana.domain.model.AchievementProgress
import com.uniccomj.jivana.domain.model.AchievementProof
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

internal class EvaluateAchievements @Inject constructor() {
    operator fun invoke(
        history: AchievementHistory,
        preferred: Map<AchievementKey, List<String>> = emptyMap()
    ): List<AchievementEvaluation> {
        val result = AchievementResults(history.names, preferred)
        val cycles = history.cycles.sortedWith(compareBy({ it.cycle.startDate }, { it.cycle.id }))
        val executions = executionsByHabit(history, cycles)
        evaluateDates(result, executions.values.flatten())
        cycles.forEach { evaluateRegularity(result, it, history.closedThrough) }
        evaluateCycles(result, cycles)
        evaluateParallelAchievements(result, history, cycles, executions)
        return result.values()
    }

    private fun executionsByHabit(
        history: AchievementHistory,
        cycles: List<AchievementCycle>
    ): Map<String, List<AchievementFact>> {
        val owned = cycles.groupBy { it.cycle.habitId }
        return history.names.keys.associateWith { habitId ->
            val modern = owned[habitId].orEmpty().flatMap { it.executions.values }
            val legacy = history.legacyExecutions[habitId].orEmpty().filter { execution ->
                owned[habitId].orEmpty().none { execution.date in it.activeDates }
            }
            (modern + legacy).sortedWith(compareBy({ it.date }, { it.id }))
        }
    }

    private fun evaluateDates(result: AchievementResults, executions: List<AchievementFact>) {
        val dates = executions.groupBy { it.date }.toSortedMap().map { (date, facts) ->
            // A date remains valid when another execution still supports it.
            val witness = facts.minWith(compareBy({ it.source?.recordedAt }, { it.id }))
            witness.copy(id = "date:$date", detail = witness.id)
        }
        for (badge in AchievementBadge.entries.filter { it.metric == AchievementMetric.DATES }) {
            val key = AchievementKey(badge)
            result.progress(key, dates.size)
            val chosen = result.preferred(key).mapNotNull(dates.associateBy { it.id }::get)
            result.offer(
                key,
                chosen.takeIf { it.size == badge.threshold } ?: dates.take(badge.threshold)
            )
        }
    }

    private fun evaluateRegularity(
        result: AchievementResults,
        cycle: AchievementCycle,
        through: LocalDate
    ) {
        val metric = if (cycle.weekly) AchievementMetric.WEEKLY else AchievementMetric.DAILY
        val badges = AchievementBadge.entries.filter { it.metric == metric }
        val dates = cycle.activeDates.asSequence().filter { it <= through }.sorted()
        val expected = if (cycle.weekly) {
            dates.map(LocalDate::monday).distinct().filter {
                minOf(it.plusDays(6), cycle.cycle.calendar.settlementEndDate ?: LocalDate.MAX) <=
                    through
            }
        } else {
            dates.filter { cycle.cycle.schedule.isPlannedOn(it.dayOfWeek) }
        }
        val run = mutableListOf<AchievementFact>()
        for (start in expected) {
            val period = cycle.periods[start]
            when (period?.outcome) {
                HabitPeriodOutcome.FULL_SUCCESS -> {
                    if (period.effectiveTarget > 0) run += cycle.fact(period)
                    for (badge in badges) {
                        val key = AchievementKey(badge, cycle.cycle.habitId)
                        result.progress(key, run.size)
                        result.offer(key, run.takeLast(badge.threshold))
                    }
                }

                HabitPeriodOutcome.FAILURE, HabitPeriodOutcome.PENDING, null -> run.clear()

                else -> Unit
            }
        }
    }

    private fun evaluateCycles(result: AchievementResults, cycles: List<AchievementCycle>) {
        for ((habitId, history) in cycles.groupBy { it.cycle.habitId }) {
            val finals = history.mapNotNull { it.finalization }.sortedBy { it.date }
            for (badge in AchievementBadge.entries.filter {
                it.metric ==
                    AchievementMetric.FINALIZATIONS
            }) {
                val key = AchievementKey(badge, habitId)
                result.progress(key, finals.size)
                result.offer(key, finals.take(badge.threshold))
            }
            val byId = history.associateBy { it.cycle.id }
            val key = AchievementKey(AchievementBadge.CHAPTER, habitId)
            for (cycle in history) {
                val predecessor = byId[cycle.predecessorId]?.finalization
                val first = cycle.executions.values.minByOrNull { it.date }
                if (predecessor != null && first != null) {
                    result.progress(key, 1)
                    result.offer(
                        key,
                        listOf(first.copy(detail = "${first.id};${predecessor.detail}"))
                    )
                }
            }
        }
    }
}

internal data class AchievementEvaluation(
    val progress: AchievementProgress,
    val proof: AchievementProof?
)

internal class AchievementResults(
    private val names: Map<String, String>,
    private val preferred: Map<AchievementKey, List<String>>
) {
    private val progress = linkedMapOf<AchievementKey, Int>()
    private val proofs = mutableMapOf<AchievementKey, AchievementProof>()

    fun preferred(key: AchievementKey): List<String> = preferred[key].orEmpty()

    fun progress(key: AchievementKey, count: Int) {
        progress[key] = maxOf(progress[key] ?: 0, count)
    }

    fun offer(key: AchievementKey, facts: List<AchievementFact>, units: Int = facts.size) {
        if (units < key.badge.threshold) return
        val next = AchievementProof(facts)
        val existing = proofs[key]
        if (existing == null || next.keys == preferred(key)) proofs[key] = next
    }

    fun values(): List<AchievementEvaluation> = progress.map { (key, value) ->
        AchievementEvaluation(AchievementProgress(key, value, names[key.scope]), proofs[key])
    }
}

internal fun LocalDate.monday(): LocalDate =
    with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

internal fun AchievementCycle.fact(period: HabitPeriod): AchievementFact {
    val id = "period:${cycle.id}:${period.id.startDate}"
    return AchievementFact(
        id,
        period.endDate,
        periodSources[period.id.startDate],
        "$id:${period.revision}"
    )
}
