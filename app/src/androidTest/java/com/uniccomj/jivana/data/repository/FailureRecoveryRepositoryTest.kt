package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.FailureEffectKind
import com.uniccomj.jivana.domain.model.FailureMoodDirective
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.JiveConditionScorer
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.SetHabitCompletionUseCase
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FailureRecoveryRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)

    @Test
    fun dailyF1ThroughF5ResetAndHideOnceAndANewFullSuccessRestoresJive() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            first.complete(habit.id, monday, true)
            val cycle = first.cycleId(habit.id)
            for (count in 1..5) {
                val later = Store(db, monday.plusDays(count.toLong() + 1))
                val state = later.state(cycle)
                assertEquals(count, state.projection.consecutiveFailures)
                assertEquals(count >= 4, state.projection.hidden)
                val points = later.points(cycle)
                assertEquals(if (count < 3) 10L else 0L, points.balance)
                assertFalse(
                    points.history.any {
                        it.operation == CyclePointsOperation.ADJUSTMENT && it.delta < 0
                    }
                )
                assertEquals(
                    if (count >= 3) 1 else 0,
                    points.history.count { it.operation == CyclePointsOperation.RESET }
                )
                assertEquals(
                    if (count >= 4) 1 else 0,
                    state.events.count { it.kind == FailureEffectKind.HIDE }
                )
            }
            val sunday = Store(db, monday.plusDays(6))
            sunday.complete(habit.id, sunday.today, true)
            val restored = Store(db, monday.plusDays(7))
            val state = restored.state(cycle)
            assertEquals(0, state.projection.consecutiveFailures)
            assertFalse(state.projection.hidden)
            assertEquals(
                FailureMoodDirective.GRADUAL_RECOVERY,
                state.projection.latestMoodDirective?.moodDirective
            )
            assertEquals(1, state.events.count { it.kind == FailureEffectKind.RESTORE })
            assertEquals(10L, restored.points(cycle).balance)
            assertEquals(state, restored.state(cycle))
        }
    }

    @Test
    fun neutralSkipAndTwoPausesPreserveTheSeriesAndTheResetReceipt() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            val cycle = first.cycleId(habit.id)
            val tuesday = Store(db, monday.plusDays(1))
            assertEquals(1, tuesday.state(cycle).projection.consecutiveFailures)
            tuesday.skips.setSkip(
                HabitSkip(HabitPeriodId(cycle, tuesday.today), 1),
                true,
                "neutral",
                tuesday.today
            )
            val wednesday = Store(db, monday.plusDays(2))
            assertEquals(1, wednesday.state(cycle).projection.consecutiveFailures)
            val pauseDate = monday.plusDays(3)
            val paused = Store(db, pauseDate)
            assertEquals(2, paused.state(cycle).projection.consecutiveFailures)
            paused.cycles.pause(habit.id, pauseDate)
            assertEquals(
                2,
                Store(db, pauseDate.plusDays(6)).state(cycle).projection.consecutiveFailures
            )
            val resume = pauseDate.plusDays(7)
            paused.cycles.resume(habit.id, pauseDate, resume)
            val following = Store(db, resume.plusDays(1))
            assertEquals(3, following.state(cycle).projection.consecutiveFailures)
            following.cycles.pause(habit.id, following.today)
            val secondResume = following.today.plusDays(3)
            following.cycles.resume(habit.id, following.today, secondResume)
            val final = Store(db, secondResume.plusDays(1))
            assertEquals(4, final.state(cycle).projection.consecutiveFailures)
            assertTrue(final.state(cycle).projection.hidden)
            assertEquals(
                1,
                final.points(cycle).history.count {
                    it.operation ==
                        CyclePointsOperation.RESET
                }
            )
            assertEquals(2, final.cycles.observeCycle(habit.id).first()?.pauses?.size)
        }
    }

    @Test
    fun weeklyFailuresCountClosedWeeksAndWholePausedWeeksDoNotBreakTheSeries() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create(HabitSchedule.WeeklyTarget(3))
            val cycle = first.cycleId(habit.id)
            assertEquals(
                0,
                Store(db, monday.plusDays(6)).state(cycle).projection.consecutiveFailures
            )
            assertEquals(
                1,
                Store(db, monday.plusWeeks(1)).state(cycle).projection.consecutiveFailures
            )
            val paused = Store(db, monday.plusWeeks(2))
            assertEquals(2, paused.state(cycle).projection.consecutiveFailures)
            paused.cycles.pause(habit.id, paused.today)
            val resume = monday.plusWeeks(4)
            assertEquals(
                2,
                Store(db, resume.minusDays(1)).state(cycle).projection.consecutiveFailures
            )
            paused.cycles.resume(habit.id, paused.today, resume)
            val following = Store(db, resume.plusWeeks(1))
            val state = following.state(cycle)
            assertEquals(3, state.projection.consecutiveFailures)
            assertEquals(
                listOf(monday, monday.plusWeeks(1), resume),
                state.projection.steps.map { it.periodId.startDate }
            )
            assertEquals(
                1,
                following.points(cycle).history.count {
                    it.operation ==
                        CyclePointsOperation.RESET
                }
            )
        }
    }

    @Test
    fun correctionsDeactivateCausesWithoutUndoingPointsAndReinstatementReusesReceipts() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            first.complete(habit.id, monday, true)
            val cycle = first.cycleId(habit.id)
            val later = Store(db, monday.plusDays(5))
            val original = later.state(cycle)
            assertTrue(original.projection.hidden)
            assertEquals(0L, later.points(cycle).balance)
            later.complete(habit.id, monday.plusDays(2), true)
            val corrected = later.state(cycle)
            assertEquals(2, corrected.projection.consecutiveFailures)
            assertFalse(corrected.projection.hidden)
            assertTrue(corrected.events.all { !it.active })
            assertEquals(0L, later.points(cycle).balance)
            assertTrue(
                corrected.reconciliations.last().sources.any {
                    it.periodId.startDate == monday.plusDays(2) &&
                        it.outcome == HabitPeriodOutcome.FULL_SUCCESS && it.revision > 0
                }
            )
            later.complete(habit.id, monday.plusDays(2), false)
            val reinstated = later.state(cycle)
            assertTrue(reinstated.projection.hidden)
            assertEquals(original.events.map { it.id }, reinstated.events.map { it.id })
            assertEquals(
                1,
                later.points(cycle).history.count {
                    it.operation ==
                        CyclePointsOperation.RESET
                }
            )
            later.complete(habit.id, monday.plusDays(4), true)
            assertFalse(later.state(cycle).projection.hidden)
            assertEquals(10L, later.points(cycle).balance)
        }
    }

    @Test
    fun movingF3AndF4WithinTheCorrectedSeriesDoesNotCreateAnotherResetOrHide() = runTest {
        withDatabase { db ->
            val store = Store(db, monday.plusDays(5))
            val habit = store.create()
            val cycle = store.cycleId(habit.id)
            val before = store.state(cycle)
            assertEquals(5, before.projection.consecutiveFailures)
            store.complete(habit.id, monday, true)
            val after = store.state(cycle)
            assertEquals(4, after.projection.consecutiveFailures)
            assertEquals(before.events.map { it.id }, after.events.map { it.id })
            store.complete(habit.id, monday.plusDays(1), true)
            assertEquals(3, store.state(cycle).projection.consecutiveFailures)
            assertFalse(store.state(cycle).projection.hidden)
            assertEquals(
                1,
                store.points(cycle).history.count {
                    it.operation ==
                        CyclePointsOperation.RESET
                }
            )
        }
    }

    @Test
    fun historicalF3PreservesPointsEarnedByALaterSuccessfulPeriodDuringCatchUp() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            val friday = monday.plusDays(4)
            first.history.scheduleHabit(habit.id, setOf(friday))
            db.habitHistoryDao().setHabitCompleted(habit.id, monday.toEpochDay(), true)
            db.habitHistoryDao().setHabitCompleted(habit.id, friday.toEpochDay(), true)
            val cycle = first.cycleId(habit.id)
            val later = Store(db, monday.plusWeeks(1))
            val state = later.state(cycle)
            assertEquals(2, state.projection.consecutiveFailures)
            val points = later.points(cycle)
            assertEquals(10L, points.balance)
            assertEquals(
                -10L,
                points.history.single {
                    it.operation == CyclePointsOperation.RESET
                }.delta
            )
            later.complete(habit.id, friday, false)
            assertEquals(0L, later.points(cycle).balance)
            later.complete(habit.id, friday, true)
            assertEquals(10L, later.points(cycle).balance)
        }
    }

    @Test
    fun aNewDisjointFailureEpisodeCanResetAgainAfterAFullSuccess() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            first.complete(habit.id, monday, true)
            val cycle = first.cycleId(habit.id)
            val friday = Store(db, monday.plusDays(4))
            assertEquals(3, friday.state(cycle).projection.consecutiveFailures)
            friday.complete(habit.id, friday.today, true)
            val following = Store(db, monday.plusDays(8))
            assertEquals(3, following.state(cycle).projection.consecutiveFailures)
            val points = following.points(cycle)
            assertEquals(0L, points.balance)
            assertEquals(2, points.history.count { it.operation == CyclePointsOperation.RESET })
            assertEquals(
                2,
                following.state(cycle).events.count {
                    it.kind ==
                        FailureEffectKind.RESET_POINTS
                }
            )
        }
    }

    @Test
    fun concurrentReadsAndReopenPreserveEffectsAndReconciliationHistory() = runTest {
        val name = "failure-recovery-${UUID.randomUUID()}.db"
        try {
            val cycle = withDatabase(name) { db ->
                val store = Store(db, monday)
                store.cycleId(store.create().id)
            }
            val saved = withDatabase(name) { db ->
                val store = Store(db, monday.plusDays(5))
                val states = List(4) { async { store.state(cycle) } }.awaitAll()
                assertEquals(1, states.toSet().size)
                assertEquals(
                    1,
                    store.points(cycle).history.count {
                        it.operation ==
                            CyclePointsOperation.RESET
                    }
                )
                states.first()
            }
            withDatabase(name) { db ->
                val reopened = Store(db, monday.plusDays(5))
                assertEquals(saved, reopened.state(cycle))
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun cyclesStayIsolatedAndTheExistingJiveScorerKeepsTheSameInputAndResult() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            val cycle = first.cycleId(habit.id)
            val sunday = Store(db, monday.plusDays(6))
            sunday.habits.archive(habit.id, sunday.today.atStartOfDay(ZoneOffset.UTC))
            val other = sunday.create(start = sunday.today)
            sunday.complete(other.id, sunday.today, true)
            val secondCycle = sunday.cycleId(other.id)
            val next = Store(db, monday.plusWeeks(1))
            val history = next.history.observeDailyPerformance(next.today).first()
            val condition = JiveConditionScorer().score(history)
            val otherState = next.state(secondCycle)
            val hidden = next.state(cycle)
            assertTrue(hidden.projection.hidden)
            assertFalse(otherState.projection.hidden)
            assertEquals(0, otherState.projection.consecutiveFailures)
            assertEquals(otherState, next.state(secondCycle))
            assertEquals(history, next.history.observeDailyPerformance(next.today).first())
            assertEquals(
                condition,
                JiveConditionScorer().score(
                    next.history.observeDailyPerformance(next.today).first()
                )
            )
        }
    }

    @Test
    fun reconciliationFailureRollsBackTheCorrectionResetAndEffectReceiptsTogether() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create()
            first.complete(habit.id, monday, true)
            val wednesday = Store(db, monday.plusDays(2))
            wednesday.complete(habit.id, wednesday.today, true)
            val friday = Store(db, monday.plusDays(4))
            val cycle = friday.cycleId(habit.id)
            val state = friday.state(cycle)
            val points = friday.points(cycle)
            val sources = db.habitPeriodDao().periods(cycle)
            assertEquals(20L, points.balance)
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_reconciliation BEFORE INSERT ON failure_reconciliations
                BEGIN SELECT RAISE(ABORT, 'fixture failure'); END
                """.trimIndent()
            )
            assertTrue(
                runCatching {
                    friday.complete(habit.id, wednesday.today, false)
                }.isFailure
            )
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_reconciliation")
            assertEquals(sources, db.habitPeriodDao().periods(cycle))
            assertEquals(points, friday.points(cycle))
            assertEquals(state, friday.state(cycle))
            assertEquals(
                listOf(monday, wednesday.today),
                friday.history.observeCompletedDates(habit.id, monday, friday.today).first()
            )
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

    private inner class Store(db: JivanaDatabase, val today: LocalDate) {
        private val clock = Clock.fixed(
            today.atStartOfDay(ZoneOffset.UTC).toInstant(),
            ZoneOffset.UTC
        )
        val history =
            RoomHabitHistoryRepository(db, JiveScoringConfig(), HabitCompletionEvents(), clock)
        val habits = RoomHabitRepository(db, history)
        val cycles = RoomHabitCycleRepository(db)
        val skips = RoomHabitSkipRepository(db)
        private val failures = RoomFailureRecoveryRepository(db, clock)
        private val ledger = RoomCyclePointsRepository(db, clock)
        val complete =
            SetHabitCompletionUseCase(
                habits,
                history,
                EnsureHabitSchedulesUseCase(habits, clock),
                clock
            )

        suspend fun create(
            schedule: HabitSchedule = HabitSchedule.Daily,
            start: LocalDate = monday
        ) = CreateHabitUseCase(
            habits,
            clock
        ).createWithSchedule("Habit", "", schedule, startDate = start)

        suspend fun cycleId(habitId: String) = checkNotNull(cycles.observeCycle(habitId).first()).id

        suspend fun state(cycleId: String) = failures.observe(cycleId, today).first()

        suspend fun points(cycleId: String) = ledger.observe(cycleId, today).first()
    }
}
