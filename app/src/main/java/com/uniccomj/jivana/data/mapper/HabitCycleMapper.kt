package com.uniccomj.jivana.data.mapper

import com.uniccomj.jivana.data.local.dao.HabitCycleWithPauses
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import java.time.LocalDate

fun HabitCycleWithPauses.toDomain() = HabitCycle(
    id = cycle.id,
    habitId = cycle.habitId,
    startDate = LocalDate.ofEpochDay(cycle.startEpochDay),
    policy = HabitCyclePolicySnapshot(cycle.skipLimit, cycle.pauseStartLimit),
    archivedOn = cycle.archivedEpochDay?.let(LocalDate::ofEpochDay),
    schedule = decodeSchedule(cycle.scheduleType, cycle.scheduledDaysMask, cycle.weeklyTarget),
    closedThrough = cycle.closedThroughEpochDay?.let(LocalDate::ofEpochDay),
    pauses = pauses.sortedBy { it.startEpochDay }.map {
        HabitCyclePause(
            LocalDate.ofEpochDay(it.startEpochDay),
            it.resumeEpochDay?.let(LocalDate::ofEpochDay)
        )
    }
)
