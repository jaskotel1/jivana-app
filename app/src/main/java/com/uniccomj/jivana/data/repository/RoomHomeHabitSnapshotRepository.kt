package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitSkipState
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitCycle
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.repository.HomeHabitSnapshotRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.CalculateFailureRecoveryUseCase
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.EvaluateHabitMotivationUseCase
import com.uniccomj.jivana.domain.usecase.JiveConditionScorer
import com.uniccomj.jivana.domain.usecase.JivePeriodConditionAdapter
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/** Clock bookkeeping is separate from the snapshot's observable identity. */
internal data class TimedHomeHabitSnapshot(
    val snapshot: HomeHabitSnapshot,
    val evaluatedAt: ZonedDateTime
)

@OptIn(ExperimentalCoroutinesApi::class)
class RoomHomeHabitSnapshotRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val clock: Clock,
    private val history: RoomHabitHistoryRepository,
    private val cycles: RoomHabitCycleRepository,
    private val schedules: EnsureHabitSchedulesUseCase,
    private val scorer: JiveConditionScorer,
    private val pointsPolicy: CyclePointsPolicy,
    capacityPolicy: HabitCapacityPolicy,
    capacityAvailability: HabitCapacityAvailability,
    private val time: BusinessTime = BusinessTime(clock)
) : HomeHabitSnapshotRepository {
    private val capacity = HabitCapacityPersistence(database, capacityPolicy, capacityAvailability)
    private val periodCondition = JivePeriodConditionAdapter(scorer)
    private val evaluateMotivation = EvaluateHabitMotivationUseCase()

    override fun observe(refreshes: Flow<Unit>): Flow<HomeHabitSnapshot> = flow {
        coroutineScope {
            val signals = Channel<Unit>(Channel.CONFLATED)
            launch {
                merge(roomChanges(), refreshes, time.changes.map { }).collect { signals.send(it) }
            }
            signals.receive()
            while (true) {
                val (snapshot, evaluatedAt) = time.write { timedSnapshot() }
                emit(snapshot)
                clock.awaitHomeSnapshotRefresh(
                    evaluatedAt,
                    snapshot.nextMotivationRefreshAt,
                    signals
                )
            }
        }
    }.distinctUntilChanged()

    private fun roomChanges(): Flow<Unit> = database.invalidationTracker.createFlow(
        "habits", "habit_cycles", "habit_cycle_pauses", "habit_schedules",
        "habit_completions", "cycle_completions", "cycle_schedules", "habit_day_interactions",
        "habit_skip_changes", "habit_periods", "habit_cycle_observations",
        "cycle_points_events", "cycle_finalizations", "failure_effects", "jive_returns",
        "profile_habit_capacity", "profile_active_dates", "profile_habit_slot_grants"
    ).map { }

    internal suspend fun snapshot(): HomeHabitSnapshot = timedSnapshot().snapshot

    internal suspend fun timedSnapshot(): TimedHomeHabitSnapshot = database.withTransaction {
        val now = clock.instant().atZone(clock.zone)
        val date = now.toLocalDate()
        val profile = capacity.reconcile(date)
        schedules.ensureOnDate(date)

        val habits = database.habitDao().getActiveInCreationOrder()
        val cycleIds = habits.associate { habit ->
            habit.id to database.habitCycleDao().getLatestCycle(habit.id)?.cycle?.id
        }
        val periodStates = HabitPeriodPersistence(database, pointsPolicy, now.toInstant())
            .refreshAll(cycleIds.values.filterNotNull(), date)
        val canChangeToday = !database.isClosedProfileDate(date)
        val cards = habits.map { habit ->
            val current = periodStates[cycleIds[habit.id]]?.let { readCycle(habit, it) }
            val firstStart = maxOf(date.toEpochDay(), habit.startEpochDay)
            val canStart = current == null &&
                firstStart > (profile.closedThroughEpochDay ?: Long.MIN_VALUE)
            HomeHabit(habit.toDomain(), current, canChangeToday, canStart)
        }
        val jiveActivity = history.readJiveActivity(date)
        val condition = periodCondition.apply(
            scorer.score(jiveActivity),
            database.readJiveCycleConditions(date),
            date
        )
        val (sequence, proof) = JiveReturnPersistence(database).read(condition.hidden, date)
        val snapshot = HomeHabitSnapshot(
            date,
            cards,
            capacity.snapshot(profile),
            condition,
            sequence,
            proof,
            now.zone,
            cards.associate { it.habitId to evaluateMotivation(it, now) },
            hasJiveHistory = jiveActivity.isNotEmpty()
        )
        TimedHomeHabitSnapshot(snapshot, now)
    }

    private suspend fun readCycle(habit: HabitEntity, skips: HabitSkipState): HomeHabitCycle {
        val dao = database.habitCycleDao()
        val cycle = checkNotNull(dao.getById(skips.cycleId)).toDomain()
        val observed = database.habitPeriodDao().observedThrough(
            cycle.id
        )?.let(LocalDate::ofEpochDay)
        return HomeHabitCycle(
            cycle = cycle,
            state = cycles.readProgress(cycle, habit, skips.onDate),
            skips = skips,
            completedDates = database.habitHistoryDao().cycleCompletedDays(cycle.id)
                .mapTo(linkedSetOf(), LocalDate::ofEpochDay),
            observedThrough = observed,
            balance = database.cyclePointsDao().balance(cycle.id),
            finalBalance = dao.finalization(cycle.id)?.finalBalance,
            consecutiveFailures = CalculateFailureRecoveryUseCase()(
                skips.periods
            ).consecutiveFailures
        )
    }
}
