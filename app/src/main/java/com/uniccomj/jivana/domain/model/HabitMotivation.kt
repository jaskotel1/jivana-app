package com.uniccomj.jivana.domain.model

import java.time.Instant

enum class MotivationIntensity { CALM, WATCHFUL, PUSHY, ALARM }

enum class MotivationEvent {
    EMPTY,
    NO_CYCLE,
    SCHEDULED,
    NO_OBLIGATION,
    PAUSED,
    COMPLETED,
    READY,
    TARGET_REACHED,
    SKIP_THRESHOLD_REACHED,
    DAILY_SKIPPED,
    THRESHOLD_UNREACHABLE,

    // Consumers may use these keys for an independently confirmed occurrence.
    RECORDED,
    SKIP,
    RESUME,
    FULL_SUCCESS,
    CONDITIONAL_SUCCESS,
    FAILURE
}

/** Stable identity for a standing message. A confirmed occurrence also needs its own event ID. */
data class MotivationContext(
    val habitId: String?,
    val cycleId: String?,
    val periodId: HabitPeriodId?,
    val event: MotivationEvent,
    val intensity: MotivationIntensity = MotivationIntensity.CALM
)

enum class MotivationRiskReason {
    THRESHOLD_UNREACHABLE,
    TIME_LEFT,
    LIMITED_OPPORTUNITIES,
    FAILURE_SERIES
}

data class MotivationPeriodProgress(
    val period: HabitPeriod,
    val remainingOpportunities: Int,
    val consecutiveFailures: Int
) {
    val missingToThreshold: Int = (period.requiredAfterSkip - period.completedDays).coerceAtLeast(0)
    val fullTargetReachable: Boolean =
        period.effectiveTarget - period.completedDays <= remainingOpportunities
    val thresholdReachable: Boolean = missingToThreshold <= remainingOpportunities
}

data class HabitMotivation(
    val context: MotivationContext,
    val progress: MotivationPeriodProgress? = null,
    val reason: MotivationRiskReason? = null,
    val canPromptForGoalToday: Boolean = false,
    val validUntil: Instant? = null,
    val nextChangeAt: Instant? = null
) {
    companion object {
        val Empty = HabitMotivation(MotivationContext(null, null, null, MotivationEvent.EMPTY))
    }
}
