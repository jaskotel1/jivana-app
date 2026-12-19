package com.uniccomj.jivana.domain.model

import java.time.Instant
import java.time.LocalDate

enum class HabitCycleResultStatus { IN_PROGRESS, FINALIZING, FINALIZED, INTERRUPTED }

data class HabitCycleResult(
    val cycle: HabitCycle,
    val status: HabitCycleResultStatus,
    val summary: HabitCycleSummary?,
    val successorCycleId: String?,
    val canContinue: Boolean,
    val canArchive: Boolean
)

data class HabitCycleSummary(
    val lastActiveDate: LocalDate,
    val finalizedAt: Instant,
    val completionDates: List<LocalDate>,
    val periods: List<HabitPeriod>,
    val finalBalance: Long,
    val longestSuccessSeries: Int,
    val consecutiveFailures: Int,
    val longestFailureSeries: Int,
    val skips: HabitAllowance,
    val pauseStarts: HabitAllowance,
    val pausedDays: Long
) {
    val fullSuccesses get() = periods.count { it.outcome == HabitPeriodOutcome.FULL_SUCCESS }
    val assessablePeriods get() = periods.count { it.effectiveTarget > 0 }
    val conditionalSuccesses get() = periods.count {
        it.outcome == HabitPeriodOutcome.CONDITIONAL_SUCCESS && it.completedDays > 0
    }
    val coveredBySkip get() = periods.count {
        it.outcome == HabitPeriodOutcome.CONDITIONAL_SUCCESS && it.completedDays == 0
    }
    val failedPeriods get() = periods.count { it.outcome == HabitPeriodOutcome.FAILURE }
}
