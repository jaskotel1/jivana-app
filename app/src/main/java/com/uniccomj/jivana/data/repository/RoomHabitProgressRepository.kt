package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.CycleFinalizationEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitProgress
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.model.ProgressCycle
import com.uniccomj.jivana.domain.model.ProgressCycleStatus
import com.uniccomj.jivana.domain.model.ProgressHabit
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.model.ProgressSelection
import com.uniccomj.jivana.domain.model.recordedExecutions
import com.uniccomj.jivana.domain.repository.HabitProgressRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class RoomHabitProgressRepository @Inject constructor(
    private val db: JivanaDatabase,
    private val time: BusinessTime,
    private val pointsPolicy: CyclePointsPolicy,
    capacityPolicy: HabitCapacityPolicy,
    capacityAvailability: HabitCapacityAvailability
) : HabitProgressRepository {
    private val capacity = HabitCapacityPersistence(db, capacityPolicy, capacityAvailability)

    override fun observe(selection: ProgressSelection, preferredHabit: String?) = flow {
        coroutineScope {
            val signals = Channel<Unit>(Channel.CONFLATED)
            launch {
                merge(
                    db.invalidationTracker.createFlow(
                        "habits", "habit_cycles", "habit_cycle_pauses", "cycle_completions",
                        "habit_skip_changes", "habit_periods", "habit_cycle_observations",
                        "cycle_points_events", "cycle_finalizations", "profile_habit_capacity",
                        "profile_active_dates", "profile_habit_slot_grants"
                    ).map { },
                    time.changes.map { }
                ).collect { signals.send(it) }
            }
            signals.receive()
            while (true) {
                val (progress, evaluatedAt) = db.withBusinessTime(time) {
                    val now = ZonedDateTime.now(time.clock)
                    read(selection, preferredHabit, now) to now
                }
                emit(progress)
                time.clock.awaitHomeSnapshotRefresh(
                    evaluatedAt,
                    evaluatedAt.toLocalDate().plusDays(
                        1
                    ).atStartOfDay(evaluatedAt.zone).toInstant(),
                    signals
                )
            }
        }
    }.distinctUntilChanged()

    private suspend fun read(
        selection: ProgressSelection,
        preferredHabit: String?,
        now: ZonedDateTime
    ): HabitProgress {
        val today = now.toLocalDate()
        val habits = db.habitDao().allInCreationOrder().map { it.toDomain() }
        val calendars = db.habitCycleDao().calendarsInWindow(Long.MIN_VALUE, Long.MAX_VALUE)
            .map { it.toDomain() }.groupBy { it.habitId }
        val latest = calendars.mapValues { (_, cycles) ->
            cycles.maxWith(compareBy<HabitCycle> { it.startDate }.thenByDescending { it.id })
        }
        val requested = habits.firstOrNull { it.id == selection.habitId }
        val selected = requested ?: habits.firstOrNull {
            it.id == preferredHabit && it.archivedAt == null
        } ?: habits.firstOrNull { it.archivedAt == null }
        val exact = selected?.let { calendars[it.id] }?.firstOrNull { it.id == selection.cycleId }
        val selectedId = (exact ?: selected?.let { latest[it.id] })?.id
        val profile = capacity.reconcile(today)
        val state = selectedId?.let {
            HabitPeriodPersistence(db, pointsPolicy, now.toInstant()).refresh(it, today)
        }
        val finals = db.habitCycleDao().allFinalizations().associateBy { it.cycleId }
        val index = habits.map { habit ->
            val cycles = calendars[habit.id].orEmpty()
                .sortedWith(compareBy<HabitCycle> { it.startDate }.thenByDescending { it.id })
                .mapIndexed { index, cycle -> entry(cycle, index + 1, today, finals[cycle.id]) }
                .asReversed()
            ProgressHabit(habit, cycles)
        }
        val selectedEntry = index.firstOrNull { it.habit.id == selected?.id }?.cycles
            ?.firstOrNull { it.cycle.id == selectedId }
        return HabitProgress(
            today,
            now.zone,
            index,
            selectedEntry?.let {
                history(it, checkNotNull(selected), today, state, finals[it.cycle.id])
            },
            capacity.snapshot(profile),
            (selection.habitId != null && requested == null) ||
                (selection.cycleId != null && exact == null)
        )
    }

    private suspend fun entry(
        cycle: HabitCycle,
        number: Int,
        today: LocalDate,
        final: CycleFinalizationEntity?
    ): ProgressCycle {
        val finalDate = final?.lastActiveEpochDay?.let(LocalDate::ofEpochDay)
        val status = when {
            finalDate != null -> ProgressCycleStatus.FINALIZED

            cycle.archivedOn != null -> ProgressCycleStatus.ARCHIVED

            else -> when (cycle.progressOn(today).status) {
                HabitCycleStatus.SCHEDULED -> ProgressCycleStatus.SCHEDULED
                HabitCycleStatus.ACTIVE -> ProgressCycleStatus.ACTIVE
                HabitCycleStatus.PAUSED -> ProgressCycleStatus.PAUSED
                HabitCycleStatus.COMPLETED -> ProgressCycleStatus.FINALIZING
                HabitCycleStatus.ARCHIVED -> ProgressCycleStatus.ARCHIVED
            }
        }
        return ProgressCycle(
            cycle,
            number,
            status,
            finalDate?.let {
                executions(cycle, it).size
            },
            finalDate
        )
    }

    private suspend fun history(
        entry: ProgressCycle,
        habit: Habit,
        today: LocalDate,
        state: HabitSkipState?,
        final: CycleFinalizationEntity?
    ): ProgressHistory {
        val cycle = entry.cycle
        val points = db.cyclePointsDao()
        return ProgressHistory(
            habit = habit,
            entry = entry,
            today = today,
            observedThrough = db.habitPeriodDao().observedThrough(
                cycle.id
            )?.let(LocalDate::ofEpochDay),
            completedDates = executions(cycle, entry.finalDate ?: today),
            periods = state?.periods.orEmpty().distinctBy { it.id },
            skips = state?.history.orEmpty(),
            balance = final?.finalBalance ?: points.balance(cycle.id),
            points = points.history(cycle.id).map { it.toDomain() },
            creditedPoints = points.periodContributions(cycle.id).associate {
                LocalDate.ofEpochDay(it.periodEpochDay) to it.creditedPoints
            }
        )
    }

    private suspend fun executions(cycle: HabitCycle, through: LocalDate) =
        cycle.recordedExecutions(
            db.habitHistoryDao().cycleCompletedDays(cycle.id).map(LocalDate::ofEpochDay),
            through
        )
}
