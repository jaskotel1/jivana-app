package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.AchievementMetric
import com.uniccomj.jivana.domain.model.AchievementOrigin
import com.uniccomj.jivana.domain.model.AchievementProof
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

internal val AchievementStability: Duration = Duration.ofHours(48)

internal data class AchievementDecision(
    val candidateAt: Instant,
    val earnedAt: Instant?,
    val origin: AchievementOrigin
)

internal fun resolveAchievement(
    metric: AchievementMetric,
    proof: AchievementProof,
    previousCandidateAt: Instant?,
    now: Instant,
    closedThrough: LocalDate
): AchievementDecision {
    val started = previousCandidateAt ?: now
    val closed = proof.lastDate <= closedThrough
    val immediate = metric == AchievementMetric.FINALIZATIONS ||
        (proof.origin == AchievementOrigin.HISTORY && previousCandidateAt == null)
    val due = proof.readyAt(started)
    return AchievementDecision(
        started,
        now.takeIf {
            closed && (immediate || now >= due)
        },
        proof.origin
    )
}

internal fun AchievementProof.readyAt(candidateAt: Instant): Instant =
    maxOf(candidateAt, lastWrite ?: candidateAt).plus(AchievementStability)
