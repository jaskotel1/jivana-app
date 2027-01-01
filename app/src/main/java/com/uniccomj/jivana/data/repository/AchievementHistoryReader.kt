package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CycleFinalizationEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.AchievementCycle
import com.uniccomj.jivana.domain.model.AchievementFact
import com.uniccomj.jivana.domain.model.AchievementHistory
import com.uniccomj.jivana.domain.model.AchievementOrigin
import com.uniccomj.jivana.domain.model.AchievementSource
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.recordedExecutions
import java.time.Instant
import java.time.LocalDate

/** Adapts the latest stored revisions; only the existing settlement flow computes outcomes. */
internal class AchievementHistoryReader(private val db: JivanaDatabase) {
    private val dao get() = db.achievementDao()

    suspend fun read(today: LocalDate, closed: LocalDate): AchievementHistory {
        val observed = maxOf(today, closed)
        val habits = db.habitDao().allInCreationOrder()
        val sources = dao.sources().associate {
            it.sourceKey to
                AchievementSource(
                    Instant.ofEpochMilli(it.recordedAt),
                    AchievementOrigin.valueOf(it.origin)
                )
        }
        val completions = dao.executions().groupBy { it.cycleId }
        val periods = dao.periods().map { it.toDomain() }.groupBy { it.id.cycleId }
        val finals = db.habitCycleDao().allFinalizations().associateBy { it.cycleId }
        val cycles = db.habitCycleDao().calendarsInWindow(
            Long.MIN_VALUE,
            observed.toEpochDay()
        ).map { row ->
            val cycle = row.toDomain()
            val recorded = cycle.recordedExecutions(
                completions[cycle.id].orEmpty().map {
                    LocalDate.ofEpochDay(it.dateEpochDay)
                },
                observed
            ).associateWith { date -> execution(cycle.habitId, cycle.id, date, sources) }
            val settled = periods[cycle.id].orEmpty().filter {
                it.settledOn != null && it.endDate <= closed
            }.associateBy { it.id.startDate }
            AchievementCycle(
                cycle,
                recorded,
                settled,
                settled.keys.mapNotNull { date ->
                    sources[achievementPeriodKey(cycle.id, date)]?.let { date to it }
                }.toMap(),
                finalization(cycle, finals[cycle.id], recorded, sources, closed),
                row.cycle.predecessorCycleId
            )
        }
        val legacy = dao.legacyExecutions().filter {
            it.dateEpochDay <= observed.toEpochDay()
        }.groupBy(
            { it.habitId },
            { execution(it.habitId, null, LocalDate.ofEpochDay(it.dateEpochDay), sources) }
        )
        return AchievementHistory(closed, habits.associate { it.id to it.name }, cycles, legacy)
    }

    private fun execution(
        habitId: String,
        cycleId: String?,
        date: LocalDate,
        sources: Map<String, AchievementSource>
    ): AchievementFact {
        val key = achievementExecutionKey(habitId, cycleId, date)
        return AchievementFact(key, date, sources[key])
    }

    private fun finalization(
        cycle: HabitCycle,
        final: CycleFinalizationEntity?,
        executions: Map<LocalDate, AchievementFact>,
        sources: Map<String, AchievementSource>,
        closed: LocalDate
    ): AchievementFact? {
        val end = cycle.calendar.endDate
        val entry = executions.minByOrNull { it.key }?.value
        if (end == null || entry == null || end > closed) return null
        return final?.takeIf { it.lastActiveEpochDay == end.toEpochDay() }?.let { row ->
            val key = achievementFinalizationKey(cycle.id)
            AchievementFact(
                key,
                end,
                sources[key],
                "$key;${row.finalizedAtEpochMillis};${entry.id}"
            )
        }
    }
}
