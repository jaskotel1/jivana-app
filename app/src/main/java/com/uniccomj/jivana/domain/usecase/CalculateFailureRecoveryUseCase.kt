package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.FailureEpisode
import com.uniccomj.jivana.domain.model.FailureRecoveryPolicy
import com.uniccomj.jivana.domain.model.FailureRecoveryProjection
import com.uniccomj.jivana.domain.model.FailureRecoveryStep
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome

class CalculateFailureRecoveryUseCase(
    private val policy: FailureRecoveryPolicy = FailureRecoveryPolicy()
) {
    operator fun invoke(periods: Collection<HabitPeriod>): FailureRecoveryProjection {
        val ordered = periods.groupBy {
            it.id
        }.values.map { revisions -> revisions.maxBy { it.revision } }
            .sortedBy { it.id.startDate }
        val failures = mutableListOf<HabitPeriod>()
        val episodes = mutableListOf<FailureEpisode>()
        val steps = mutableListOf<FailureRecoveryStep>()
        for (period in ordered) {
            when (period.outcome) {
                HabitPeriodOutcome.FAILURE -> failures += period

                HabitPeriodOutcome.FULL_SUCCESS -> {
                    if (failures.isNotEmpty()) episodes += FailureEpisode(failures.toList(), period)
                    failures.clear()
                }

                else -> continue
            }
            steps += FailureRecoveryStep(
                period.id,
                period.revision,
                failures.size,
                failures.size >= policy.hideAfter,
                policy.moodDirective(failures.size)
            )
        }
        if (failures.isNotEmpty()) episodes += FailureEpisode(failures.toList())
        return FailureRecoveryProjection(
            failures.size,
            failures.size >= policy.hideAfter,
            steps,
            episodes
        )
    }
}
