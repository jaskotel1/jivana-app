package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import kotlin.math.roundToInt

internal data class ProgressStatistics(
    val full: Int,
    val assessed: Int,
    val current: Int,
    val longest: Int
) {
    val percentage get() = if (assessed == 0) null else (100.0 * full / assessed).roundToInt()
}

internal class CalculateProgressStatisticsUseCase {
    operator fun invoke(periods: List<HabitPeriod>): ProgressStatistics {
        var full = 0
        var assessed = 0
        var current = 0
        var longest = 0
        for (period in periods.sortedBy { it.id.startDate }) {
            if (period.settledOn == null || period.activeDays == 0 || period.effectiveTarget == 0) {
                continue
            }
            assessed++
            when (period.outcome) {
                HabitPeriodOutcome.FULL_SUCCESS -> {
                    full++
                    current++
                    longest = maxOf(longest, current)
                }

                HabitPeriodOutcome.FAILURE -> current = 0

                else -> Unit
            }
        }
        return ProgressStatistics(full, assessed, current, longest)
    }
}
