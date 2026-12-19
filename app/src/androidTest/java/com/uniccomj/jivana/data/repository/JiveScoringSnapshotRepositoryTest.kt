package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.JiveMood
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.JiveConditionScorer
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.ObserveJiveConditionUseCase
import com.uniccomj.jivana.domain.usecase.SetHabitCompletionUseCase
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JiveScoringSnapshotRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)

    @Test
    fun legacyScheduleCountsOnlyPlannedDaysInTheProductionConditionPath() = runTest {
        withDatabase { db ->
            Store(db, monday).create(
                HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
            )
            for ((offset, failures) in listOf(3L to 1, 5L to 2, 10L to 3, 12L to 4)) {
                val store = Store(db, monday.plusDays(offset))
                val condition = store.condition()
                assertEquals(
                    failures,
                    store.snapshot().cycles.single().failures.consecutiveFailures
                )
                assertEquals(failures >= 4, condition.hidden)
            }
        }
    }

    @Test
    fun productionObservationAppliesF1ThroughF5AndAllSixRecoveryStepsExactlyOnce() = runTest {
        withDatabase { db ->
            val habit = Store(db, monday).create()
            repeat(5) { offset ->
                val store = Store(db, monday.plusDays(offset.toLong()))
                store.complete(habit.id, store.today, true)
            }
            val expected = listOf(
                JiveMood.SAD,
                JiveMood.VERY_SAD,
                JiveMood.DEVASTATED,
                JiveMood.DEVASTATED,
                JiveMood.DEVASTATED
            )
            expected.forEachIndexed { index, mood ->
                val store = Store(db, monday.plusDays(6L + index))
                val condition = store.condition()
                assertEquals(mood, condition.mood)
                assertEquals(index >= 3, condition.hidden)
            }
            val recovery = listOf(
                JiveMood.VERY_SAD,
                JiveMood.SAD,
                JiveMood.NEUTRAL,
                JiveMood.HAPPY,
                JiveMood.VERY_HAPPY,
                JiveMood.ECSTATIC
            )
            recovery.forEachIndexed { index, mood ->
                val store = Store(db, monday.plusDays(10L + index))
                store.complete(habit.id, store.today, true)
                val following = Store(db, store.today.plusDays(1))
                val condition = following.condition()
                assertEquals(mood, condition.mood)
                assertFalse(condition.hidden)
                assertEquals(condition, following.condition())
            }
        }
    }

    @Test
    fun weeklyCompletionCannotRestoreJiveUntilTheFullSuccessPeriodCloses() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create(HabitSchedule.WeeklyTarget(1))
            val later = Store(db, monday.plusWeeks(4))
            assertTrue(later.condition().hidden)
            later.complete(habit.id, later.today, true)
            assertTrue(later.condition().hidden)
            val following = Store(db, monday.plusWeeks(5))
            val condition = following.condition()
            assertFalse(condition.hidden)
            assertEquals(JiveMood.VERY_SAD, condition.mood)
            assertEquals(condition, following.condition())
            val cycle = first.cycleId(habit.id)
            assertEquals(
                1,
                following.points.observe(cycle, following.today).first().history.count {
                    it.operation == CyclePointsOperation.RESET
                }
            )
        }
    }

    @Test
    fun hiddenStateSurvivesNeutralSkipPauseResumeAndChangesAfterAnExplicitCorrection() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            val cycle = first.cycleId(habit.id)
            val later = Store(db, monday.plusDays(4))
            assertTrue(later.condition().hidden)
            RoomHabitSkipRepository(db).setSkip(
                HabitSkip(HabitPeriodId(cycle, later.today), 1),
                true,
                "neutral",
                later.today
            )
            val pause = monday.plusDays(5)
            val paused = Store(db, pause)
            paused.condition()
            paused.cycles.pause(habit.id, pause)
            val resume = pause.plusYears(5)
            val resumed = Store(db, resume)
            assertTrue(resumed.condition().hidden)
            resumed.cycles.resume(habit.id, pause, resume)
            assertTrue(resumed.condition().hidden)
            resumed.complete(habit.id, monday.plusDays(1), true)
            val corrected = resumed.condition()
            assertFalse(corrected.hidden)
            assertEquals(corrected, resumed.condition())
            assertEquals(0L, resumed.points.observe(cycle, resume).first().balance)
        }
    }

    @Test
    fun completedArchivedAndFutureCyclesStopApplyingVisibilityWithoutMaxingCondition() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            assertTrue(Store(db, monday.plusDays(4)).condition().hidden)
            val completed = Store(db, monday.plusDays(61))
            assertFalse(completed.condition().hidden)
            assertEquals(JiveMood.DEVASTATED, completed.condition().mood)
            completed.habits.archive(habit.id, completed.today.atStartOfDay(ZoneOffset.UTC))
            val future = completed.today.plusDays(7)
            CreateHabitUseCase(completed.habits, completed.clock).createWithSchedule(
                "Future",
                "",
                HabitSchedule.Daily,
                startDate = future
            )
            val condition = completed.condition()
            assertFalse(condition.hidden)
            assertEquals(JiveMood.DEVASTATED, condition.mood)
        }
    }

    @Test
    fun openWeeklyGoalContributesOnlyActualCompletionsToActivity() = runTest {
        withDatabase { db ->
            val store = Store(db, monday)
            val habit = store.create(HabitSchedule.WeeklyTarget(3))
            assertTrue(store.snapshot().activity.isEmpty())
            store.complete(habit.id, monday, true)
            store.complete(habit.id, monday, true)
            assertTrue(store.history.observeDailyPerformance(monday).first().isEmpty())
            val snapshot = store.snapshot()
            assertTrue(snapshot.cycles.single().failures.steps.isEmpty())
            assertEquals(1, snapshot.activity.single().completedHabitCount)
            assertEquals(1, snapshot.activity.single().plannedHabitCount)
            assertEquals(monday, snapshot.activity.single().date)
            val saturday = Store(db, monday.plusDays(5)).snapshot()
            assertTrue(saturday.cycles.single().failures.steps.isEmpty())
            assertEquals(snapshot.activity, saturday.activity)
        }
    }

    @Test
    fun twoFailuresSurviveAVeryLongPauseAndResumeAddsNeitherSuccessNorActivity() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            val pause = monday.plusDays(2)
            val paused = Store(db, pause)
            paused.ensure(pause)
            paused.cycles.pause(habit.id, pause)
            val before = paused.snapshot()
            val resume = monday.plusYears(20)
            val later = Store(db, resume)
            later.ensure(resume)
            val during = later.snapshot()
            assertEquals(before, during)
            assertEquals(2, during.cycles.single().failures.consecutiveFailures)
            later.cycles.resume(habit.id, pause, resume)
            later.cycles.resume(habit.id, pause, resume)
            assertEquals(2, later.snapshot().cycles.single().failures.consecutiveFailures)
            val following = Store(db, resume.plusDays(1))
            assertEquals(3, following.snapshot().cycles.single().failures.consecutiveFailures)
            val cycle = first.cycleId(habit.id)
            assertEquals(
                1,
                following.points.observe(cycle, following.today).first().history.count {
                    it.operation == CyclePointsOperation.RESET
                }
            )
        }
    }

    @Test
    fun catchUpSkipPauseResumeAndRepeatedReadsNeverEmitCompletionReactions() = runTest {
        withDatabase { db ->
            val events = HabitCompletionEvents()
            var reactions = 0
            val job = launch(UnconfinedTestDispatcher(testScheduler)) {
                events.completions.collect { reactions++ }
            }
            try {
                val first = Store(db, monday, events)
                val habit = first.create()
                val cycle = first.cycleId(habit.id)
                RoomHabitSkipRepository(db).setSkip(
                    HabitSkip(HabitPeriodId(cycle, monday), 1),
                    true,
                    "skip",
                    monday
                )
                val next = Store(db, monday.plusDays(1), events)
                next.cycles.pause(habit.id, next.today)
                val resume = monday.plusMonths(2)
                next.cycles.resume(habit.id, next.today, resume)
                val resumed = Store(db, resume, events)
                resumed.snapshot()
                resumed.snapshot()
                assertEquals(0, reactions)
                resumed.complete(habit.id, resume, true)
                resumed.complete(habit.id, resume, true)
                resumed.snapshot()
                assertEquals(1, reactions)
                resumed.complete(habit.id, resume, false)
                assertEquals(1, reactions)
            } finally {
                job.cancel()
            }
        }
    }

    @Test
    fun optimizedActivityEqualsFullReferenceAndNeverTrimsTheOldFailureSeries() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            val paused = Store(db, monday.plusDays(2))
            paused.ensure(paused.today)
            paused.cycles.pause(habit.id, paused.today)
            val dates = List(365) { monday.plusYears(10).plusDays(it.toLong()) }
            first.history.scheduleHabit("legacy", dates.toSet())
            for (date in dates) {
                db.habitHistoryDao().writeHabitCompletion("legacy", date.toEpochDay(), true)
            }
            val snapshot = Store(db, dates.last()).snapshot()
            val full = db.habitHistoryDao().observeDailyPerformance(
                Long.MIN_VALUE,
                dates.last().toEpochDay(),
                includeWeeklyActivity = true
            ).first().map { row ->
                row.toDomain()
            }
            val scorer = JiveConditionScorer()
            assertEquals(scorer.score(full), scorer.score(snapshot.activity))
            assertEquals(JiveScoringConfig().energyFullRecoveryDays, snapshot.activity.size)
            assertEquals(2, snapshot.cycles.single().failures.consecutiveFailures)
            assertTrue(
                snapshot.cycles.single().failures.steps.last().periodId.startDate <
                    snapshot.activity.first().date
            )
        }
    }

    @Test
    fun concurrentCorrectionAndReadsAlwaysUseMatchingActivityAndPeriodRevisions() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            val later = Store(db, monday.plusDays(4))
            later.ensure(later.today)
            later.snapshot()
            val snapshots = List(12) { index ->
                async {
                    if (index % 2 == 0) later.complete(habit.id, monday.plusDays(1), true)
                    later.snapshot()
                }
            }.awaitAll()
            for (snapshot in snapshots) {
                val corrected = snapshot.activity.single { it.date == monday.plusDays(1) }
                    .completedHabitCount == 1
                assertEquals(
                    if (corrected) 2 else 4,
                    snapshot.cycles.single().failures.consecutiveFailures
                )
                assertEquals(!corrected, snapshot.cycles.single().failures.hidden)
            }
            assertEquals(later.snapshot(), later.snapshot())
        }
    }

    @Test
    fun reopeningDuringPausePreservesTheSnapshotAndLaterWeeklySettlementIsIdempotent() = runTest {
        val name = "jive-scoring-${UUID.randomUUID()}.db"
        try {
            val pause = monday.plusWeeks(2)
            val saved = withDatabase(name) { db ->
                val first = Store(db, monday)
                val habit = first.create(HabitSchedule.WeeklyTarget(3))
                val paused = Store(db, pause)
                paused.cycles.pause(habit.id, pause)
                habit.id to Store(db, pause.plusYears(3)).snapshot()
            }
            withDatabase(name) { db ->
                val resume = pause.plusYears(3)
                val reopened = Store(db, resume)
                assertEquals(saved.second, reopened.snapshot())
                reopened.cycles.resume(saved.first, pause, resume)
                val following = Store(db, resume.plusWeeks(2))
                val snapshot = following.snapshot()
                assertTrue(snapshot.cycles.single().failures.consecutiveFailures >= 3)
                assertEquals(snapshot, following.snapshot())
                val cycle = following.cycleId(saved.first)
                assertEquals(
                    1,
                    following.points.observe(cycle, following.today).first().history.count {
                        it.operation == CyclePointsOperation.RESET
                    }
                )
                assertTrue(snapshot.activity.isEmpty())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private inline fun <T> withDatabase(name: String? = null, block: (JivanaDatabase) -> T): T {
        val database = if (name == null) {
            Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
        } else {
            Room.databaseBuilder(context, JivanaDatabase::class.java, name).build()
        }
        try {
            return block(database)
        } finally {
            database.close()
        }
    }

    private inner class Store(
        db: JivanaDatabase,
        val today: LocalDate,
        events: HabitCompletionEvents = HabitCompletionEvents()
    ) {
        val clock = Clock.fixed(
            today.atStartOfDay(ZoneOffset.UTC).toInstant(),
            ZoneOffset.UTC
        )
        val history = RoomHabitHistoryRepository(db, JiveScoringConfig(), events, clock)
        val habits = RoomHabitRepository(db, history, HabitCyclePolicyDefaults.newCycle)
        val cycles = RoomHabitCycleRepository(db, HabitCyclePolicyDefaults.newCycle)
        val points = RoomCyclePointsRepository(db, clock)
        val ensure = EnsureHabitSchedulesUseCase(habits, clock)
        val complete = SetHabitCompletionUseCase(history)

        suspend fun create(schedule: HabitSchedule = HabitSchedule.Daily) = CreateHabitUseCase(
            habits,
            clock.forFixtureStart(monday)
        ).createWithSchedule("Habit", "", schedule, startDate = monday)

        suspend fun cycleId(habitId: String) = checkNotNull(cycles.observeCycle(habitId).first()).id

        suspend fun snapshot() = history.observeJiveScoringSnapshot(today).first()

        suspend fun condition() =
            ObserveJiveConditionUseCase(history, JiveConditionScorer(), ensure)(today).first()
    }
}
