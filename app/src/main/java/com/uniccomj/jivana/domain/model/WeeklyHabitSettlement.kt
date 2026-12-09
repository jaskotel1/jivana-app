package com.uniccomj.jivana.domain.model

import java.time.LocalDate

data class HabitWeekId(val cycleId: String, val monday: LocalDate)

data class WeeklyHabitProgress(
    val id: HabitWeekId,
    val periodEnd: LocalDate,
    val activeDays: Int,
    val completedDays: Int,
    val effectiveTarget: Int,
    val skipCount: Int = 0
) {
    val targetReached: Boolean get() = completedDays >= effectiveTarget
    val requiredAfterSkip: Int get() = (effectiveTarget - skipCount).coerceAtLeast(0)
}

enum class HabitWeekOutcome { SUCCESS, CONDITIONAL_SUCCESS, FAILURE }

data class SettledHabitWeek(val progress: WeeklyHabitProgress, val settledOn: LocalDate) {
    val outcome: HabitWeekOutcome
        get() = when {
            progress.targetReached -> HabitWeekOutcome.SUCCESS

            progress.completedDays >= progress.requiredAfterSkip ->
                HabitWeekOutcome.CONDITIONAL_SUCCESS

            else -> HabitWeekOutcome.FAILURE
        }
}

data class WeeklyHabitSettlement(
    val settledWeeks: List<SettledHabitWeek>,
    val openWeek: WeeklyHabitProgress?
)
