package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementCycle
import com.uniccomj.jivana.domain.model.AchievementFact
import com.uniccomj.jivana.domain.model.AchievementHistory
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementMetric
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

internal fun evaluateParallelAchievements(
    result: AchievementResults,
    history: AchievementHistory,
    cycles: List<AchievementCycle>,
    executions: Map<String, List<AchievementFact>>
) {
    firstParallelExecution(result, cycles, executions)
    val weeks = cycles.flatMap { cycle ->
        cycle.closedWeeks(history.closedThrough)
    }.distinct().sorted()
    val cyclesByHabit = cycles.groupBy { it.cycle.habitId }.toSortedMap()
    val tracker = PairRuns(result)
    for (week in weeks) {
        val dates = DayOfWeek.entries.indices.map { week.plusDays(it.toLong()) }
        val participants = cyclesByHabit.mapNotNull { (id, belonging) ->
            val parts = belonging.filter { cycle ->
                dates.any { day ->
                    day in cycle.activeDates ||
                        (
                            cycle.cycle.calendar.settlementEndDate?.let { day > it } != true &&
                                cycle.cycle.pauses.any { day in it }
                            )
                }
            }
            if (parts.isEmpty()) null else WeekParticipant(id, parts, dates)
        }
        val successes = participants.mapNotNull { it.success }
        offerGroups(result, successes, participants.size)
        tracker.onWeek(week, participants)
    }
    tracker.publishProgress()
}

private fun AchievementCycle.closedWeeks(through: LocalDate): List<LocalDate> {
    val end = minOf(through, cycle.calendar.settlementEndDate ?: through)
    return generateSequence(cycle.startDate.monday()) { it.plusWeeks(1) }
        .takeWhile { it.sunday() <= through && it <= end }
        .toList()
}

private fun firstParallelExecution(
    result: AchievementResults,
    cycles: List<AchievementCycle>,
    executions: Map<String, List<AchievementFact>>
) {
    val key = AchievementKey(AchievementBadge.NEW_CHALLENGE)
    for ((id, facts) in executions.entries.sortedWith(
        compareBy({
            it.value.firstOrNull()?.date
        }, { it.key })
    )) {
        val first = facts.firstOrNull()?.takeIf { fact ->
            cycles.any { it.cycle.habitId == id && fact.date in it.activeDates }
        } ?: continue
        for (other in cycles.filter { it.cycle.habitId != id && first.date in it.activeDates }) {
            result.progress(key, 1)
            result.offer(
                key,
                listOf(
                    first.copy(
                        id = "parallel:${first.id}:${other.cycle.id}",
                        detail = "${first.id};${other.cycle.habitId};${other.cycle.id}"
                    )
                )
            )
        }
    }
}

private fun offerGroups(result: AchievementResults, successes: List<AchievementFact>, active: Int) {
    for (badge in AchievementBadge.entries.filter { it.metric == AchievementMetric.GROUP }) {
        val key = AchievementKey(badge)
        result.progress(key, successes.size)
        if (active < badge.threshold) continue
        val chosen = result.preferred(key).mapNotNull(successes.associateBy { it.id }::get)
        result.offer(
            key,
            chosen.takeIf { it.size == badge.threshold } ?: successes.take(badge.threshold)
        )
    }
}

private class WeekParticipant(
    val id: String,
    parts: List<AchievementCycle>,
    days: List<LocalDate>
) {
    private val week = days.first()
    private val required = parts.flatMap { cycle ->
        val active = days.filter { it in cycle.activeDates }
        if (active.isEmpty()) {
            emptyList()
        } else if (cycle.weekly) {
            val period = cycle.periods[week]
            if (period != null && period.effectiveTarget == 0) {
                emptyList()
            } else {
                listOf(Obligation(active, period?.let(cycle::fact), period?.outcome))
            }
        } else {
            active.filter { cycle.cycle.schedule.isPlannedOn(it.dayOfWeek) }.map { date ->
                Obligation(
                    listOf(date),
                    cycle.periods[date]?.let(cycle::fact),
                    cycle.periods[date]?.outcome
                )
            }
        }
    }
    val waiting = required.any { it.outcome == null || it.outcome == HabitPeriodOutcome.PENDING }
    private val full = parts.singleOrNull { it.activeDates.containsAll(days) }
    val success = full?.let { cycle ->
        val execution = days.mapNotNull(cycle.executions::get).firstOrNull()
        if (execution == null || required.isEmpty() ||
            required.any { it.outcome != HabitPeriodOutcome.FULL_SUCCESS }
        ) {
            null
        } else {
            val proof = required.mapNotNull { it.fact } + execution
            AchievementFact(
                "week:$week:$id:${cycle.cycle.id}",
                days.last(),
                proof.mapNotNull { it.source }.maxByOrNull { it.recordedAt },
                proof.joinToString(";") { it.detail }
            )
        }
    }

    fun failedWith(other: WeekParticipant): Boolean = required.any { loss ->
        loss.outcome == HabitPeriodOutcome.FAILURE &&
            other.required.any { obligation -> loss.days.any { it in obligation.days } }
    }

    private data class Obligation(
        val days: List<LocalDate>,
        val fact: AchievementFact?,
        val outcome: HabitPeriodOutcome?
    )
}

private class PairRuns(private val result: AchievementResults) {
    private val key = AchievementKey(AchievementBadge.PAIR_03)
    private val runs = mutableMapOf<Pair<String, String>, MutableList<List<AchievementFact>>>()
    private val currentLengths = mutableMapOf<Pair<String, String>, Int>()
    private var previous: LocalDate? = null

    fun publishProgress() = result.progress(key, currentLengths.values.maxOrNull() ?: 0)

    fun onWeek(week: LocalDate, participants: List<WeekParticipant>) {
        if (previous?.plusWeeks(1) != week) {
            runs.clear()
            currentLengths.clear()
        }
        previous = week
        val present = participants.mapTo(hashSetOf()) { it.id }
        runs.keys.retainAll { it.first in present && it.second in present }
        currentLengths.keys.retainAll { it.first in present && it.second in present }
        for ((index, first) in participants.withIndex()) {
            for (second in participants.drop(index + 1)) {
                val pair = first.id to second.id
                val waiting = first.waiting || second.waiting
                val failed = first.failedWith(second) || second.failedWith(first)
                if (waiting || failed) {
                    // Unknown weeks cannot bridge a proven run. Re-evaluation restores it after settlement.
                    runs.remove(pair)
                    if (failed) currentLengths.remove(pair)
                } else if (first.success != null && second.success != null) {
                    val run = runs.getOrPut(pair) { mutableListOf() }
                    run.add(listOf(first.success, second.success))
                    currentLengths[pair] = run.size
                    result.offer(key, run.takeLast(key.badge.threshold).flatten(), run.size)
                }
            }
        }
    }
}

private fun LocalDate.sunday() = with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
