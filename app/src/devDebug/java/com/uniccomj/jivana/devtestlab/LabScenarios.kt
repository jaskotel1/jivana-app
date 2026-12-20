package com.uniccomj.jivana.devtestlab

import androidx.annotation.StringRes
import com.uniccomj.jivana.R
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitSchedule
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

internal class LabScenario(
    val id: String,
    @param:StringRes val title: Int,
    val canAddSecondHabit: Boolean = false,
    val prepare: suspend LabScenarioActions.() -> ZonedDateTime
) {
    fun key(action: String) = "lab/$id/$action"
}

internal object LabScenarios {
    private val start = ZonedDateTime.of(
        LocalDate.of(2027, 1, 4),
        LocalTime.of(9, 0),
        ZoneId.of("Europe/Warsaw")
    )

    val entries = listOf(
        LabScenario("daily", R.string.lab_daily) {
            boundary("daily", HabitSchedule.Daily)
        },
        LabScenario("weekly", R.string.lab_weekly) {
            boundary("weekly", HabitSchedule.WeeklyTarget(3))
        },
        LabScenario("capacity", R.string.lab_capacity, canAddSecondHabit = true) {
            firstCycle("capacity", HabitSchedule.Daily, HabitCycleLengthDays)
            start.plusDays((HabitCycleLengthDays - 1).toLong())
        },
        LabScenario("parallel", R.string.lab_parallel) {
            val first = firstCycle("parallel", HabitSchedule.Daily, HabitCycleLengthDays)
            val date = start.plusDays(HabitCycleLengthDays.toLong())
            at(date) {
                settle()
                val a = continueCycle(first, "lab/parallel/continue")
                create("B · WEEKLY_TARGET", HabitSchedule.WeeklyTarget(3), "lab/parallel/second")
                complete(a)
            }
            date
        },
        LabScenario("recovery", R.string.lab_recovery) {
            recovery()
        }
    )

    private suspend fun LabScenarioActions.boundary(
        id: String,
        schedule: HabitSchedule
    ): ZonedDateTime {
        firstCycle(id, schedule, HabitCycleLengthDays - 2)
        return start.plusDays((HabitCycleLengthDays - 2).toLong())
    }

    private suspend fun LabScenarioActions.firstCycle(
        id: String,
        schedule: HabitSchedule,
        days: Int
    ): LabCycle {
        lateinit var cycle: LabCycle
        at(start) { cycle = create("A · ${schedule.label}", schedule, "lab/$id/first") }
        repeat(days) { index ->
            val day = start.plusDays(index.toLong())
            at(day) {
                settle()
                if (schedule == HabitSchedule.Daily || index % 7 < 3) complete(cycle)
            }
        }
        return cycle
    }

    private suspend fun LabScenarioActions.recovery(): ZonedDateTime {
        val first = firstCycle("recovery", HabitSchedule.Daily, HabitCycleLengthDays)
        val date = start.plusDays(HabitCycleLengthDays.toLong())
        lateinit var second: LabCycle
        at(date) {
            settle()
            val a = continueCycle(first, "lab/recovery/continue")
            second = create("B · DAILY", HabitSchedule.Daily, "lab/recovery/second")
            complete(a)
            complete(second)
        }
        at(date.plusDays(1)) {
            settle()
            complete(second)
        }
        return date.plusDays(2)
    }

    private val HabitSchedule.label: String
        get() = if (this == HabitSchedule.Daily) "DAILY" else "WEEKLY_TARGET"
}
