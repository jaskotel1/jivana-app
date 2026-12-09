package com.uniccomj.jivana.domain.model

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
    val remaining: Int,
    val periods: List<HabitPeriod>,
    val history: List<HabitSkipChange>,
    val currentPeriod: HabitPeriod?,
    val canChange: Boolean
) {
    val activeSkips: List<HabitSkip> get() = history.groupBy { it.skip }
        .values.map { it.last() }.filter { it.enabled }.map { it.skip }

    val nextSkip: HabitSkip?
        get() = currentPeriod?.let { period ->
            (1..period.effectiveTarget).map { HabitSkip(period.id, it) }
                .firstOrNull { it !in activeSkips }
        }
}

enum class ExcessHabitSkipPolicy { REJECT }

data class HabitSkipPolicy(
    val neutralLimit: Int = 3,
    val excess: ExcessHabitSkipPolicy = ExcessHabitSkipPolicy.REJECT
) {
    init {
        require(neutralLimit >= 0)
    }
}
