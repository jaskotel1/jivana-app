package com.uniccomj.jivana.domain.model

enum class JiveReturnCause { FULL_SUCCESS_SETTLEMENT }

/** A committed hidden-to-visible transition with one proven cause. */
data class JiveReturnEvidence(
    val sequence: Long,
    val habitId: String,
    val periodId: HabitPeriodId,
    val revision: Int,
    val effectId: String
) {
    val cause: JiveReturnCause get() = JiveReturnCause.FULL_SUCCESS_SETTLEMENT
    val wasHidden: Boolean get() = true
    val isHidden: Boolean get() = false
}

internal fun <T> uniqueJiveReturn(
    hiddenBefore: Set<String>,
    hiddenBeforeFinalization: Set<String>,
    hiddenAfter: Set<String>,
    sources: Map<String, List<T>>
): T? {
    val cycleId = hiddenBefore.singleOrNull() ?: return null
    return sources[cycleId]?.singleOrNull()?.takeIf {
        hiddenBeforeFinalization.isEmpty() && hiddenAfter.isEmpty()
    }
}
