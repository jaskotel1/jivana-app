package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.FailureMoodDirective
import com.uniccomj.jivana.domain.model.FailureRecoveryProjection
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveCycleCondition
import com.uniccomj.jivana.domain.model.JiveMood
import java.time.LocalDate

/** Applies period mood ceilings and visibility without changing activity-based dimensions. */
class JivePeriodConditionAdapter(private val scorer: JiveConditionScorer) {
    fun apply(
        activityCondition: JiveCondition,
        cycles: List<JiveCycleCondition>,
        onDate: LocalDate
    ): JiveCondition {
        val qualifying = cycles.filter { it.cycle.qualifiesForJiveCondition(onDate) }
        if (qualifying.isEmpty()) return activityCondition
        return activityCondition.copy(
            mood = qualifying.map { mood(it.failures) }.minBy { MoodLevels.indexOf(it) },
            hidden = qualifying.any { it.failures.hidden }
        )
    }

    private fun mood(projection: FailureRecoveryProjection): JiveMood {
        var ceiling = MoodLevels.lastIndex
        for (step in projection.steps) {
            ceiling = when (step.moodDirective) {
                FailureMoodDirective.MILD_DETERIORATION ->
                    minOf(ceiling, MoodLevels.indexOf(JiveMood.SAD))

                FailureMoodDirective.FURTHER_DETERIORATION ->
                    minOf(ceiling, MoodLevels.indexOf(JiveMood.VERY_SAD))

                FailureMoodDirective.MINIMUM -> MoodLevels.indexOf(JiveMood.DEVASTATED)

                FailureMoodDirective.GRADUAL_RECOVERY -> minOf(ceiling + 1, MoodLevels.lastIndex)
            }
        }
        val base = scorer.scoreMood(
            projection.steps.map {
                if (it.consecutiveFailures ==
                    0
                ) {
                    1.0
                } else {
                    0.0
                }
            }
        )
        return MoodLevels[minOf(ceiling, MoodLevels.indexOf(base))]
    }

    private companion object {
        // JiveMood declaration order is not the semantic hierarchy.
        val MoodLevels = listOf(
            JiveMood.DEVASTATED,
            JiveMood.VERY_SAD,
            JiveMood.SAD,
            JiveMood.NEUTRAL,
            JiveMood.HAPPY,
            JiveMood.VERY_HAPPY,
            JiveMood.ECSTATIC
        )
    }
}

internal fun HabitCycle.qualifiesForJiveCondition(onDate: LocalDate): Boolean =
    when (progressOn(onDate).status) {
        HabitCycleStatus.ACTIVE, HabitCycleStatus.PAUSED -> true
        else -> false
    }
