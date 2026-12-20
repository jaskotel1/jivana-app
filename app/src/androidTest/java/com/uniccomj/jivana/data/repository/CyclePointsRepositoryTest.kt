package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.repository.CyclePointsException
import com.uniccomj.jivana.domain.repository.CyclePointsRejection
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.JiveConditionScorer
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.SetHabitCompletionUseCase
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CyclePointsRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)

    @Test
    fun dailyAndLegacyAwardsAreDurableAndRepeatedReadsConsumeEachRevisionOnce() = runTest {
        for (schedule in listOf(
            HabitSchedule.Daily,
            HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        )) {
            withDatabase { db ->
                val first = Store(db, monday)
                val habit = first.create(schedule)
                first.complete(habit.id, monday, true)
                val cycle = first.cycleId(habit.id)
                val later = Store(db, monday.plusDays(1))
                val saved = later.points(cycle)
                assertEquals(10L, saved.balance)
                assertEquals(CyclePointsOperation.AWARD, saved.history.single().operation)
                assertEquals(HabitPeriodOutcome.FULL_SUCCESS, saved.history.single().sourceOutcome)
                assertNotNull(saved.lastUpdated)
                List(3) { async { later.ledger.synchronize(cycle, later.today) } }.awaitAll()
                assertEquals(saved, later.points(cycle))
            }
        }
    }

    @Test
    fun weeklyRewardAndCompletionCorrectionsAreAppendOnlyAndIgnoreStaleRevisions() = runTest {
        withDatabase { db ->
            val first = Store(db, monday.plusDays(6))
            val habit = first.create(HabitSchedule.WeeklyTarget(3))
            for (day in 0L..2L) first.complete(habit.id, monday.plusDays(day), true)
            val cycle = first.cycleId(habit.id)
            val later = Store(db, monday.plusWeeks(1))
            assertEquals(50L, later.points(cycle).balance)
            val source = db.habitPeriodDao().periods(cycle).single()
            later.complete(habit.id, monday.plusDays(2), false)
            val corrected = later.points(cycle)
            assertEquals(0L, corrected.balance)
            assertEquals(listOf(50L, -50L), corrected.history.map { it.delta })
            assertEquals(HabitPeriodOutcome.FAILURE, corrected.history.last().sourceOutcome)
            val stale = db.withTransaction {
                CyclePointsPersistence(db).apply(source, 50, later.clock.instant())
            }
            assertEquals(PointsRevisionResult.STALE, stale)
            assertEquals(corrected, later.points(cycle))
            later.complete(habit.id, monday.plusDays(2), true)
            val restored = later.points(cycle)
            assertEquals(50L, restored.balance)
            assertEquals(listOf(50L, -50L, 50L), restored.history.map { it.delta })
            val current = db.habitPeriodDao().periods(cycle).single()
            val repeated = db.withTransaction {
                CyclePointsPersistence(db).apply(current, 50, later.clock.instant())
            }
            assertEquals(PointsRevisionResult.DUPLICATE, repeated)
            assertEquals(restored, later.points(cycle))
        }
    }

    @Test
    fun neutralSkipAndFailureKeepZeroWhileRealSuccessRetainsItsAwardAfterUndoingSkip() = runTest {
        withDatabase { db ->
            val first = Store(db, monday.plusDays(6))
            val habit = first.create(HabitSchedule.WeeklyTarget(3))
            for (day in 0L..1L) first.complete(habit.id, monday.plusDays(day), true)
            val cycle = first.cycleId(habit.id)
            val skip = HabitSkip(HabitPeriodId(cycle, monday), 1)
            first.skips.setSkip(skip, true, "use", first.today)
            val later = Store(db, monday.plusWeeks(1))
            val neutral = later.points(cycle)
            assertEquals(0L, neutral.balance)
            assertEquals(
                HabitPeriodOutcome.CONDITIONAL_SUCCESS,
                neutral.history.single().sourceOutcome
            )
            later.skips.setSkip(skip, false, "undo", later.today)
            val failure = later.points(cycle)
            assertEquals(0L, failure.balance)
            assertEquals(HabitPeriodOutcome.FAILURE, failure.history.last().sourceOutcome)
            later.skips.setSkip(skip, true, "redo", later.today)
            later.complete(habit.id, monday.plusDays(2), true)
            assertEquals(50L, later.points(cycle).balance)
            later.skips.setSkip(skip, false, "undo-after-full", later.today)
            val full = later.points(cycle)
            assertEquals(50L, full.balance)
            assertEquals(0L, full.history.last().delta)
        }
    }

    @Test
    fun resetIsIdempotentAndOldCorrectionsNeverRestorePointsWhileNewPeriodsCanEarn() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create(HabitSchedule.Daily)
            first.complete(habit.id, monday, true)
            val cycle = first.cycleId(habit.id)
            val tuesday = Store(db, monday.plusDays(1))
            assertEquals(10L, tuesday.points(cycle).balance)
            List(3) { async { tuesday.ledger.reset(cycle, "reset", tuesday.today) } }.awaitAll()
            val reset = tuesday.points(cycle)
            assertEquals(0L, reset.balance)
            assertEquals(1L, reset.epoch)
            assertEquals(1, reset.history.count { it.operation == CyclePointsOperation.RESET })
            tuesday.complete(habit.id, monday, false)
            tuesday.complete(habit.id, monday, true)
            val corrected = tuesday.points(cycle)
            assertEquals(0L, corrected.balance)
            assertEquals(listOf(10L, -10L, 0L, 0L), corrected.history.map { it.delta })
            tuesday.complete(habit.id, tuesday.today, true)
            val wednesday = Store(db, monday.plusDays(2))
            val fresh = wednesday.points(cycle)
            assertEquals(10L, fresh.balance)
            wednesday.ledger.reset(cycle, "reset", wednesday.today)
            assertEquals(fresh, wednesday.points(cycle))
            assertEquals(
                listOf(monday, tuesday.today),
                wednesday.history.observeCompletedDates(habit.id, monday, wednesday.today).first()
            )
        }
    }

    @Test
    fun pausePreservesBalanceAndPartialWeekAfterResumeAwardsOnceWithoutRewardingPausedWeeks() =
        runTest {
            withDatabase { db ->
                val thursday = monday.plusDays(3)
                val first = Store(db, thursday)
                val habit = first.create(HabitSchedule.WeeklyTarget(3))
                first.complete(habit.id, monday, true)
                first.complete(habit.id, monday.plusDays(1), true)
                val cycle = first.cycleId(habit.id)
                first.cycles.pause(habit.id, thursday)
                val during = Store(db, monday.plusWeeks(1))
                assertEquals(0L, during.points(cycle).balance)
                assertTrue(during.points(cycle).history.isEmpty())
                val resume = monday.plusWeeks(2)
                val later = Store(db, resume)
                List(2) { async { later.cycles.resume(habit.id, thursday, resume) } }.awaitAll()
                val result = later.points(cycle)
                assertEquals(50L, result.balance)
                assertEquals(1, result.history.size)
                assertEquals(monday, result.history.single().periodId?.startDate)
                assertEquals(result, later.points(cycle))
            }
        }

    @Test
    fun cyclesAndResetTokensAreIsolatedAndResetDoesNotChangeJiveHistoryOrScoring() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create(HabitSchedule.Daily)
            first.complete(habit.id, monday, true)
            val cycle = first.cycleId(habit.id)
            val tuesday = Store(db, monday.plusDays(1))
            assertEquals(10L, tuesday.points(cycle).balance)
            tuesday.habits.archive(habit.id, tuesday.today.atStartOfDay(ZoneOffset.UTC))
            val second = tuesday.create(HabitSchedule.Daily, tuesday.today)
            tuesday.complete(second.id, tuesday.today, true)
            val secondCycle = tuesday.cycleId(second.id)
            val later = Store(db, monday.plusDays(2))
            val secondPoints = later.points(secondCycle)
            assertEquals(10L, secondPoints.balance)
            val before = later.history.observeDailyPerformance(later.today).first()
            val scorer = JiveConditionScorer(JiveScoringConfig())
            val condition = scorer.score(before)
            later.ledger.reset(cycle, "reset-isolated", later.today)
            assertEquals(0L, later.points(cycle).balance)
            assertEquals(secondPoints, later.points(secondCycle))
            assertEquals(before, later.history.observeDailyPerformance(later.today).first())
            assertEquals(
                condition,
                scorer.score(later.history.observeDailyPerformance(later.today).first())
            )
            val error = runCatching {
                later.ledger.reset(secondCycle, "reset-isolated", later.today)
            }.exceptionOrNull() as CyclePointsException
            assertEquals(CyclePointsRejection.RESET_REQUEST_CONFLICT, error.reason)
        }
    }

    @Test
    fun archivedCycleReadsAndResetDoNotSettleAReplacementWithOverduePeriods() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val old = first.create(HabitSchedule.Daily)
            val oldCycleId = first.cycleId(old.id)
            first.complete(old.id, monday, true, cycleId = oldCycleId)

            val tuesday = Store(db, monday.plusDays(1))
            tuesday.habits.archive(old.id, tuesday.today.atStartOfDay(ZoneOffset.UTC))
            val current = tuesday.create(HabitSchedule.Daily, tuesday.today)
            val currentCycleId = tuesday.cycleId(current.id)
            val later = Store(db, monday.plusWeeks(1))

            assertEquals(10L, later.points(oldCycleId).balance)
            later.failures.observe(oldCycleId, later.today).first()
            later.ledger.reset(oldCycleId, "archived-cycle-reset", later.today)
            val oldPoints = later.points(oldCycleId)
            assertEquals(0L, oldPoints.balance)
            assertEquals(1, oldPoints.history.count { it.operation == CyclePointsOperation.RESET })

            // A public read of the replacement would itself settle it and hide this regression.
            assertNull(db.habitPeriodDao().observedThrough(currentCycleId))
            assertTrue(db.habitPeriodDao().periods(currentCycleId).isEmpty())
            assertNull(db.cyclePointsDao().epoch(currentCycleId))
            assertTrue(db.cyclePointsDao().history(currentCycleId).isEmpty())
            assertTrue(db.failureRecoveryDao().effects(currentCycleId).isEmpty())
            assertTrue(db.failureRecoveryDao().reconciliations(currentCycleId).isEmpty())

            later.failures.observe(currentCycleId, later.today).first()
            assertTrue(db.habitPeriodDao().periods(currentCycleId).isNotEmpty())
            assertTrue(db.failureRecoveryDao().effects(currentCycleId).isNotEmpty())
            assertEquals(oldPoints, later.points(oldCycleId))
        }
    }

    @Test
    fun balanceRatesAndResetHistorySurviveReopenAndConcurrentSynchronization() = runTest {
        val name = "cycle-points-${UUID.randomUUID()}.db"
        try {
            val cycle = withDatabase(name) { db ->
                val first = Store(db, monday)
                val habit = first.create(HabitSchedule.Daily)
                first.complete(habit.id, monday, true)
                first.cycleId(habit.id)
            }
            val saved = withDatabase(name) { db ->
                val later = Store(db, monday.plusDays(1))
                List(4) { async { later.ledger.synchronize(cycle, later.today) } }.awaitAll()
                assertEquals(10L, later.points(cycle).balance)
                later.ledger.reset(cycle, "persistent-reset", later.today)
                later.points(cycle)
            }
            withDatabase(name) { db ->
                val reopened = Store(db, monday.plusDays(1))
                assertEquals(saved, reopened.points(cycle))
                reopened.ledger.reset(cycle, "persistent-reset", reopened.today)
                assertEquals(saved, reopened.points(cycle))
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun ledgerFailureRollsBackACompletionCorrectionAndItsSourceRevision() = runTest {
        withDatabase { db ->
            val first = Store(db, monday.plusDays(1))
            val habit = first.create(HabitSchedule.Daily)
            first.complete(habit.id, monday, true)
            val cycle = first.cycleId(habit.id)
            val before = first.points(cycle)
            val source = db.habitPeriodDao().periods(cycle)
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_points BEFORE INSERT ON cycle_points_events
                BEGIN SELECT RAISE(ABORT, 'fixture failure'); END
                """.trimIndent()
            )
            assertTrue(runCatching { first.complete(habit.id, monday, false) }.isFailure)
            assertEquals(source, db.habitPeriodDao().periods(cycle))
            assertEquals(before, first.points(cycle))
            assertEquals(
                listOf(monday),
                first.history.observeCompletedDates(habit.id, monday, monday).first()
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

    @Test
    fun futureBalanceChangesKeepTheCapturedRateForEarlierPeriodCorrections() = runTest {
        withDatabase { db ->
            val first = Store(db, monday)
            val habit = first.create(HabitSchedule.Daily)
            first.complete(habit.id, monday, true)
            val cycle = first.cycleId(habit.id)
            val later = Store(db, monday.plusDays(1))
            assertEquals(10L, later.points(cycle).balance)
            val changedPolicy = CyclePointsPolicy(20, 100)
            val changed = Store(db, monday.plusDays(2), changedPolicy)
            changed.complete(habit.id, monday, false)
            assertEquals(0L, changed.points(cycle).balance)
            changed.complete(habit.id, monday, true)
            assertEquals(10L, changed.points(cycle).balance)
            changed.complete(habit.id, monday.plusDays(1), true)
            assertEquals(30L, changed.points(cycle).balance)
            assertEquals(10L, db.cyclePointsDao().period(cycle, monday.toEpochDay())?.fullReward)
            assertEquals(
                20L,
                db.cyclePointsDao().period(cycle, monday.plusDays(1).toEpochDay())?.fullReward
            )
        }
    }

    private inner class Store(
        db: JivanaDatabase,
        val today: LocalDate,
        policy: CyclePointsPolicy = CyclePointsPolicy()
    ) {
        val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)
        val history =
            RoomHabitHistoryRepository(
                db,
                JiveScoringConfig(),
                HabitCompletionEvents(),
                clock,
                policy
            )
        val habits = RoomHabitRepository(db, history, HabitCyclePolicyDefaults.newCycle)
        val cycles =
            RoomHabitCycleRepository(db, HabitCyclePolicyDefaults.newCycle, pointsPolicy = policy)
        val skips = RoomHabitSkipRepository(db, pointsPolicy = policy)
        val ledger = RoomCyclePointsRepository(db, clock, policy)
        val failures = RoomFailureRecoveryRepository(db, clock, policy)
        val complete =
            SetHabitCompletionUseCase(history)

        suspend fun create(schedule: HabitSchedule, start: LocalDate = monday) = CreateHabitUseCase(
            habits,
            clock.forFixtureStart(start)
        ).createWithSchedule("Habit", "", schedule, startDate = start)

        suspend fun cycleId(habitId: String) = checkNotNull(cycles.observeCycle(habitId).first()).id

        suspend fun points(cycleId: String) = ledger.observe(cycleId, today).first()
    }
}
