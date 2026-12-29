package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.CyclePointsEvent
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.ProgressCycle
import com.uniccomj.jivana.domain.model.ProgressCycleStatus
import com.uniccomj.jivana.domain.model.ProgressDayStatus
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.model.recordedExecutions
import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReadProgressHistoryTest {
    private val start = LocalDate.of(2026, 12, 28)

    @Test
    fun fullSuccessUsesAllSettledObligationsAndNeutralPeriodsPreserveStreak() {
        val periods = listOf(
            period(0),
            period(1, count = 0, skip = 1),
            period(3),
            period(4, count = 0),
            period(5),
            period(6, count = 0, skip = 1),
            period(7, active = 0, count = 0),
            period(8, open = true)
        )
        val result = CalculateProgressStatisticsUseCase()(periods.reversed())
        assertEquals(ProgressStatistics(3, 6, 1, 2), result)
        assertEquals(50, result.percentage)
        val failed = CalculateProgressStatisticsUseCase()(listOf(period(4, count = 0)))
        assertEquals(0, failed.percentage)
        assertNull(CalculateProgressStatisticsUseCase()(listOf(period(8, open = true))).percentage)
    }

    @Test
    fun executionAndSkipCoexistWhileUnsettledAbsenceIsPending() {
        val history = history(
            executions = setOf(start),
            periods = listOf(period(0, skip = 1), period(1, count = 0, open = true))
        )
        assertEquals(ProgressDayStatus.COMPLETED, history.day(start).status)
        assertTrue(history.day(start).skipped)
        assertEquals(ProgressDayStatus.PENDING, history.day(start.plusDays(1)).status)
        assertEquals(ProgressDayStatus.OUTSIDE, history.day(start.minusDays(1)).status)
    }

    @Test
    fun weeklyNeutralityRequiresPauseAndCannotBeInferredFromAnAbsentRow() {
        val pause = HabitCyclePause(start.plusWeeks(1), start.plusWeeks(2))
        val history = history(
            schedule = HabitSchedule.WeeklyTarget(3),
            pauses = listOf(pause),
            periods = listOf(period(0, count = 2).copy(endDate = start.plusDays(6))),
            today = start.plusWeeks(4)
        )
        assertEquals(listOf(start.plusWeeks(1), start), history.weeks().map { it.id.startDate })
        assertEquals(HabitPeriodOutcome.NOT_APPLICABLE, history.weeks().first().outcome)
        assertEquals(ProgressDayStatus.PAUSED, history.day(start.plusWeeks(1)).status)
        assertEquals(ProgressDayStatus.NO_ENTRY, history.day(start.plusDays(1)).status)
    }

    @Test
    fun legacyDaysAndEarlierCorrectionDuringPauseUseTheCycleCalendar() {
        val history = history(
            schedule = HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY)),
            pauses = listOf(HabitCyclePause(start.plusDays(2))),
            today = start.plusDays(4)
        )
        assertEquals(
            setOf(start),
            history.cycle.recordedExecutions(listOf(start, start, start.plusDays(1)), history.today)
        )
        assertEquals(ProgressDayStatus.NO_OBLIGATION, history.day(start.plusDays(1)).status)
        assertEquals(
            HabitCompletionRejection.PAUSED,
            history.correctionRejection(start.plusDays(3))
        )
        assertNull(history.correctionRejection(start))
        assertEquals(
            HabitCompletionRejection.FUTURE_DATE,
            history.correctionRejection(start.plusDays(6))
        )
    }

    @Test
    fun ledgerBalancesFollowSequenceAcrossResetAndClockRollback() {
        val history = listOf(
            event("award", CyclePointsOperation.AWARD, 10, 10),
            event("reset", CyclePointsOperation.RESET, -10, 20),
            event("correction", CyclePointsOperation.ADJUSTMENT, 0, 5),
            event("later", CyclePointsOperation.AWARD, 10, 6)
        ).withHistoricalBalances()
        assertEquals(listOf("later", "correction", "reset", "award"), history.map { it.event.id })
        assertEquals(listOf(10L, 0L, 0L, 10L), history.map { it.balance })
        assertFalse(history[1].event.createdAt > history.last().event.createdAt)
    }

    private fun history(
        schedule: HabitSchedule = HabitSchedule.Daily,
        executions: Set<LocalDate> = emptySet(),
        periods: List<HabitPeriod> = emptyList(),
        pauses: List<HabitCyclePause> = emptyList(),
        today: LocalDate = start.plusDays(1)
    ): ProgressHistory {
        val habit = Habit("habit", "Walk", null, schedule, start)
        val cycle = HabitCycle(
            "cycle",
            habit.id,
            start,
            HabitCyclePolicyDefaults.newCycle,
            pauses = pauses,
            schedule = schedule
        )
        return ProgressHistory(
            habit, ProgressCycle(cycle, 1, ProgressCycleStatus.ACTIVE, null, null), today,
            today, executions, periods, emptyList(), 0, emptyList(), emptyMap()
        )
    }

    private fun period(
        index: Long,
        count: Int = 1,
        skip: Int = 0,
        active: Int = 1,
        open: Boolean = false
    ): HabitPeriod {
        val date = start.plusDays(index)
        return HabitPeriod(
            HabitPeriodId("cycle", date),
            date,
            active,
            count,
            1,
            skip,
            date.plusDays(1).takeUnless { open }
        )
    }

    private fun event(id: String, operation: CyclePointsOperation, delta: Long, time: Long) =
        CyclePointsEvent(id, "cycle", operation, delta, Instant.ofEpochSecond(time))
}
