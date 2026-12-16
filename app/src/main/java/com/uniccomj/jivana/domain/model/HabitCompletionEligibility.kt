package com.uniccomj.jivana.domain.model

import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import java.time.LocalDate

/**
 * Checks the requested local date and the cycle's current permissions independently.
 * A plan can be an existing row or an eligible row to be materialized in the same transaction.
 */
internal fun completionRejection(
    habit: Habit?,
    cycle: HabitCycle?,
    date: LocalDate,
    today: LocalDate,
    observedThrough: LocalDate?,
    hasPlan: Boolean
): HabitCompletionRejection? {
    val dateRejection = when {
        date > today -> HabitCompletionRejection.FUTURE_DATE
        habit?.archivedAt != null || cycle?.archivedOn != null -> HabitCompletionRejection.ARCHIVED
        habit != null && date < habit.startDate -> HabitCompletionRejection.BEFORE_START
        else -> cycle?.completionDateRejection(date, maxOf(today, observedThrough ?: today))
    }
    return dateRejection ?: scheduleRejection(habit?.schedule, date, hasPlan)
}

private fun scheduleRejection(
    schedule: HabitSchedule?,
    date: LocalDate,
    hasPlan: Boolean
): HabitCompletionRejection? = when (schedule) {
    null -> if (hasPlan) null else HabitCompletionRejection.NOT_FOUND

    is HabitSchedule.WeeklyTarget -> null

    else -> if (hasPlan && schedule.isPlannedOn(date.dayOfWeek)) {
        null
    } else {
        HabitCompletionRejection.UNSCHEDULED
    }
}

private fun HabitCycle.completionDateRejection(
    date: LocalDate,
    statusDate: LocalDate
): HabitCompletionRejection? {
    val endDate = calendar.endDate
    return when {
        date < startDate -> HabitCompletionRejection.BEFORE_START

        endDate != null && date > endDate -> HabitCompletionRejection.AFTER_END

        progressOn(statusDate).status == HabitCycleStatus.COMPLETED ->
            HabitCompletionRejection.COMPLETED

        // The calendar already excludes pause dates, including dates in an open pause.
        date !in calendar.activeDates -> HabitCompletionRejection.PAUSED

        else -> null
    }
}
