package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CycleScheduleEntity
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitSchedule
import java.time.LocalDate

/** Call inside the operation that materializes or closes this cycle. */
internal suspend fun JivanaDatabase.materializeCyclePlans(
    cycle: HabitCycle,
    throughDate: LocalDate
) {
    if (cycle.schedule is HabitSchedule.WeeklyTarget) return
    val end = cycle.calendar.settlementEndDate
    val through = minOf(throughDate, end ?: throughDate)
    if (through < cycle.startDate) return
    habitHistoryDao().insertCycleSchedules(
        cycle.calendar.activeDates.asSequence()
            .filter { it <= through && cycle.schedule.isPlannedOn(it.dayOfWeek) }
            .map { CycleScheduleEntity(cycle.id, it.toEpochDay()) }
            .toList()
    )
    val stored = habitCycleDao().getById(cycle.id)?.cycle?.scheduledThroughEpochDay
    if (stored == null || stored < through.toEpochDay()) {
        habitCycleDao().updateScheduleProgress(cycle.id, through.toEpochDay())
    }
}
