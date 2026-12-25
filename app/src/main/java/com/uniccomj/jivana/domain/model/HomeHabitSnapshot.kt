package com.uniccomj.jivana.domain.model

import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** All persisted inputs for one presentation of Home, including the global Jive projection. */
data class HomeHabitSnapshot(
    val date: LocalDate,
    val habits: List<HomeHabit>,
    val capacity: HabitCapacity,
    val condition: JiveCondition,
    val returnSequence: Long,
    val returnEvidence: JiveReturnEvidence?,
    val zone: ZoneId,
    val motivationByHabit: Map<String, HabitMotivation>,
    /** True after at least one persisted activity day contributed to Jive's condition. */
    val hasJiveHistory: Boolean = true
) {
    /** The caller stores the resolved habit ID, never a cycle ID or list index. */
    fun resolveSelection(habitId: String?): HomeHabit? =
        habits.firstOrNull { it.habit.id == habitId } ?: habits.firstOrNull()

    fun selectedMotivation(habitId: String?): HabitMotivation =
        resolveSelection(habitId)?.let { motivationByHabit.getValue(it.habitId) }
            ?: HabitMotivation.Empty

    val nextMotivationRefreshAt: Instant
        get() {
            val midnight = date.plusDays(1).atStartOfDay(zone).toInstant()
            return motivationByHabit.values.mapNotNull { it.nextChangeAt }.minOrNull()
                ?.let { minOf(it, midnight) } ?: midnight
        }
}

data class HomeHabit(
    val habit: Habit,
    val currentCycle: HomeHabitCycle?,
    val canArchive: Boolean,
    val canStartFirstCycle: Boolean
) {
    val habitId: String get() = habit.id
    val cycleId: String? get() = currentCycle?.cycle?.id

    /** Checks whether the same cycle would accept a write with plan materialization. */
    fun completionRejection(date: LocalDate): HabitCompletionRejection? {
        val current = currentCycle ?: return HabitCompletionRejection.NOT_FOUND
        return completionRejection(
            habit.copy(schedule = current.cycle.schedule),
            current.cycle,
            date,
            current.skips.onDate,
            current.observedThrough,
            hasPlan = true
        )
    }
}

data class HomeHabitCycle(
    val cycle: HabitCycle,
    val state: HabitCycleState,
    val skips: HabitSkipState,
    val completedDates: Set<LocalDate>,
    val observedThrough: LocalDate?,
    val balance: Long,
    val finalBalance: Long?,
    val consecutiveFailures: Int
) {
    val remainingActiveDays: Int get() = HabitCycleLengthDays - state.progress.activeDays
    val resultStatus: HabitCycleResultStatus
        get() = when {
            finalBalance != null -> HabitCycleResultStatus.FINALIZED
            state.progress.status == HabitCycleStatus.COMPLETED -> HabitCycleResultStatus.FINALIZING
            else -> HabitCycleResultStatus.IN_PROGRESS
        }
}

/** Keep one instance for a Home visit. The first snapshot is a baseline, including on cold start. */
class HomeJiveReturnSession {
    private var seenSequence: Long? = null

    fun accept(snapshot: HomeHabitSnapshot): JiveReturnEvidence? {
        val previous = seenSequence
        seenSequence = maxOf(previous ?: 0L, snapshot.returnSequence)
        if (previous == null || snapshot.condition.hidden) return null
        return snapshot.returnEvidence?.takeIf {
            it.sequence > previous && it.sequence == snapshot.returnSequence
        }
    }
}
