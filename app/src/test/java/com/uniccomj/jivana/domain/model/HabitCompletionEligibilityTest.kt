package com.uniccomj.jivana.domain.model

import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HabitCompletionEligibilityTest {
    private val start = LocalDate.of(2026, 1, 5)
    private val daily = Habit("habit", "Read", null, HabitSchedule.Daily, start)
    private val cycle = HabitCycle("cycle", daily.id, start, HabitCyclePolicyDefaults.newCycle)

    @Test
    fun earliestAndSixtiethCycleDatesAreInclusive() {
        val end = start.plusDays(59)
        assertEquals(HabitCompletionRejection.BEFORE_START, rejection(start.minusDays(1), end))
        assertNull(rejection(start, end))
        assertNull(rejection(end, end))
        assertEquals(
            HabitCompletionRejection.AFTER_END,
            rejection(end.plusDays(1), end.plusDays(1))
        )
        assertEquals(HabitCompletionRejection.COMPLETED, rejection(start, end.plusDays(1)))
    }

    @Test
    fun pauseShiftsSixtiethDateAndLeavesEarlierDatesEligible() {
        val pause = start.plusDays(7)
        val resume = pause.plusDays(3)
        val open = cycle.copy(pauses = listOf(HabitCyclePause(pause)))
        val resumed = cycle.copy(pauses = listOf(HabitCyclePause(pause, resume)))
        val end = start.plusDays(62)
        assertNull(rejection(start, pause.plusYears(3), open))
        assertEquals(HabitCompletionRejection.PAUSED, rejection(pause, resume, open))
        assertEquals(
            HabitCompletionRejection.PAUSED,
            rejection(resume.minusDays(1), resume, resumed)
        )
        assertNull(rejection(resume, resume, resumed))
        assertNull(rejection(end, end, resumed))
        assertEquals(
            HabitCompletionRejection.AFTER_END,
            rejection(end.plusDays(1), end.plusDays(1), resumed)
        )
        assertEquals(HabitCompletionRejection.COMPLETED, rejection(start, end.plusDays(1), resumed))
    }

    @Test
    fun futureCheckUsesTodayAndTerminalStatusUsesPersistedObservation() {
        val today = start.plusDays(3)
        val observed = start.plusDays(60)
        assertEquals(
            HabitCompletionRejection.FUTURE_DATE,
            completionRejection(daily, cycle, today.plusDays(1), today, observed, hasPlan = true)
        )
        assertEquals(
            HabitCompletionRejection.COMPLETED,
            completionRejection(daily, cycle, start, today, observed, hasPlan = true)
        )
        assertEquals(
            HabitCompletionRejection.ARCHIVED,
            rejection(start, today, cycle.copy(archivedOn = start.plusDays(4)))
        )
    }

    @Test
    fun existingScheduleRowsDoNotBypassTheCycleStartOrLegacyWeekdays() {
        val legacy = daily.copy(schedule = HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY)))
        val tuesday = start.plusDays(1)
        val delayed = cycle.copy(startDate = start.plusWeeks(1))
        assertEquals(
            HabitCompletionRejection.BEFORE_START,
            completionRejection(legacy, delayed, start, delayed.startDate, null, hasPlan = true)
        )
        assertEquals(
            HabitCompletionRejection.UNSCHEDULED,
            completionRejection(legacy, cycle, tuesday, tuesday, null, hasPlan = true)
        )
        assertNull(completionRejection(null, null, start, start, null, hasPlan = true))
        assertEquals(
            HabitCompletionRejection.NOT_FOUND,
            completionRejection(null, null, start, start, null, hasPlan = false)
        )
        val weekly = daily.copy(schedule = HabitSchedule.WeeklyTarget(1))
        assertNull(completionRejection(weekly, cycle, tuesday, tuesday, null, hasPlan = false))
    }

    private fun rejection(date: LocalDate, today: LocalDate, calendar: HabitCycle = cycle) =
        completionRejection(daily, calendar, date, today, observedThrough = null, hasPlan = true)
}
