package com.uniccomj.jivana.domain.model

import java.time.Instant
import java.time.LocalDate

/** Approved MVP v2.3 rewards. A period keeps the rate captured on its first processing. */
data class CyclePointsPolicy(val dailyFullSuccess: Long = 10, val weeklyFullSuccess: Long = 50) {
    init {
        require(dailyFullSuccess > 0 && weeklyFullSuccess > dailyFullSuccess)
    }

    fun fullReward(schedule: HabitSchedule): Long =
        if (schedule is HabitSchedule.WeeklyTarget) weeklyFullSuccess else dailyFullSuccess

    fun reward(period: HabitPeriod, fullReward: Long): Long =
        if (period.outcome == HabitPeriodOutcome.FULL_SUCCESS) fullReward else 0
}

enum class CyclePointsOperation { AWARD, ADJUSTMENT, RESET }

data class CyclePointsEvent(
    val id: String,
    val cycleId: String,
    val operation: CyclePointsOperation,
    val delta: Long,
    val createdAt: Instant,
    val periodId: HabitPeriodId? = null,
    val sourceRevision: Int? = null,
    val sourceOutcome: HabitPeriodOutcome? = null,
    val epoch: Long = 0
)

data class CyclePointsSnapshot(
    val cycleId: String,
    val balance: Long,
    val history: List<CyclePointsEvent>,
    val lastUpdated: Instant?,
    val epoch: Long,
    val resetThroughDate: LocalDate?
)
