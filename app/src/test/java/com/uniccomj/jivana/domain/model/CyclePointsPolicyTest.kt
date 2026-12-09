package com.uniccomj.jivana.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

class CyclePointsPolicyTest {
    private val policy = CyclePointsPolicy()
    private val date = LocalDate.of(2026, 1, 5)
    private val period =
        HabitPeriod(HabitPeriodId("cycle", date), date, 1, 1, 1, settledOn = date.plusDays(1))

    @Test
    fun `daily and legacy successes award ten and weekly awards more`() {
        assertEquals(10, policy.fullReward(HabitSchedule.Daily))
        assertEquals(10, policy.fullReward(HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY))))
        assertTrue(policy.weeklyFullSuccess > policy.dailyFullSuccess)
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 2, 3, 4, 5, 6, 7])
    fun `weekly reward stays fifty regardless of target active days or overachievement`(
        target: Int
    ) {
        val schedule = HabitSchedule.WeeklyTarget(target)
        val partialWeek = period.copy(activeDays = 1, completedDays = 3, effectiveTarget = 1)
        assertEquals(50, policy.fullReward(schedule))
        assertEquals(50, policy.reward(partialWeek, policy.fullReward(schedule)))
    }

    @ParameterizedTest
    @EnumSource(
        value = HabitPeriodOutcome::class,
        names = ["CONDITIONAL_SUCCESS", "FAILURE", "PENDING", "NOT_APPLICABLE"]
    )
    fun `only full success earns the configured reward`(outcome: HabitPeriodOutcome) {
        val neutral = when (outcome) {
            HabitPeriodOutcome.CONDITIONAL_SUCCESS -> period.copy(completedDays = 0, skipCount = 1)
            HabitPeriodOutcome.FAILURE -> period.copy(completedDays = 0)
            HabitPeriodOutcome.PENDING -> period.copy(settledOn = null)
            else -> period.copy(activeDays = 0)
        }
        assertEquals(outcome, neutral.outcome)
        assertEquals(0, policy.reward(neutral, policy.weeklyFullSuccess))
    }

    @Test
    fun `future balance configuration enforces a positive daily and higher weekly reward`() {
        assertEquals(20, CyclePointsPolicy(20, 100).fullReward(HabitSchedule.Daily))
        assertThrows(IllegalArgumentException::class.java) { CyclePointsPolicy(0, 50) }
        assertThrows(IllegalArgumentException::class.java) { CyclePointsPolicy(10, 10) }
    }
}
