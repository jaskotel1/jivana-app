package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import java.time.Clock
import java.time.LocalDate

class SettleHabitPeriodsUseCase {
    operator fun invoke(
        cycle: HabitCycle,
        schedule: HabitSchedule,
        completions: Collection<LocalDate>,
        skips: Collection<HabitSkip>,
        throughDate: LocalDate
    ): List<HabitPeriod> {
        if (schedule is HabitSchedule.WeeklyTarget) {
            val result = SettleWeeklyHabitUseCase(Clock.systemUTC())(
                cycle.calendar,
                schedule,
                completions,
                throughDate,
                skips
            )
            val progress = result.settledWeeks.map { it.progress to it.settledOn } +
                listOfNotNull(result.openWeek?.let { it to null })
            return progress.map { (week, settledOn) ->
                HabitPeriod(
                    HabitPeriodId(cycle.id, week.id.monday),
                    week.periodEnd,
                    week.activeDays,
                    week.completedDays,
                    week.effectiveTarget,
                    week.skipCount,
                    settledOn
                )
            }
        }
        val completed = completions.toSet()
        return cycle.calendar.activeDates.filter {
            it <= throughDate && schedule.isPlannedOn(it.dayOfWeek)
        }.map { date ->
            val id = HabitPeriodId(cycle.id, date)
            HabitPeriod(
                id = id,
                endDate = date,
                activeDays = 1,
                completedDays = if (date in completed) 1 else 0,
                effectiveTarget = 1,
                skipCount = skips.count { it.periodId == id }.coerceAtMost(1),
                settledOn = date.plusDays(1).takeIf { it <= throughDate }
            )
        }
    }
}
