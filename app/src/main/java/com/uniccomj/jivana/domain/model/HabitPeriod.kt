package com.uniccomj.jivana.domain.model

import com.uniccomj.jivana.domain.repository.HabitSkipRejection
import java.time.LocalDate

data class HabitPeriodId(val cycleId: String, val startDate: LocalDate)

enum class HabitPeriodOutcome {
    FULL_SUCCESS,
    CONDITIONAL_SUCCESS,
    FAILURE,
    PENDING,
    NOT_APPLICABLE
}

data class HabitPeriod(
    val id: HabitPeriodId,
    val endDate: LocalDate,
    val activeDays: Int,
    val completedDays: Int,
    val effectiveTarget: Int,
    val skipCount: Int = 0,
    val settledOn: LocalDate? = null,
    val revision: Int = 0
) {
    val requiredAfterSkip: Int get() = (effectiveTarget - skipCount).coerceAtLeast(0)
    val outcome: HabitPeriodOutcome
        get() = when {
            activeDays == 0 -> HabitPeriodOutcome.NOT_APPLICABLE
            settledOn == null -> HabitPeriodOutcome.PENDING
            completedDays >= effectiveTarget -> HabitPeriodOutcome.FULL_SUCCESS
            completedDays >= requiredAfterSkip -> HabitPeriodOutcome.CONDITIONAL_SUCCESS
            else -> HabitPeriodOutcome.FAILURE
        }
}

/** A stable unit within a period. Multiple units can belong to a weekly period. */
data class HabitSkip(val periodId: HabitPeriodId, val unit: Int) {
    val id: String get() = "${periodId.cycleId}/${periodId.startDate}/$unit"
}

data class HabitSkipChange(
    val requestId: String,
    val skip: HabitSkip,
    val date: LocalDate,
    val enabled: Boolean
)

data class HabitSkipState(
    val cycleId: String,
    val limit: Int,
    val periods: List<HabitPeriod>,
    val history: List<HabitSkipChange>,
    val currentPeriod: HabitPeriod?,
    val onDate: LocalDate,
    val canChange: Boolean,
    private val canAdd: Boolean
) {
    val activeSkips: List<HabitSkip> = history.activeSkipChanges().map { it.skip }
    val allowance = HabitAllowance(limit, activeSkips.size)
    val remaining: Int get() = allowance.remaining

    val nextSkip: HabitSkip?
        get() = currentPeriod?.let { period ->
            (1..period.effectiveTarget).asSequence().map { HabitSkip(period.id, it) }
                .firstOrNull { it !in activeSkips && rejection(it, enabled = true) == null }
        }

    fun canUndo(skip: HabitSkip): Boolean =
        skip in activeSkips && rejection(skip, enabled = false) == null

    fun rejection(skip: HabitSkip, enabled: Boolean): HabitSkipRejection? {
        val period = periods.firstOrNull { it.id == skip.periodId }
        return when {
            !canChange -> HabitSkipRejection.INACTIVE_CYCLE

            enabled && !canAdd -> HabitSkipRejection.INELIGIBLE_PERIOD

            period == null || onDate < skip.periodId.startDate ||
                skip.unit !in 1..period.effectiveTarget -> HabitSkipRejection.INELIGIBLE_PERIOD

            enabled && skip !in activeSkips && allowance.remaining == 0 ->
                HabitSkipRejection.LIMIT_REACHED

            else -> null
        }
    }
}

internal fun List<HabitSkipChange>.activeSkipChanges(): List<HabitSkipChange> =
    groupBy { it.skip }.values.map { it.last() }.filter { it.enabled }
