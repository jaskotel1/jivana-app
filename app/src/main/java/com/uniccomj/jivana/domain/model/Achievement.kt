package com.uniccomj.jivana.domain.model

import java.time.Instant
import java.time.LocalDate

enum class AchievementFamily { ACTIVITY, CONSISTENCY, PERSEVERANCE, PARALLEL }

enum class AchievementMetric {
    DATES,
    DAILY,
    WEEKLY,
    FINALIZATIONS,
    SUCCESSOR,
    PARALLEL_START,
    GROUP,
    PAIR
}

// Thresholds are the values in the approved product catalog.
@Suppress("MagicNumber")
enum class AchievementBadge(
    val id: String,
    val family: AchievementFamily,
    val metric: AchievementMetric,
    val threshold: Int
) {
    FIRST("first_execution", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 1),
    DAYS_07("active_days_07", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 7),
    DAYS_14("active_days_14", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 14),
    DAYS_30("active_days_30", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 30),
    DAYS_60("active_days_60", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 60),
    DAYS_90("active_days_90", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 90),
    DAYS_180("active_days_180", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 180),
    DAYS_365("active_days_365", AchievementFamily.ACTIVITY, AchievementMetric.DATES, 365),
    DAILY_07("habit_streak_daily_07", AchievementFamily.CONSISTENCY, AchievementMetric.DAILY, 7),
    WEEKLY_03("habit_streak_weekly_03", AchievementFamily.CONSISTENCY, AchievementMetric.WEEKLY, 3),
    DAILY_30("habit_streak_daily_30", AchievementFamily.CONSISTENCY, AchievementMetric.DAILY, 30),
    WEEKLY_08("habit_streak_weekly_08", AchievementFamily.CONSISTENCY, AchievementMetric.WEEKLY, 8),
    FINAL_01("cycle_finalized", AchievementFamily.PERSEVERANCE, AchievementMetric.FINALIZATIONS, 1),
    CHAPTER("habit_second_chapter", AchievementFamily.PERSEVERANCE, AchievementMetric.SUCCESSOR, 1),
    FINAL_02(
        "habit_finalized_cycles_02",
        AchievementFamily.PERSEVERANCE,
        AchievementMetric.FINALIZATIONS,
        2
    ),
    FINAL_03(
        "habit_finalized_cycles_03",
        AchievementFamily.PERSEVERANCE,
        AchievementMetric.FINALIZATIONS,
        3
    ),
    FINAL_06(
        "habit_finalized_cycles_06",
        AchievementFamily.PERSEVERANCE,
        AchievementMetric.FINALIZATIONS,
        6
    ),
    NEW_CHALLENGE(
        "parallel_second_habit",
        AchievementFamily.PARALLEL,
        AchievementMetric.PARALLEL_START,
        1
    ),
    GROUP_02("parallel_full_week_02", AchievementFamily.PARALLEL, AchievementMetric.GROUP, 2),
    PAIR_03("parallel_pair_streak_03", AchievementFamily.PARALLEL, AchievementMetric.PAIR, 3),
    GROUP_03("parallel_full_week_03", AchievementFamily.PARALLEL, AchievementMetric.GROUP, 3),
    GROUP_04("parallel_full_week_04", AchievementFamily.PARALLEL, AchievementMetric.GROUP, 4),
    GROUP_05("parallel_full_week_05", AchievementFamily.PARALLEL, AchievementMetric.GROUP, 5)
}

data class AchievementKey(val badge: AchievementBadge, val scope: String = "profile")

data class AchievementProgress(
    val key: AchievementKey,
    val count: Int,
    val habitName: String? = null
)

data class AchievementRecord(
    val key: AchievementKey,
    val habitName: String?,
    val earnedAt: Instant?,
    val homeNotice: Boolean,
    val newGrant: Boolean
)

data class AchievementCollection(
    val records: List<AchievementRecord>,
    val progress: List<AchievementProgress>,
    val date: LocalDate
)

internal enum class AchievementOrigin { HISTORY, LIVE, CORRECTION, SETTLEMENT }

internal data class AchievementSource(val recordedAt: Instant, val origin: AchievementOrigin)

internal data class AchievementFact(
    val id: String,
    val date: LocalDate,
    val source: AchievementSource? = null,
    val detail: String = id
)

internal data class AchievementProof(val facts: List<AchievementFact>) {
    val keys get() = facts.map { it.id }
    val lastDate get() = facts.maxOf { it.date }
    val lastWrite get() = facts.mapNotNull { it.source?.recordedAt }.maxOrNull()
    val origin get() = facts.mapNotNull { it.source }.maxByOrNull { it.recordedAt }?.origin
        ?: AchievementOrigin.HISTORY
}

internal data class AchievementCycle(
    val cycle: HabitCycle,
    val executions: Map<LocalDate, AchievementFact>,
    val periods: Map<LocalDate, HabitPeriod>,
    val periodSources: Map<LocalDate, AchievementSource>,
    val finalization: AchievementFact?,
    val predecessorId: String? = null
) {
    val activeDates = cycle.calendar.activeDates.toSet()
    val weekly get() = cycle.schedule is HabitSchedule.WeeklyTarget
}

internal data class AchievementHistory(
    val closedThrough: LocalDate,
    val names: Map<String, String>,
    val cycles: List<AchievementCycle>,
    val legacyExecutions: Map<String, List<AchievementFact>>
)
