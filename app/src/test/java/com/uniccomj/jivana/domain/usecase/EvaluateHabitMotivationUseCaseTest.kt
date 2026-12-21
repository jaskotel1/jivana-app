package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitCycleState
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.model.MotivationIntensity
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class EvaluateHabitMotivationUseCaseTest {
    private val evaluate = EvaluateHabitMotivationUseCase()

    @ParameterizedTest
    @CsvSource(
        "17:59:59.999,CALM",
        "18:00,WATCHFUL",
        "18:00:00.001,WATCHFUL",
        "21:59:59.999,WATCHFUL",
        "22:00,PUSHY",
        "22:00:00.001,PUSHY"
    )
    fun `daily uses inclusive time thresholds`(localTime: String, expected: MotivationIntensity) {
        val now = monday.atTime(LocalTime.parse(localTime)).atZone(warsaw)
        val result = evaluate(card(monday), now)
        assertEquals(expected, result.context.intensity)
        assertTrue(result.canPromptForGoalToday)
    }

    @Test
    fun `daily rewind from 22 to 17 returns a stable calm context in the same period`() {
        val habit = card(monday)
        val pushy = evaluate(habit, at(monday, 22)).context
        val calm = evaluate(habit, at(monday, 17)).context

        assertEquals(MotivationIntensity.PUSHY, pushy.intensity)
        assertEquals(MotivationIntensity.CALM, calm.intensity)
        assertEquals(pushy.copy(intensity = MotivationIntensity.CALM), calm)
        assertEquals(calm, evaluate(habit, at(monday, 17).plusSeconds(1)).context)
    }

    @Test
    fun `daily uses real time through forward and backward DST changes`() {
        for ((date, length) in listOf(
            LocalDate.of(2026, 3, 29) to 23L,
            LocalDate.of(2026, 10, 25) to 25L
        )) {
            val first = date.atStartOfDay(warsaw)
            val end = date.plusDays(1).atStartOfDay(warsaw)
            val result = evaluate(card(date, start = date), first)
            assertEquals(
                Duration.ofHours(length),
                Duration.between(first.toInstant(), result.validUntil)
            )
            assertEquals(end.minusHours(6).toInstant(), result.nextChangeAt)
            assertEquals(
                MotivationIntensity.WATCHFUL,
                evaluate(card(date, start = date), end.minusHours(6)).context.intensity
            )
        }
        val instant = at(monday, 18).toInstant()
        val daily = card(monday)
        assertEquals(
            MotivationIntensity.WATCHFUL,
            evaluate(daily, instant.atZone(warsaw)).context.intensity
        )
        assertEquals(
            MotivationIntensity.CALM,
            evaluate(daily, instant.atZone(ZoneId.of("UTC"))).context.intensity
        )
    }

    @Test
    fun `configured thresholds and a series change the assessment but preserve a steady context`() {
        val now = at(monday, 15)
        val custom = EvaluateHabitMotivationUseCase(
            MotivationPolicy(dailyWatchful = Duration.ofHours(10), failuresForWatchful = 3)
        )
        val daily = card(monday)
        assertEquals(MotivationIntensity.CALM, evaluate(daily, now).context.intensity)
        val customResult = custom(daily, now)
        assertEquals(MotivationIntensity.WATCHFUL, customResult.context.intensity)
        assertEquals(customResult, custom(daily, now))
        assertEquals(customResult.context, custom(daily, now.plusSeconds(5)).context)
        assertEquals(
            MotivationIntensity.WATCHFUL,
            evaluate(card(monday, failures = 2), now).context.intensity
        )
        assertThrows(IllegalArgumentException::class.java) {
            MotivationPolicy(dailyWatchful = Duration.ofHours(2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            MotivationPolicy(weeklyPushyWindowDays = 8)
        }
    }

    @ParameterizedTest
    @CsvSource("2,CALM", "3,WATCHFUL", "4,PUSHY", "5,ALARM")
    fun `weekly risk increases as opportunities run out`(
        offset: Long,
        expected: MotivationIntensity
    ) {
        val date = monday.plusDays(offset)
        val result = evaluate(card(date, weekly), at(date))
        assertEquals(expected, result.context.intensity)
        assertEquals(7 - offset.toInt(), result.progress!!.remainingOpportunities)
        assertEquals(expected != MotivationIntensity.ALARM, result.canPromptForGoalToday)
        assertEquals(expected != MotivationIntensity.ALARM, result.progress.thresholdReachable)
    }

    @Test
    fun `a completion today uses one opportunity without bringing the weekly window forward`() {
        val thursday = monday.plusDays(3)
        val everyDay = HabitSchedule.WeeklyTarget(7)
        val previous = (0L..2L).map(monday::plusDays).toSet()
        val before = evaluate(card(thursday, everyDay, previous), at(thursday))
        val after = evaluate(card(thursday, everyDay, previous + thursday), at(thursday))
        assertEquals(4, before.progress!!.remainingOpportunities)
        assertEquals(3, after.progress!!.remainingOpportunities)
        assertEquals(MotivationIntensity.WATCHFUL, after.context.intensity)
        assertEquals(before.context, after.context)
        assertFalse(after.canPromptForGoalToday)
    }

    @Test
    fun `skip changes reachability and a reached reduced threshold remains pending`() {
        val saturday = monday.plusDays(5)
        val now = at(saturday)
        val possible = evaluate(card(saturday, weekly, skips = 1), now)
        assertEquals(MotivationIntensity.PUSHY, possible.context.intensity)
        assertFalse(possible.progress!!.fullTargetReachable)
        assertTrue(possible.progress.thresholdReachable)

        val completions = setOf(monday, saturday)
        val reduced = evaluate(card(saturday, weekly, completions, skips = 1), now)
        assertEquals(MotivationEvent.SKIP_THRESHOLD_REACHED, reduced.context.event)
        assertEquals(HabitPeriodOutcome.PENDING, reduced.progress!!.period.outcome)
        assertFalse(reduced.canPromptForGoalToday)
        val undone = evaluate(card(saturday, weekly, completions), now)
        assertEquals(MotivationIntensity.PUSHY, undone.context.intensity)
        val zero = evaluate(card(saturday, weekly, skips = 3), now)
        assertEquals(0, zero.progress!!.missingToThreshold)
        assertEquals(MotivationEvent.SKIP_THRESHOLD_REACHED, zero.context.event)
    }

    @Test
    fun `recorded full goal outranks skip and failures with or without extra weekly completions`() {
        val wednesday = monday.plusDays(2)
        val dates = setOf(monday, monday.plusDays(1), wednesday)
        val result =
            evaluate(card(wednesday, weekly, dates, skips = 1, failures = 4), at(wednesday))
        assertEquals(MotivationEvent.TARGET_REACHED, result.context.event)
        assertEquals(MotivationIntensity.CALM, result.context.intensity)
        assertEquals(HabitPeriodOutcome.PENDING, result.progress!!.period.outcome)
        assertFalse(result.canPromptForGoalToday)
        val thursday = wednesday.plusDays(1)
        val extra = evaluate(card(thursday, weekly, dates + thursday), at(thursday))
        assertEquals(4, extra.progress!!.period.completedDays)
        assertEquals(result.context, extra.context)

        val skipped = evaluate(card(monday, skips = 1), at(monday))
        assertEquals(MotivationEvent.DAILY_SKIPPED, skipped.context.event)
        assertEquals(
            MotivationEvent.TARGET_REACHED,
            evaluate(card(monday, completed = setOf(monday)), at(monday)).context.event
        )
    }

    @Test
    fun `projected active dates determine partial weeks pause resume and the end of day sixty`() {
        val saturday = monday.plusDays(5)
        val friday = saturday.minusDays(1)
        val partial = evaluate(card(saturday, weekly, start = friday), at(saturday))
        assertEquals(2, partial.progress!!.period.effectiveTarget)
        assertEquals(MotivationIntensity.PUSHY, partial.context.intensity)
        val pause = HabitCyclePause(friday)
        assertEquals(
            MotivationEvent.PAUSED,
            evaluate(card(saturday, weekly, pauses = listOf(pause)), at(saturday)).context.event
        )
        val resumed =
            evaluate(
                card(saturday, weekly, pauses = listOf(pause.copy(resumeDate = saturday))),
                at(saturday)
            )
        assertEquals(6, resumed.progress!!.period.activeDays)
        assertEquals(2, resumed.progress.remainingOpportunities)
        val day60 = monday.plusDays(59)
        val last = evaluate(card(day60, weekly), at(day60))
        assertEquals(day60, last.progress!!.period.endDate)
        assertEquals(2, last.progress.period.effectiveTarget)
        val day61 = day60.plusDays(1)
        assertEquals(MotivationEvent.COMPLETED, evaluate(card(day61), at(day61)).context.event)
    }

    @Test
    fun `future inactive and rewound contexts stay silent and a new period gets a new identity`() {
        val tomorrow = monday.plusDays(1)
        val future = card(monday, start = tomorrow)
        assertEquals(MotivationEvent.SCHEDULED, evaluate(future, at(monday)).context.event)
        assertEquals(
            MotivationEvent.SCHEDULED,
            evaluate(future.copy(currentCycle = null), at(monday)).context.event
        )
        assertEquals(
            MotivationEvent.NO_CYCLE,
            evaluate(card(monday).copy(currentCycle = null), at(monday)).context.event
        )
        val legacy = HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY))
        assertEquals(
            MotivationEvent.NO_OBLIGATION,
            evaluate(card(tomorrow, legacy), at(tomorrow)).context.event
        )
        assertEquals(
            MotivationIntensity.PUSHY,
            evaluate(card(monday, legacy), at(monday, 22)).context.intensity
        )
        assertEquals(
            MotivationEvent.NO_OBLIGATION,
            evaluate(card(monday, weekly, observed = tomorrow), at(monday)).context.event
        )

        val sunday = monday.plusDays(6)
        val nextMonday = sunday.plusDays(1)
        val oldPeriod = evaluate(card(sunday, weekly), at(sunday)).context
        val newPeriod = evaluate(card(nextMonday, weekly), at(nextMonday, 0)).context
        assertEquals(HabitPeriodId("cycle", monday), oldPeriod.periodId)
        assertEquals(HabitPeriodId("cycle", nextMonday), newPeriod.periodId)
        assertEquals(MotivationIntensity.CALM, newPeriod.intensity)
    }

    private fun card(
        date: LocalDate,
        schedule: HabitSchedule = HabitSchedule.Daily,
        completed: Set<LocalDate> = emptySet(),
        skips: Int = 0,
        failures: Int = 0,
        start: LocalDate = monday,
        pauses: List<HabitCyclePause> = emptyList(),
        observed: LocalDate = date
    ): HomeHabit {
        val cycle =
            HabitCycle(
                "cycle",
                "habit",
                start,
                HabitCyclePolicyDefaults.newCycle,
                pauses = pauses,
                schedule = schedule
            )
        val periodDate = if (schedule is HabitSchedule.WeeklyTarget) {
            date.minusDays(date.dayOfWeek.ordinal.toLong())
        } else {
            date
        }
        val neutral = (1..skips).map { HabitSkip(HabitPeriodId(cycle.id, periodDate), it) }
        val periods = SettleHabitPeriodsUseCase()(cycle, schedule, completed, neutral, observed)
        val active = periods.firstOrNull { date in it.id.startDate..it.endDate }
        return HomeHabit(
            Habit("habit", "Habit", null, schedule, start),
            HomeHabitCycle(
                cycle,
                HabitCycleState(cycle.id, cycle.progressOn(date), HabitAllowance(2, 0), null, null),
                HabitSkipState(cycle.id, 3, periods, emptyList(), active, date, true, true),
                completed,
                observed,
                0L,
                null,
                failures
            ),
            true,
            false
        )
    }

    private fun at(date: LocalDate, hour: Int = 9): ZonedDateTime =
        date.atTime(hour, 0).atZone(warsaw)

    private companion object {
        val monday: LocalDate = LocalDate.of(2026, 1, 5)
        val warsaw: ZoneId = ZoneId.of("Europe/Warsaw")
        val weekly = HabitSchedule.WeeklyTarget(3)
    }
}
