package com.uniccomj.jivana.domain.model

/** Activity and canonical period projections read from the same committed source revision. */
data class JiveScoringSnapshot(
    val activity: List<DailyHabitPerformance>,
    val cycles: List<JiveCycleCondition> = emptyList()
)

data class JiveCycleCondition(val cycle: HabitCycle, val failures: FailureRecoveryProjection)
