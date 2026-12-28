package com.uniccomj.jivana.domain.model

import java.time.LocalDate
import java.time.ZoneId

internal data class ProgressSelection(val habitId: String? = null, val cycleId: String? = null)

internal enum class ProgressCycleStatus {
    SCHEDULED,
    ACTIVE,
    PAUSED,
    FINALIZING,
    FINALIZED,
    ARCHIVED
}

internal data class ProgressCycle(
    val cycle: HabitCycle,
    val number: Int,
    val status: ProgressCycleStatus,
    val completionCount: Int?,
    val finalDate: LocalDate?
) {
    val selection get() = ProgressSelection(cycle.habitId, cycle.id)
    val endDate get() = finalDate ?: cycle.calendar.settlementEndDate
}

internal data class ProgressHabit(val habit: Habit, val cycles: List<ProgressCycle>)

internal data class HabitProgress(
    val today: LocalDate,
    val zone: ZoneId,
    val habits: List<ProgressHabit>,
    val selected: ProgressHistory?,
    val capacity: HabitCapacity,
    val selectionMissing: Boolean
)

internal data class ProgressHistory(
    val habit: Habit,
    val entry: ProgressCycle,
    val today: LocalDate,
    val observedThrough: LocalDate?,
    val completedDates: Set<LocalDate>,
    val periods: List<HabitPeriod>,
    val skips: List<HabitSkipChange>,
    val balance: Long,
    val points: List<CyclePointsEvent>,
    val creditedPoints: Map<LocalDate, Long>
) {
    val cycle get() = entry.cycle
    val isWeekly get() = cycle.schedule is HabitSchedule.WeeklyTarget
    val activeDays get() = cycle.calendar.activeDates.count { it <= (entry.finalDate ?: today) }
    val lastMonthDate get() = maxOf(cycle.startDate, entry.endDate ?: today)
}

internal fun HabitCycle.recordedExecutions(dates: Iterable<LocalDate>, through: LocalDate) =
    dates.filter {
        it <= through && it in calendar.activeDates &&
            (schedule !is HabitSchedule.LegacyWeekdays || schedule.isPlannedOn(it.dayOfWeek))
    }.toSet()

internal enum class ProgressDayStatus {
    COMPLETED,
    FAILURE,
    SKIPPED,
    PAUSED,
    PENDING,
    SCHEDULED,
    WAITING_TO_RESUME,
    NO_ENTRY,
    NO_OBLIGATION,
    OUTSIDE
}

internal data class ProgressDay(
    val date: LocalDate,
    val status: ProgressDayStatus,
    val period: HabitPeriod?,
    val skipped: Boolean,
    val paused: Boolean
)

internal data class ProgressPointsRow(val event: CyclePointsEvent, val balance: Long)
