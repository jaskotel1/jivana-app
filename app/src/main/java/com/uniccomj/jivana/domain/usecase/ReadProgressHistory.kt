package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.CyclePointsEvent
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.ProgressDay
import com.uniccomj.jivana.domain.model.ProgressDayStatus
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.model.ProgressPointsRow
import com.uniccomj.jivana.domain.model.completionRejection
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters.previousOrSame

internal fun List<CyclePointsEvent>.withHistoricalBalances(): List<ProgressPointsRow> {
    var balance = 0L
    return map { event ->
        balance += event.delta
        ProgressPointsRow(event, balance)
    }.asReversed()
}

internal fun ProgressHistory.correctionRejection(date: LocalDate) = completionRejection(
    habit.copy(schedule = cycle.schedule),
    cycle,
    date,
    today,
    observedThrough,
    hasPlan = true
)

internal fun ProgressHistory.day(date: LocalDate): ProgressDay {
    if (date < cycle.startDate || entry.endDate?.let { date > it } == true) {
        return ProgressDay(date, ProgressDayStatus.OUTSIDE, null, skipped = false, paused = false)
    }
    val paused = cycle.pauses.any { date in it }
    val period = periodOn(date)
    val skipped = !isWeekly && (period?.skipCount ?: 0) > 0
    val status = dayStatus(date, paused, skipped, period)
    return ProgressDay(date, status, period, skipped, paused && date <= today)
}

private fun ProgressHistory.periodOn(date: LocalDate): HabitPeriod? {
    val period = periods.firstOrNull { date >= it.id.startDate && date <= it.endDate }
    if (period != null || !isWeekly) return period
    return neutralWeek(date.with(previousOrSame(DayOfWeek.MONDAY)), today)
}

private fun ProgressHistory.dayStatus(
    date: LocalDate,
    paused: Boolean,
    skipped: Boolean,
    period: HabitPeriod?
): ProgressDayStatus = when {
    date in completedDates -> ProgressDayStatus.COMPLETED
    paused && date > today && entry.endDate == null -> ProgressDayStatus.WAITING_TO_RESUME
    paused -> ProgressDayStatus.PAUSED
    !cycle.schedule.isPlannedOn(date.dayOfWeek) && !isWeekly -> ProgressDayStatus.NO_OBLIGATION
    date > today -> ProgressDayStatus.SCHEDULED
    isWeekly -> ProgressDayStatus.NO_ENTRY
    skipped -> ProgressDayStatus.SKIPPED
    period?.outcome == HabitPeriodOutcome.FAILURE -> ProgressDayStatus.FAILURE
    else -> ProgressDayStatus.PENDING
}

/** A missing weekly row is neutral only when every known in-cycle date was paused. */
internal fun ProgressHistory.weeks(): List<HabitPeriod> {
    if (!isWeekly) return emptyList()
    val knownEnd = minOf(today, entry.endDate ?: today)
    val monday = previousOrSame(DayOfWeek.MONDAY)
    val recorded = periods.associateBy { it.id.startDate }
    return generateSequence(cycle.startDate.with(monday)) { it.plusWeeks(1) }
        .takeWhile { it <= knownEnd }
        .mapNotNull { start ->
            recorded[start] ?: neutralWeek(start, knownEnd)
        }.toList().asReversed()
}

private fun ProgressHistory.neutralWeek(start: LocalDate, knownEnd: LocalDate): HabitPeriod? {
    val end = minOf(start.plusDays(6), entry.endDate ?: start.plusDays(6))
    val first = maxOf(start, cycle.startDate)
    if (end > knownEnd || first > end) return null
    val dates = generateSequence(first) { it.plusDays(1) }
        .takeWhile { it <= end }
    return if (dates.all { date -> cycle.pauses.any { date in it } }) {
        HabitPeriod(HabitPeriodId(cycle.id, start), end, 0, 0, 0)
    } else {
        null
    }
}
