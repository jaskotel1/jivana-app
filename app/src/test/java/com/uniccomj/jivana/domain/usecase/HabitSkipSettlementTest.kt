package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class HabitSkipSettlementTest {
    private val monday = LocalDate.of(2026, 1, 5)
    private val cycle = HabitCycle("cycle", "habit", monday, HabitCyclePolicyDefaults.newCycle)
    private val settle = SettleHabitPeriodsUseCase()
    private val weekly = HabitSchedule.WeeklyTarget(3)

    @ParameterizedTest
    @CsvSource(
        "2, 0, FAILURE",
        "1, 1, FAILURE",
        "2, 1, CONDITIONAL_SUCCESS",
        "3, 0, FULL_SUCCESS",
        "3, 1, FULL_SUCCESS",
        "0, 3, CONDITIONAL_SUCCESS"
    )
    fun `weekly outcomes apply Skip after the original target`(
        completed: Int,
        skipCount: Int,
        outcome: HabitPeriodOutcome
    ) {
        val dates = (0 until completed).map { monday.plusDays(it.toLong()) }
        val skips = (1..skipCount).map { HabitSkip(HabitPeriodId(cycle.id, monday), it) }
        val period = settle(cycle, weekly, dates, skips, monday.plusWeeks(1)).first()
        assertEquals(outcome, period.outcome)
        assertEquals(3, period.effectiveTarget)
        assertEquals(3 - skipCount, period.requiredAfterSkip)
        assertEquals(completed, period.completedDays)
        assertEquals(cycle.calendar.endDate, cycle.copy().calendar.endDate)
    }

    @Test
    fun `daily outcomes keep pending neutral success full success and failure distinct`() {
        val skip = HabitSkip(HabitPeriodId(cycle.id, monday), 1)
        val pending = settle(cycle, HabitSchedule.Daily, emptyList(), listOf(skip), monday).single()
        assertEquals(HabitPeriodOutcome.PENDING, pending.outcome)
        val neutral =
            settle(cycle, HabitSchedule.Daily, emptyList(), listOf(skip), monday.plusDays(1))
        assertEquals(HabitPeriodOutcome.CONDITIONAL_SUCCESS, neutral.first().outcome)
        assertEquals(0, neutral.first().completedDays)
        val actual =
            settle(cycle, HabitSchedule.Daily, listOf(monday), listOf(skip), monday.plusDays(1))
        assertEquals(HabitPeriodOutcome.FULL_SUCCESS, actual.first().outcome)
        val missed =
            settle(cycle, HabitSchedule.Daily, emptyList(), emptyList(), monday.plusDays(1))
        assertEquals(HabitPeriodOutcome.FAILURE, missed.first().outcome)
    }

    @Test
    fun `partial week prorates first and a completely paused week has no outcome`() {
        val pause = HabitCyclePause(monday.plusDays(4), monday.plusWeeks(2))
        val paused = cycle.copy(pauses = listOf(pause))
        val skip = HabitSkip(HabitPeriodId(cycle.id, monday), 1)
        val weeks = settle(paused, weekly, listOf(monday), listOf(skip, skip), monday.plusWeeks(2))
        assertEquals(2, weeks.size)
        assertEquals(4, weeks.first().activeDays)
        assertEquals(2, weeks.first().effectiveTarget)
        assertEquals(1, weeks.first().requiredAfterSkip)
        assertEquals(HabitPeriodOutcome.CONDITIONAL_SUCCESS, weeks.first().outcome)
        assertEquals(monday.plusWeeks(2), weeks.last().id.startDate)
    }
}
