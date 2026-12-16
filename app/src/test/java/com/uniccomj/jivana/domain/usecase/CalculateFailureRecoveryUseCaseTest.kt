package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.FailureMoodDirective
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.JiveMood
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource

class CalculateFailureRecoveryUseCaseTest {
    private val monday = LocalDate.of(2026, 1, 5)
    private val calculate = CalculateFailureRecoveryUseCase()

    @ParameterizedTest
    @CsvSource(
        "1, false, MILD_DETERIORATION",
        "2, false, FURTHER_DETERIORATION",
        "3, false, MINIMUM",
        "4, true, MINIMUM",
        "5, true, MINIMUM"
    )
    fun `closed failures progress through F1 to F5`(
        count: Int,
        hidden: Boolean,
        mood: FailureMoodDirective
    ) {
        val result = calculate((0 until count).map { period(it, HabitPeriodOutcome.FAILURE) })
        assertEquals(count, result.consecutiveFailures)
        assertEquals(hidden, result.hidden)
        assertEquals(mood, result.latestMoodDirective?.moodDirective)
        val minimum = if (count >= 3) JiveMood.DEVASTATED else null
        assertEquals(minimum, result.latestMoodDirective?.minimumMood)
        assertEquals(1, result.episodes.size)
    }

    @ParameterizedTest
    @EnumSource(
        value = HabitPeriodOutcome::class,
        names = ["CONDITIONAL_SUCCESS", "PENDING", "NOT_APPLICABLE"]
    )
    fun `neutral and open results neither break nor extend a series`(neutral: HabitPeriodOutcome) {
        val periods = listOf(
            period(0, HabitPeriodOutcome.FAILURE),
            period(1, neutral),
            period(2, HabitPeriodOutcome.FAILURE)
        )
        val result = calculate(periods)
        assertEquals(2, result.consecutiveFailures)
        assertEquals(2, result.steps.size)
        assertFalse(result.hidden)
        val hidden = calculate(
            (0..3).map { period(it, HabitPeriodOutcome.FAILURE) } + period(4, neutral)
        )
        assertEquals(4, hidden.consecutiveFailures)
        assertEquals(true, hidden.hidden)
    }

    @Test
    fun `full success restores Jive and requests gradual recovery through existing scoring`() {
        val failures = (0..3).map { period(it, HabitPeriodOutcome.FAILURE) }
        val successes = (4..6).map { period(it, HabitPeriodOutcome.FULL_SUCCESS) }
        val restored = calculate(failures + successes.take(1))
        assertEquals(0, restored.consecutiveFailures)
        assertFalse(restored.hidden)
        assertEquals(successes.first(), restored.episodes.single().recoveredBy)
        assertEquals(
            FailureMoodDirective.GRADUAL_RECOVERY,
            restored.latestMoodDirective?.moodDirective
        )
        assertNull(restored.latestMoodDirective?.minimumMood)
        val repeatedSuccess = calculate(failures + successes)
        assertEquals(
            List(3) { FailureMoodDirective.GRADUAL_RECOVERY },
            repeatedSuccess.steps.takeLast(3).map { it.moodDirective }
        )
    }

    @Test
    fun `latest revisions define chronological state regardless of input order`() {
        val failures = (0..3).map { period(it, HabitPeriodOutcome.FAILURE) }
        val corrected = period(1, HabitPeriodOutcome.FULL_SUCCESS).copy(revision = 2)
        val stale = period(1, HabitPeriodOutcome.FAILURE).copy(revision = 1)
        val result = calculate((failures + corrected + stale).reversed())
        assertEquals(2, result.consecutiveFailures)
        assertFalse(result.hidden)
        assertEquals(result, calculate(failures.filter { it.id != corrected.id } + corrected))
    }

    @Test
    fun `a weekly failure counts once even when several completions are missing`() {
        val cycle = HabitCycle("cycle", "habit", monday, HabitCyclePolicyDefaults.newCycle)
        val weekly = SettleHabitPeriodsUseCase()(
            cycle,
            HabitSchedule.WeeklyTarget(7),
            emptyList(),
            emptyList(),
            monday.plusWeeks(5)
        )
        val result = calculate(weekly)
        assertEquals(5, result.consecutiveFailures)
        assertEquals(5, result.steps.size)
    }

    @Test
    fun `daily and legacy schedules exclude paused unplanned and out of cycle dates`() {
        val pause = HabitCyclePause(monday.plusDays(2), monday.plusDays(9))
        val cycle = HabitCycle(
            "cycle",
            "habit",
            monday,
            HabitCyclePolicyDefaults.newCycle,
            pauses = listOf(pause)
        )
        val settle = SettleHabitPeriodsUseCase()
        val daily =
            settle(cycle, HabitSchedule.Daily, emptyList(), emptyList(), monday.plusDays(10))
        assertEquals(3, calculate(daily).consecutiveFailures)
        val legacy = HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        val planned = settle(cycle, legacy, emptyList(), emptyList(), monday.plusDays(12))
        assertEquals(listOf(monday, monday.plusDays(11)), planned.map { it.id.startDate })
        assertEquals(2, calculate(planned).consecutiveFailures)
        val finished =
            settle(cycle, HabitSchedule.Daily, emptyList(), emptyList(), monday.plusDays(300))
        assertEquals(60, calculate(finished).consecutiveFailures)
        assertEquals(
            0,
            calculate(
                settle(
                    cycle,
                    HabitSchedule.Daily,
                    emptyList(),
                    emptyList(),
                    monday.minusDays(1)
                )
            ).consecutiveFailures
        )
    }

    private fun period(offset: Int, outcome: HabitPeriodOutcome): HabitPeriod {
        val date = monday.plusDays(offset.toLong())
        return HabitPeriod(
            HabitPeriodId("cycle", date),
            date,
            activeDays = if (outcome == HabitPeriodOutcome.NOT_APPLICABLE) 0 else 1,
            completedDays = if (outcome == HabitPeriodOutcome.FULL_SUCCESS) 1 else 0,
            effectiveTarget = 1,
            skipCount = if (outcome == HabitPeriodOutcome.CONDITIONAL_SUCCESS) 1 else 0,
            settledOn = date.plusDays(1).takeUnless { outcome == HabitPeriodOutcome.PENDING }
        )
    }
}
