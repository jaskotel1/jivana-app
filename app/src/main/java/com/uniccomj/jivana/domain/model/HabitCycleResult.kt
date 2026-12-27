package com.uniccomj.jivana.domain.model

import java.time.Instant
import java.time.LocalDate

enum class HabitCycleResultStatus { IN_PROGRESS, FINALIZING, FINALIZED, INTERRUPTED }

data class HabitCycleResult(
    val cycle: HabitCycle,
    val habit: Habit,
    val status: HabitCycleResultStatus,
    val summary: HabitCycleSummary?,
    val successor: HabitCycle?,
    val earliestStart: LocalDate?,
    val easeRating: CycleEaseRating?,
    val canContinue: Boolean,
    val canArchive: Boolean
) {
    val successorCycleId get() = successor?.id
}

enum class CycleEaseRating { DIFFICULT, MANAGEABLE, EASY }

data class CompletedCycleEntry(
    val cycleId: String,
    val habitName: String,
    val startDate: LocalDate,
    val endDate: LocalDate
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
    val pausedDays: Long,
    val lastPeriodPoints: Long
) {
    private val assessed = periods.filter {
        it.settledOn != null && it.activeDays > 0 && it.effectiveTarget > 0
    }

    val fullSuccesses get() = assessed.count { it.outcome == HabitPeriodOutcome.FULL_SUCCESS }
    val assessablePeriods get() = assessed.size
    val successRate get() = if (assessablePeriods == 0) {
        null
    } else {
        fullSuccesses.toDouble() / assessablePeriods
    }
    val conditionalSuccesses get() = assessed.count {
        it.outcome == HabitPeriodOutcome.CONDITIONAL_SUCCESS && it.completedDays > 0
    }
    val coveredBySkip get() = assessed.count {
        it.outcome == HabitPeriodOutcome.CONDITIONAL_SUCCESS && it.completedDays == 0
    }
    val failedPeriods get() = assessed.count { it.outcome == HabitPeriodOutcome.FAILURE }
}
