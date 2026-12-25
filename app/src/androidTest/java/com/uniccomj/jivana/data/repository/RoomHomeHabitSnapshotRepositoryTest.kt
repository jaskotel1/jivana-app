package com.uniccomj.jivana.data.repository

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCreationBlock
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.HomeJiveReturnSession
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.model.MotivationIntensity
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.JiveConditionScorer
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomHomeHabitSnapshotRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)

    @Test
    fun snapshotDistinguishesInitialConditionFromPersistedJiveHistory() = runTest {
        withStore { store ->
            assertFalse(store.snapshot().hasJiveHistory)
            val habit = store.create("first")
            store.complete(habit)
            assertTrue(store.snapshot().hasJiveHistory)
        }
    }

    @Test
    fun dailyAndWeeklyRowsPublishIndependentCompletionPauseAndBalance() = runTest {
        withStore { store ->
            val daily = store.create("daily")
            val weekly = store.create("weekly", HabitSchedule.WeeklyTarget(3))
            val dailyCycle = store.cycleId(daily)
            val weeklyCycle = store.cycleId(weekly)
            assertEquals(listOf(daily, weekly), store.snapshot().habits.map { it.habitId })

            store.complete(daily)
            store.day(1)
            store.cycles.pause(daily, store.today, dailyCycle)
            store.complete(weekly)
            store.skips.setSkip(
                HabitSkip(HabitPeriodId(weeklyCycle, monday), 1),
                true,
                "weekly-skip",
                store.today
            )
            val paused = store.snapshot()
            assertEquals(HabitCycleStatus.PAUSED, paused.row(daily).state.progress.status)
            assertEquals(1, paused.row(daily).state.progress.activeDays)
            assertEquals(1, paused.row(daily).state.pauseAllowance.remaining)
            assertEquals(10L, paused.row(daily).balance)
            assertEquals(2, paused.row(weekly).state.pauseAllowance.remaining)
            assertEquals(3, paused.row(daily).skips.remaining)
            assertEquals(2, paused.row(weekly).skips.remaining)
            assertEquals(setOf(store.today), paused.row(weekly).completedDates)
            assertEquals(weeklyCycle, paused.row(weekly).skips.currentPeriod?.id?.cycleId)
            assertEquals(3, paused.row(weekly).skips.currentPeriod?.effectiveTarget)
            assertEquals(0L, paused.row(weekly).balance)
            assertNull(paused.resolveSelection(daily)?.completionRejection(monday))
            assertEquals(weekly, paused.resolveSelection(weekly)?.habitId)
            assertEquals(MotivationEvent.PAUSED, paused.selectedMotivation(daily).context.event)
            assertEquals(
                MotivationIntensity.CALM,
                paused.selectedMotivation(daily).context.intensity
            )
            val weeklyMotivation = paused.selectedMotivation(weekly)
            assertEquals(weeklyCycle, weeklyMotivation.context.cycleId)
            assertEquals(MotivationEvent.READY, weeklyMotivation.context.event)
            assertEquals(2, weeklyMotivation.progress!!.period.requiredAfterSkip)
            assertFalse(weeklyMotivation.canPromptForGoalToday)

            store.day(2)
            store.cycles.resume(daily, monday.plusDays(1), store.today, dailyCycle)
            val resumed = store.snapshot()
            assertEquals(2, resumed.row(daily).state.progress.activeDays)
            assertEquals(1, resumed.row(daily).state.pauseAllowance.remaining)
            assertEquals(paused.row(weekly).completedDates, resumed.row(weekly).completedDates)
            assertEquals(MotivationEvent.READY, resumed.selectedMotivation(daily).context.event)
            assertTrue(resumed.selectedMotivation(weekly).canPromptForGoalToday)
            store.cycles.archiveCycle(daily, dailyCycle)
            val archived = store.snapshot()
            assertEquals(weekly, archived.resolveSelection(daily)?.habitId)
            assertEquals(1, archived.capacity.occupiedSlots)
            assertEquals(weeklyCycle, archived.row(weekly).cycle.id)
            assertEquals(2, archived.row(weekly).skips.remaining)
            assertEquals(setOf(weekly), archived.motivationByHabit.keys)
            assertEquals(archived.selectedMotivation(weekly), archived.selectedMotivation(daily))
        }
    }

    @Test
    fun simultaneousSnapshotAndCorrectionExposeOnlyMatchingWeeklyResultsAndPoints() = runTest {
        withStore { store ->
            val weekly = store.create("weekly", HabitSchedule.WeeklyTarget(1))
            store.create("daily")
            val cycle = store.cycleId(weekly)
            store.complete(weekly)
            store.day(7)
            assertEquals(50L, store.snapshot().row(weekly).balance)
            val write = async {
                store.history.setHabitCompletedWithSchedule(weekly, monday, false, cycle)
            }
            val readers = List(3) { async { store.snapshot().row(weekly) } }.awaitAll()
            write.await()
            for (row in readers + store.snapshot().row(weekly)) {
                val period = row.skips.periods.first()
                assertEquals(cycle, period.id.cycleId)
                if (monday in row.completedDates) {
                    assertEquals(HabitPeriodOutcome.FULL_SUCCESS, period.outcome)
                    assertEquals(50L, row.balance)
                } else {
                    assertEquals(HabitPeriodOutcome.FAILURE, period.outcome)
                    assertEquals(0L, row.balance)
                }
            }
        }
    }

    @Test
    fun simultaneousRecoveriesInOneCommitHaveNoUniqueSource() = runTest {
        withStore { store ->
            val a = store.create("a")
            val b = store.create("b")
            store.day(4)
            assertTrue(store.snapshot().condition.hidden)
            store.complete(a)
            store.complete(b)
            store.day(5)
            val snapshots = List(2) { async { store.home.observe().first() } }.awaitAll()
            snapshots.forEach {
                assertFalse(it.condition.hidden)
                assertNull(it.returnEvidence)
                assertEquals(10L, it.row(a).balance)
                assertEquals(10L, it.row(b).balance)
            }
        }
    }

    @Test
    fun onlyTheLastHiddenCycleCreatesProofWhenEachSettlementCommitsSeparately() = runTest {
        for (first in listOf("a", "b")) {
            withStore { store ->
                val ids = listOf("a", "b").associateWith { store.create(it) }
                val a = checkNotNull(ids[first])
                val b = ids.values.single { it != a }
                store.day(4)
                val visit = HomeJiveReturnSession()
                val hidden = store.snapshot()
                assertTrue(hidden.condition.hidden)
                assertNull(visit.accept(hidden))
                store.complete(a)
                store.complete(b)
                store.day(5)
                store.points.synchronize(store.cycleId(a), store.today)
                assertNull(store.db.jiveReturnDao().latest())
                store.points.synchronize(store.cycleId(b), store.today)
                val visible = store.snapshot()
                val proof = checkNotNull(visible.returnEvidence)
                assertFalse(visible.condition.hidden)
                assertEquals(b, proof.habitId)
                assertEquals(store.cycleId(b), proof.periodId.cycleId)
                assertEquals(proof, visit.accept(visible))
                assertNull(visit.accept(store.snapshot()))
                assertNull(HomeJiveReturnSession().accept(visible))
            }
        }
    }

    @Test
    fun finalDailyAndWeeklySuccessRestoreJiveWhilePublishingFinalizedCard() = runTest {
        val schedules = listOf(HabitSchedule.Daily, HabitSchedule.WeeklyTarget(3))
        for (schedule in schedules) {
            withStore { store ->
                val source = store.create("source", schedule)
                val other = store.create("other", start = monday.plusDays(64))
                val cycle = store.cycleId(source)
                val completionDays = if (schedule == HabitSchedule.Daily) {
                    listOf(59L)
                } else {
                    listOf(56L, 57L, 58L)
                }
                completionDays.forEach {
                    store.day(it)
                    store.complete(source)
                }
                store.day(59)
                assertTrue(store.snapshot().condition.hidden)
                store.day(60)
                val finished = store.snapshot()
                assertFalse(finished.condition.hidden)
                assertEquals(cycle, finished.returnEvidence?.periodId?.cycleId)
                assertEquals(source, finished.returnEvidence?.habitId)
                val card = finished.row(source)
                assertEquals(HabitCycleResultStatus.FINALIZED, card.resultStatus)
                assertEquals(60, card.state.progress.activeDays)
                assertEquals(if (schedule == HabitSchedule.Daily) 10L else 50L, card.finalBalance)
                assertEquals(0, card.remainingActiveDays)
                assertEquals(0L, finished.row(other).balance)

                val next = store.cycles.continueHabit(source, cycle, store.today, "next")
                val continued = store.snapshot()
                assertEquals(listOf(source, other), continued.habits.map { it.habitId })
                assertEquals(next.id, continued.resolveSelection(source)?.cycleId)
                assertEquals(0L, continued.row(source).balance)
                assertNull(continued.returnEvidence)
                val stale = runCatching {
                    store.history.setHabitCompletedWithSchedule(source, store.today, true, cycle)
                }
                assertTrue(stale.exceptionOrNull() is HabitOperationException.CompletionRejected)
            }
        }
    }

    @Test
    fun archiveOrCorrectionMayRestoreVisibilityWithoutProof() = runTest {
        withStore { store ->
            val corrected = store.create("corrected")
            val archived = store.create("archived")
            val archivedCycle = store.cycleId(archived)
            store.day(4)
            assertTrue(store.snapshot().condition.hidden)
            store.complete(corrected, monday.plusDays(3))
            val stillHidden = store.snapshot()
            assertTrue(stillHidden.condition.hidden)
            assertEquals(0, stillHidden.row(corrected).consecutiveFailures)
            assertEquals(4, stillHidden.row(archived).consecutiveFailures)
            assertNull(stillHidden.returnEvidence)
            store.cycles.archiveCycle(archived, archivedCycle)
            val visible = store.snapshot()
            assertFalse(visible.condition.hidden)
            assertNull(visible.returnEvidence)
            assertEquals(listOf(corrected), visible.habits.map { it.habitId })
        }
    }

    @Test
    fun failedProofStorageRollsBackPeriodLedgerAndVisibilityThenRetries() = runTest {
        withStore { store ->
            val id = store.create("recover")
            val cycle = store.cycleId(id)
            store.day(4)
            assertTrue(store.snapshot().condition.hidden)
            store.complete(id)
            store.day(5)
            val sql = store.db.openHelper.writableDatabase
            sql.execSQL(
                """
                CREATE TRIGGER reject_return BEFORE INSERT ON jive_returns
                BEGIN SELECT RAISE(ABORT, 'return rollback fixture'); END
                """.trimIndent()
            )
            val rejected = runCatching { store.snapshot() }
            assertTrue(rejected.exceptionOrNull() is SQLiteException)
            assertEquals(4, store.db.habitPeriodDao().periods(cycle).size)
            assertEquals(0L, store.db.cyclePointsDao().balance(cycle))
            assertNull(store.db.jiveReturnDao().latest())
            sql.execSQL("DROP TRIGGER reject_return")
            val retry = store.snapshot()
            assertEquals(cycle, retry.returnEvidence?.periodId?.cycleId)
            assertEquals(10L, retry.row(id).balance)
            assertEquals(retry.returnEvidence, store.snapshot().returnEvidence)
        }
    }

    @Test
    fun finalFailureStopsQualifyingWithoutCreatingReturn() = runTest {
        withStore { store ->
            val id = store.create("ends without success")
            store.day(59)
            assertTrue(store.snapshot().condition.hidden)
            store.day(60)
            val closed = store.snapshot()
            assertFalse(closed.condition.hidden)
            assertEquals(HabitCycleResultStatus.FINALIZED, closed.row(id).resultStatus)
            assertNull(closed.returnEvidence)
        }
    }

    @Test
    fun proofRemainsCommittedAcrossReopenButColdVisitDoesNotReplayIt() = runTest {
        val name = "home-return-reopen"
        context.deleteDatabase(name)
        try {
            val proof = withStore(name) { store ->
                val id = store.create("recover")
                store.day(4)
                assertTrue(store.snapshot().condition.hidden)
                store.complete(id)
                store.day(5)
                checkNotNull(store.snapshot().returnEvidence)
            }
            withStore(name) { store ->
                store.day(5)
                val reopened = store.snapshot()
                assertEquals(proof, reopened.returnEvidence)
                assertFalse(reopened.condition.hidden)
                assertNull(HomeJiveReturnSession().accept(reopened))
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun concurrentCreationOrderSurvivesReopenAndClockRollback() = runTest {
        val name = "home-creation-order"
        context.deleteDatabase(name)
        try {
            val established = withStore(name) { store ->
                val first = store.create("first", start = monday.plusDays(12))
                store.day(1)
                val inserted = listOf(
                    async { store.create("second") },
                    async { store.create("third", start = monday.plusDays(2)) }
                ).awaitAll()
                val ordered = store.snapshot().habits.map { it.habitId }
                assertEquals(first, ordered.first())
                assertEquals(inserted.toSet(), ordered.drop(1).toSet())
                ordered
            }
            withStore(name) { store ->
                store.day(0)
                val extra = store.create("fourth", start = monday.plusDays(13))
                assertEquals(established + extra, store.snapshot().habits.map { it.habitId })
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun grantAndFinalizedCycleShareSnapshotWhileSecondHabitRemainsBlocked() = runTest {
        withStore(multipleHabits = false) { store ->
            val id = store.create("first")
            store.day(59)
            val before = store.snapshot()
            assertEquals(59L, before.capacity.qualifyingDays)
            assertEquals(0, before.capacity.freeSlots)
            store.day(60)
            val after = store.snapshot()
            assertEquals(HabitCycleResultStatus.FINALIZED, after.row(id).resultStatus)
            assertEquals(60L, after.capacity.qualifyingDays)
            assertEquals(1, after.capacity.freeSlots)
            assertEquals(
                HabitCreationBlock.MULTIPLE_HABITS_UNAVAILABLE,
                after.capacity.creationBlock
            )
            assertTrue(
                runCatching { store.create("locked") }.exceptionOrNull() is
                    HabitOperationException.ActiveHabitLimitReached
            )
            val grant = after.capacity.pendingGrants.single()
            assertEquals(grant, store.snapshot().capacity.pendingGrants.single())
            store.capacity.acknowledgePresented(setOf(grant.id))
            assertTrue(store.home.observe().first().capacity.pendingGrants.isEmpty())
        }
    }

    @Test
    fun snapshotKeepsEveryLegacyHabitWhenFiveHabitsExceedGrantedCapacity() = runTest {
        withStore(multipleHabits = false) { store ->
            val first = store.create("first")
            val dao = store.db.habitDao()
            val original = checkNotNull(dao.getById(first))
            val historical = (1..4).map { "legacy-$it" }
            historical.forEach { id -> dao.insert(original.copy(id = id)) }

            val state = store.snapshot()
            assertEquals(listOf(first) + historical, state.habits.map { it.habitId })
            assertEquals(5, state.capacity.occupiedSlots)
            assertEquals(1, state.capacity.grantedSlots)
            assertEquals(0, state.capacity.freeSlots)
            assertEquals(HabitCreationBlock.OVER_CAPACITY, state.capacity.creationBlock)
            assertNull(state.resolveSelection(historical.last())?.cycleId)
            assertTrue(state.resolveSelection(historical.last())?.canStartFirstCycle == true)
        }
    }

    private fun HomeHabitSnapshot.row(id: String) =
        checkNotNull(habits.single { it.habitId == id }.currentCycle)

    private inline fun <T> withStore(
        name: String? = null,
        multipleHabits: Boolean = true,
        block: (Store) -> T
    ): T {
        val db = if (name == null) {
            Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
        } else {
            Room.databaseBuilder(context, JivanaDatabase::class.java, name).build()
        }
        try {
            return block(Store(db, multipleHabits))
        } finally {
            db.close()
        }
    }

    private inner class Store(val db: JivanaDatabase, multipleHabits: Boolean) {
        private val clock = FixtureClock(monday)
        private val pointsPolicy = CyclePointsPolicy()
        private val capacityPolicy = if (multipleHabits) {
            HabitCapacityPolicy(initialSlots = 5)
        } else {
            HabitCapacityPolicy()
        }
        private val availability = HabitCapacityAvailability(multipleHabits)
        private val cyclePolicy = HabitCyclePolicyDefaults.newCycle
        val history =
            RoomHabitHistoryRepository(db, JiveScoringConfig(), HabitCompletionEvents(), clock)
        private val habits = RoomHabitRepository(
            db,
            history,
            cyclePolicy,
            pointsPolicy,
            capacityPolicy,
            availability,
            clock
        )
        val cycles = RoomHabitCycleRepository(
            db,
            cyclePolicy,
            pointsPolicy,
            clock,
            capacityPolicy,
            availability
        )
        val points = RoomCyclePointsRepository(db, clock)
        val skips = RoomHabitSkipRepository(db, pointsPolicy, clock)
        val capacity = RoomHabitCapacityRepository(db, clock, capacityPolicy, availability)
        val home = RoomHomeHabitSnapshotRepository(
            db, clock, history, cycles, EnsureHabitSchedulesUseCase(habits, clock),
            JiveConditionScorer(), pointsPolicy, capacityPolicy, availability
        )
        val today: LocalDate get() = clock.date

        fun day(offset: Long) {
            clock.date = monday.plusDays(offset)
        }

        suspend fun create(
            name: String,
            schedule: HabitSchedule = HabitSchedule.Daily,
            start: LocalDate = today
        ) = CreateHabitUseCase(habits, clock).createWithSchedule(name, "", schedule, name, start).id

        suspend fun cycleId(habitId: String): String =
            checkNotNull(cycles.observeCycle(habitId).first()).id

        suspend fun complete(habitId: String, date: LocalDate = today) =
            history.setHabitCompletedWithSchedule(habitId, date, true, cycleId(habitId))

        suspend fun snapshot() = home.snapshot()
    }

    private class FixtureClock(@Volatile var date: LocalDate) : Clock() {
        override fun instant(): Instant = date.atStartOfDay(ZoneOffset.UTC).toInstant()
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = fixed(instant(), zone)
    }
}
