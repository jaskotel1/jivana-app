package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitMotivation
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import com.uniccomj.jivana.domain.model.MotivationContext
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.model.MotivationIntensity
import com.uniccomj.jivana.domain.model.MotivationPeriodProgress
import com.uniccomj.jivana.domain.model.MotivationRiskReason
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class MotivationPolicy(
    val dailyWatchful: Duration = Duration.ofHours(DefaultWatchfulHours),
    val dailyPushy: Duration = Duration.ofHours(2),
    val weeklyWatchfulSpareDates: Int = 1,
    val weeklyPushyWindowDays: Int = 3,
    val failuresForWatchful: Int = 2
) {
    init {
        require(dailyPushy > Duration.ZERO && dailyPushy < dailyWatchful)
        require(weeklyWatchfulSpareDates in 0 until WeeklyDates)
        require(weeklyPushyWindowDays in 1..WeeklyDates)
        require(failuresForWatchful > 0)
    }

    private companion object {
        const val DefaultWatchfulHours = 6L
        const val WeeklyDates = 7
    }
}

/** Evaluates one habit using its projected calendar and current period. */
class EvaluateHabitMotivationUseCase(private val policy: MotivationPolicy = MotivationPolicy()) {
    operator fun invoke(habit: HomeHabit, now: ZonedDateTime): HabitMotivation {
        val current = habit.currentCycle
        if (current == null) {
            val event = if (now.toLocalDate() < habit.habit.startDate) {
                MotivationEvent.SCHEDULED
            } else {
                MotivationEvent.NO_CYCLE
            }
            return standing(habit, event)
        }
        val inactive = statusEvent(current)
        return if (inactive != null) {
            standing(habit, inactive)
        } else {
            evaluateOpenPeriod(habit, current, now)
        }
    }

    private fun statusEvent(current: HomeHabitCycle): MotivationEvent? {
        if (current.finalBalance != null) return MotivationEvent.COMPLETED
        return when (current.state.progress.status) {
            HabitCycleStatus.SCHEDULED -> MotivationEvent.SCHEDULED
            HabitCycleStatus.PAUSED -> MotivationEvent.PAUSED
            HabitCycleStatus.COMPLETED -> MotivationEvent.COMPLETED
            HabitCycleStatus.ARCHIVED -> MotivationEvent.NO_OBLIGATION
            HabitCycleStatus.ACTIVE -> null
        }
    }

    private fun evaluateOpenPeriod(
        habit: HomeHabit,
        current: HomeHabitCycle,
        now: ZonedDateTime
    ): HabitMotivation {
        val today = now.toLocalDate()
        val period =
            openPeriod(current, today) ?: return standing(habit, MotivationEvent.NO_OBLIGATION)
        val weekly = current.cycle.schedule is HabitSchedule.WeeklyTarget
        val canCompleteToday =
            today !in current.completedDates && habit.completionRejection(today) == null
        val opportunities = current.cycle.calendar.activeDates.count { date ->
            date > today && date <= period.endDate && date !in current.completedDates
        } + if (canCompleteToday) 1 else 0
        val progress = MotivationPeriodProgress(period, opportunities, current.consecutiveFailures)
        val deadline = period.endDate.plusDays(1).atStartOfDay(now.zone).toInstant()
        val risk = evaluateRisk(progress, weekly, now, deadline)
        val event = periodEvent(progress, weekly)
        return HabitMotivation(
            context = MotivationContext(
                habit.habitId,
                current.cycle.id,
                period.id,
                event,
                risk.intensity
            ),
            progress = progress,
            reason = risk.reason,
            canPromptForGoalToday = canCompleteToday && progress.missingToThreshold > 0 &&
                progress.thresholdReachable,
            validUntil = deadline,
            nextChangeAt = risk.nextChangeAt
        )
    }

    private fun openPeriod(current: HomeHabitCycle, today: LocalDate): HabitPeriod? =
        current.skips.currentPeriod?.takeIf {
            it.settledOn == null && it.activeDays > 0 && it.id.cycleId == current.cycle.id &&
                today in it.id.startDate..it.endDate &&
                (current.observedThrough == null || today >= current.observedThrough)
        }

    private fun periodEvent(progress: MotivationPeriodProgress, weekly: Boolean): MotivationEvent {
        val period = progress.period
        return when {
            period.completedDays >= period.effectiveTarget -> MotivationEvent.TARGET_REACHED
            progress.missingToThreshold > 0 && progress.thresholdReachable -> MotivationEvent.READY
            !progress.thresholdReachable -> MotivationEvent.THRESHOLD_UNREACHABLE
            weekly -> MotivationEvent.SKIP_THRESHOLD_REACHED
            else -> MotivationEvent.DAILY_SKIPPED
        }
    }

    private fun evaluateRisk(
        progress: MotivationPeriodProgress,
        weekly: Boolean,
        now: ZonedDateTime,
        deadline: Instant
    ): Risk {
        val watchForFailures = progress.consecutiveFailures >= policy.failuresForWatchful
        return when {
            progress.missingToThreshold == 0 -> Risk()

            !progress.thresholdReachable ->
                Risk(MotivationIntensity.ALARM, MotivationRiskReason.THRESHOLD_UNREACHABLE)

            weekly -> {
                val days = ChronoUnit.DAYS.between(now.toLocalDate(), progress.period.endDate) + 1
                val spareDates = progress.remainingOpportunities - progress.missingToThreshold
                weeklyRisk(spareDates, days, watchForFailures)
            }

            else -> dailyRisk(now.toInstant(), deadline, watchForFailures)
        }
    }

    private fun dailyRisk(now: Instant, deadline: Instant, watchForFailures: Boolean): Risk {
        val pushy = deadline.minus(policy.dailyPushy)
        val watchful = deadline.minus(policy.dailyWatchful)
        return when {
            now >= pushy -> Risk(MotivationIntensity.PUSHY, MotivationRiskReason.TIME_LEFT)

            now >= watchful -> Risk(
                MotivationIntensity.WATCHFUL,
                MotivationRiskReason.TIME_LEFT,
                pushy
            )

            watchForFailures -> Risk(
                MotivationIntensity.WATCHFUL,
                MotivationRiskReason.FAILURE_SERIES,
                watchful
            )

            else -> Risk(nextChangeAt = watchful)
        }
    }

    private fun weeklyRisk(spareDates: Int, daysLeft: Long, watchForFailures: Boolean): Risk =
        when {
            spareDates == 0 && daysLeft <= policy.weeklyPushyWindowDays ->
                Risk(MotivationIntensity.PUSHY, MotivationRiskReason.LIMITED_OPPORTUNITIES)

            spareDates <= policy.weeklyWatchfulSpareDates ->
                Risk(MotivationIntensity.WATCHFUL, MotivationRiskReason.LIMITED_OPPORTUNITIES)

            watchForFailures -> Risk(
                MotivationIntensity.WATCHFUL,
                MotivationRiskReason.FAILURE_SERIES
            )

            else -> Risk()
        }

    private fun standing(habit: HomeHabit, event: MotivationEvent) =
        HabitMotivation(MotivationContext(habit.habitId, habit.cycleId, null, event))

    private data class Risk(
        val intensity: MotivationIntensity = MotivationIntensity.CALM,
        val reason: MotivationRiskReason? = null,
        val nextChangeAt: Instant? = null
    )
}
