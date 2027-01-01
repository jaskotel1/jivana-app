package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementCycle
import com.uniccomj.jivana.domain.model.AchievementFact
import com.uniccomj.jivana.domain.model.AchievementHistory
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementMetric
import com.uniccomj.jivana.domain.model.AchievementOrigin
import com.uniccomj.jivana.domain.model.AchievementSource
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EvaluateAchievementsTest {
    private val evaluate = EvaluateAchievements()
    private val monday = LocalDate.of(2026, 12, 7)
    private val timestamp = Instant.parse("2026-12-07T18:00:00Z")

    @Test
    fun eachBadgeHasAUniqueKeyAndQualifiesOnlyAtItsBoundary() {
        val badges = AchievementBadge.entries
        assertEquals(23, badges.map { it.id }.toSet().size)
        for (badge in badges) {
            for (count in (badge.threshold - 1)..(badge.threshold + 1)) {
                val evaluation = evaluate(fixture(badge.metric, count)).firstOrNull {
                    it.progress.key.badge == badge
                }
                assertEquals(
                    count >= badge.threshold,
                    evaluation?.proof != null,
                    "${badge.id} at $count"
                )
            }
        }
    }

    @Test
    fun sameLocalDateFromTwoHabitsCountsOnceAndAnAlternativePreservesItsKey() {
        val a = cycle("a", days = 1)
        val b = cycle("b", days = 1)
        val simultaneous = evaluate(history(a, b)).single {
            it.progress.key.badge ==
                AchievementBadge.FIRST
        }
        val onlyB = evaluate(history(b)).single { it.progress.key.badge == AchievementBadge.FIRST }
        assertEquals(1, simultaneous.progress.count)
        assertEquals(simultaneous.proof?.keys, onlyB.proof?.keys)
    }

    @Test
    fun weeklyNeutralPauseAndConditionalDoNotAddUnitsAndFailureBreaksTheSequence() {
        val active = cycle("a", days = 5, weekly = true)
        val skipWeek = monday.plusWeeks(1)
        val period = active.periods.getValue(skipWeek)
        val conditional = active.copy(
            periods =
                active.periods + (skipWeek to period.copy(completedDays = 0, skipCount = 1))
        )
        assertNotNull(evaluate(history(conditional)).proof(AchievementBadge.WEEKLY_03))
        val failed = active.copy(
            periods =
                active.periods + (monday.plusWeeks(2) to period.copy(completedDays = 0)).let {
                    it.first to it.second.copy(id = HabitPeriodId(active.cycle.id, it.first))
                }
        )
        assertNull(evaluate(history(failed)).proof(AchievementBadge.WEEKLY_03))
        val a = cycle("a", days = 4, weekly = true, pauseAtWeek = 1)
        val b = cycle("b", days = 4, weekly = true, pauseAtWeek = 1)
        assertNotNull(evaluate(history(a, b)).proof(AchievementBadge.PAIR_03))
    }

    @Test
    fun parallelMixedSchedulesNeedFullSharedWeekPeriodsAndActualExecutions() {
        val daily = cycle("a", days = 7)
        val weekly = cycle("b", days = 1, weekly = true)
        assertNotNull(evaluate(history(daily, weekly)).proof(AchievementBadge.GROUP_02))
        assertNull(
            evaluate(
                history(daily, weekly.copy(executions = emptyMap()))
            ).proof(AchievementBadge.GROUP_02)
        )
        assertNull(
            evaluate(
                history(daily, weekly.copy(periods = emptyMap()))
            ).proof(AchievementBadge.GROUP_02)
        )
        val partial = cycle("b", days = 1, weekly = true, start = monday.plusDays(1))
        assertNull(evaluate(history(daily, partial)).proof(AchievementBadge.GROUP_02))
        assertNotNull(
            evaluate(
                history(daily.copy(executions = emptyMap()), weekly)
            ).proof(AchievementBadge.NEW_CHALLENGE)
        )
    }

    @Test
    fun differentPairCannotBridgeAWeekButAThirdParticipantDoesNotResetTheExistingPair() {
        val a = cycle("a", days = 3, weekly = true)
        val b = cycle("b", days = 3, weekly = true, pauseAtWeek = 1)
        val c = cycle("c", days = 1, weekly = true, start = monday.plusWeeks(1))
        assertNull(evaluate(history(a, b, c)).proof(AchievementBadge.PAIR_03))
        assertNotNull(
            evaluate(
                history(a, cycle("b", days = 3, weekly = true), c)
            ).proof(AchievementBadge.PAIR_03)
        )
    }

    @Test
    fun samePairContinuesAcrossCycleBoundaryWithoutCombiningIndividualRuns() {
        val first =
            cycle(
                "a",
                days = 1,
                weekly = true,
                start = monday.minusDays(53),
                suffix = "1",
                finals = true
            )
        val lastWeek = cycle("a", days = 1, weekly = true, suffix = "1")
        val predecessor = first.copy(executions = lastWeek.executions, periods = lastWeek.periods)
        val successor = cycle(
            "a",
            days = 2,
            weekly = true,
            start = monday.plusWeeks(1),
            suffix = "2"
        )
            .copy(predecessorId = predecessor.cycle.id)
        val partner = cycle("b", days = 3, weekly = true)
        val results = evaluate(history(predecessor, successor, partner))
        assertNotNull(results.proof(AchievementBadge.PAIR_03))
        assertNull(
            results.single {
                it.progress.key ==
                    AchievementKey(AchievementBadge.WEEKLY_03, "a")
            }.proof
        )
        assertNotNull(results.proof(AchievementBadge.CHAPTER))
        assertNull(
            evaluate(
                history(predecessor.copy(finalization = null), successor, partner)
            ).proof(AchievementBadge.CHAPTER)
        )
    }

    @Test
    fun clockVerifiesExactBoundaryAndReplacementEvenAfterRestartOrClockRollback() {
        val old = cycle("a", days = 1).withExecutionSource(timestamp, AchievementOrigin.LIVE)
        val proof = evaluate(history(old)).single {
            it.progress.key.badge == AchievementBadge.FIRST
        }
        val due = timestamp.plus(Duration.ofHours(48))
        fun decision(at: Instant, started: Instant? = timestamp, through: LocalDate = monday) =
            resolve(proof, started, at, through)
        assertNull(decision(due.minusMillis(1))?.earnedAt)
        assertEquals(due, decision(due)?.earnedAt)
        assertEquals(due.plusMillis(1), decision(due.plusMillis(1))?.earnedAt)
        assertNull(decision(timestamp.minus(Duration.ofHours(1)))?.earnedAt)
        assertNull(decision(due, through = monday.minusDays(1))?.earnedAt)
        val correction = old.withExecutionSource(
            timestamp.plusSeconds(60),
            AchievementOrigin.CORRECTION
        )
        val updated = evaluate(history(correction)).single {
            it.progress.key.badge ==
                AchievementBadge.FIRST
        }
        assertNull(resolve(updated, timestamp, due, monday)?.earnedAt)
        assertEquals(
            AchievementOrigin.CORRECTION,
            resolve(updated, timestamp, due.plusSeconds(60), monday)?.origin
        )
        assertNull(
            evaluate(history(old.copy(executions = emptyMap()))).proof(AchievementBadge.FIRST)
        )
    }

    @Test
    fun closedHistoryAndFinalizationCanGrantImmediatelyWhileOpenHistoryWaits() {
        val historical = cycle("a", days = 1, finals = true)
        val first = evaluate(history(historical)).single {
            it.progress.key.badge ==
                AchievementBadge.FIRST
        }
        assertEquals(timestamp, resolve(first, null, timestamp, monday)?.earnedAt)
        val open = resolve(first, null, timestamp, monday.minusDays(1))
        assertNull(open?.earnedAt)
        assertNull(
            resolve(first, open?.candidateAt, timestamp.plusSeconds(1), monday)?.earnedAt
        )
        val final = evaluate(history(historical)).single {
            it.progress.key.badge ==
                AchievementBadge.FINAL_01
        }
        assertEquals(
            timestamp,
            resolve(final, null, timestamp, monday.plusDays(59))?.earnedAt
        )
        assertTrue(final.proof!!.keys.single().startsWith("final:"))
    }

    @Test
    fun currentProgressResetsOnFailureButRetainsThePreviousQualifiedProof() {
        val daily = cycle("a", days = 8)
        val day = monday.plusDays(7)
        val failedDay = daily.periods.getValue(day).copy(completedDays = 0)
        val corrected = daily.copy(periods = daily.periods + (day to failedDay))
        val dailyResult = evaluate(history(corrected)).single {
            it.progress.key.badge == AchievementBadge.DAILY_07
        }
        assertEquals(0, dailyResult.progress.count)
        assertNotNull(dailyResult.proof)

        val a = cycle("a", days = 4, weekly = true)
        val b = cycle("b", days = 4, weekly = true)
        val week = monday.plusWeeks(3)
        val failedWeek = b.periods.getValue(week).copy(completedDays = 0)
        val changed = b.copy(periods = b.periods + (week to failedWeek))
        val through = week.plusDays(6)
        val pairResult = evaluate(history(a, changed).copy(closedThrough = through)).single {
            it.progress.key.badge == AchievementBadge.PAIR_03
        }
        assertEquals(0, pairResult.progress.count)
        assertNotNull(pairResult.proof)
    }

    private fun resolve(
        evaluation: AchievementEvaluation,
        previous: Instant?,
        now: Instant,
        closedThrough: LocalDate
    ) = resolveAchievement(
        evaluation.progress.key.badge.metric,
        checkNotNull(evaluation.proof),
        previous,
        now,
        closedThrough
    )

    private fun fixture(metric: AchievementMetric, count: Int): AchievementHistory = when (metric) {
        AchievementMetric.DATES -> AchievementHistory(
            monday.plusDays(400),
            mapOf("a" to "a"),
            emptyList(),
            mapOf(
                "a" to
                    (0 until count).map { offset ->
                        AchievementFact("execution:$offset", monday.plusDays(offset.toLong()))
                    }
            )
        )

        AchievementMetric.DAILY -> history(cycle("a", count))

        AchievementMetric.WEEKLY -> history(cycle("a", count, weekly = true))

        AchievementMetric.FINALIZATIONS -> history(
            *(0 until count).map {
                cycle("a", 1, start = monday.plusDays(it * 60L), suffix = "$it", finals = true)
            }.toTypedArray()
        )

        AchievementMetric.SUCCESSOR -> {
            val a = cycle("a", 1, suffix = "1", finals = true)
            history(
                a,
                cycle(
                    "a",
                    count,
                    start = monday.plusDays(60),
                    suffix = "2"
                ).copy(predecessorId = a.cycle.id)
            )
        }

        AchievementMetric.PARALLEL_START -> history(cycle("a", 0), cycle("b", count))

        AchievementMetric.GROUP -> history(
            *(0 until count).map {
                cycle("$it", 1, weekly = true)
            }.toTypedArray()
        )

        AchievementMetric.PAIR -> history(
            cycle("a", count, weekly = true),
            cycle("b", count, weekly = true)
        )
    }

    private fun cycle(
        id: String,
        days: Int,
        weekly: Boolean = false,
        start: LocalDate = monday,
        suffix: String = "",
        finals: Boolean = false,
        pauseAtWeek: Long? = null
    ): AchievementCycle {
        val key = "$id:$suffix"
        val pauses = pauseAtWeek?.let {
            listOf(HabitCyclePause(start.plusWeeks(it), start.plusWeeks(it + 1)))
        }.orEmpty()
        val cycle = HabitCycle(
            key,
            id,
            start,
            HabitCyclePolicyDefaults.newCycle,
            pauses = pauses,
            schedule = if (weekly) HabitSchedule.WeeklyTarget(1) else HabitSchedule.Daily
        )
        val step = if (weekly) 7L else 1L
        val dates = (0 until days).map { start.plusDays(it * step) }.filter {
            it in
                cycle.calendar.activeDates
        }
        val executions = dates.associateWith { date ->
            AchievementFact("execution:$key:$date", date)
        }
        val periods = dates.associate { date ->
            val starts = if (weekly) date.monday() else date
            val end = if (weekly) starts.plusDays(6) else date
            starts to
                HabitPeriod(
                    HabitPeriodId(key, starts),
                    end,
                    step.toInt(),
                    1,
                    1,
                    settledOn = end.plusDays(1)
                )
        }
        val final = cycle.calendar.endDate?.takeIf {
            finals
        }?.let { AchievementFact("final:$key", it) }
        return AchievementCycle(cycle, executions, periods, emptyMap(), final)
    }

    private fun history(vararg cycles: AchievementCycle) = AchievementHistory(
        cycles.mapNotNull { it.cycle.calendar.endDate }.maxOrNull() ?: monday,
        cycles.associate { it.cycle.habitId to it.cycle.habitId },
        cycles.toList(),
        emptyMap()
    )

    private fun AchievementCycle.withExecutionSource(at: Instant, origin: AchievementOrigin) = copy(
        executions = executions.mapValues { (_, value) ->
            value.copy(source = AchievementSource(at, origin))
        }
    )

    private fun List<AchievementEvaluation>.proof(badge: AchievementBadge) =
        firstOrNull { it.progress.key.badge == badge && it.proof != null }?.proof
}
