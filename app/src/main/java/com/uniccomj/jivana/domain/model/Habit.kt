package com.uniccomj.jivana.domain.model

import java.time.Instant
import java.time.LocalDate

data class Habit(
    val id: String,
    val name: String,
    val description: String?,
    val schedule: HabitSchedule,
    val startDate: LocalDate,
    val archivedAt: Instant? = null
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
    }
}

/** Cursor for materializing the dates of a day-based schedule. */
data class HabitScheduleProgress(
    val habit: Habit,
    val scheduledThrough: LocalDate,
    val cycleId: String? = null,
    val endDate: LocalDate? = null
) {
    internal fun nextBatchEnd(throughDate: LocalDate): LocalDate {
        val remainingDays = minOf(throughDate, endDate ?: throughDate).toEpochDay() -
            scheduledThrough.toEpochDay()
        return scheduledThrough.plusDays(remainingDays.coerceAtMost(BatchDays))
    }

    internal fun plannedDatesThrough(throughDate: LocalDate): Set<LocalDate> {
        val firstDay = maxOf(habit.startDate, scheduledThrough.plusDays(1))
        return generateSequence(firstDay.takeIf { it <= throughDate }) { date ->
            if (date < throughDate) date.plusDays(1) else null
        }.filter { habit.schedule.isPlannedOn(it.dayOfWeek) }.toSet()
    }

    private companion object {
        const val BatchDays = 366L
    }
}
