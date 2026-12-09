package com.uniccomj.jivana.domain.model

import java.time.Instant

/** Directives for JIV-79 to combine with the existing Jive condition scorer. */
enum class FailureMoodDirective {
    MILD_DETERIORATION,
    FURTHER_DETERIORATION,
    MINIMUM,
    GRADUAL_RECOVERY
}

data class FailureRecoveryStep(
    val periodId: HabitPeriodId,
    val sourceRevision: Int,
    val consecutiveFailures: Int,
    val hidden: Boolean,
    val moodDirective: FailureMoodDirective
) {
    val minimumMood: JiveMood?
        get() = JiveMood.DEVASTATED.takeIf { moodDirective == FailureMoodDirective.MINIMUM }
}

data class FailureEpisode(val failures: List<HabitPeriod>, val recoveredBy: HabitPeriod? = null)

data class FailureRecoveryProjection(
    val consecutiveFailures: Int,
    val hidden: Boolean,
    val steps: List<FailureRecoveryStep>,
    val episodes: List<FailureEpisode>
) {
    val latestMoodDirective: FailureRecoveryStep? get() = steps.lastOrNull()
}

enum class FailureEffectKind { RESET_POINTS, HIDE, RESTORE }

data class FailureEffectEvent(
    val id: String,
    val kind: FailureEffectKind,
    val triggerPeriod: HabitPeriodId,
    val sourceRevision: Int,
    val createdAt: Instant,
    val active: Boolean,
    val pointsResetId: String? = null
)

data class FailureReconciliation(
    val id: String,
    val createdAt: Instant,
    val consecutiveFailures: Int,
    val hidden: Boolean,
    val activeEffectIds: Set<String>,
    val sources: List<FailureSourceRevision> = emptyList()
)

data class FailureSourceRevision(
    val periodId: HabitPeriodId,
    val revision: Int,
    val outcome: HabitPeriodOutcome
)

data class FailureRecoverySnapshot(
    val cycleId: String,
    val projection: FailureRecoveryProjection,
    val events: List<FailureEffectEvent>,
    val reconciliations: List<FailureReconciliation>
)

data class FailureRecoveryPolicy(val resetAfter: Int = 3, val hideAfter: Int = 4) {
    init {
        require(resetAfter > 1 && hideAfter > resetAfter)
    }

    fun moodDirective(failures: Int): FailureMoodDirective = when {
        failures == 0 -> FailureMoodDirective.GRADUAL_RECOVERY
        failures == 1 -> FailureMoodDirective.MILD_DETERIORATION
        failures < resetAfter -> FailureMoodDirective.FURTHER_DETERIORATION
        else -> FailureMoodDirective.MINIMUM
    }
}
