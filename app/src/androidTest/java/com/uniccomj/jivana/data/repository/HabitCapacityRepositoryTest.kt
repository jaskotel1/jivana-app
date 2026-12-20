package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitCyclePauseEntity
import com.uniccomj.jivana.data.mapper.toEntity
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.repository.HabitHistoryRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitCapacityRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val start = LocalDate.of(2026, 1, 5)
    private val defaultPolicy = HabitCapacityPolicy()
    private val cyclePolicy = HabitCyclePolicyDefaults.newCycle

    @Test
    fun dates59Through61AndLaterThresholdsGrantOnceWithoutBankingDaysAtMaximum() = runTest {
        withDatabase { db ->
            repeat(6) { index ->
                val begin = start.plusDays(index * 60L)
                seedCycle(db, "habit-$index", begin, begin.plusDays(59))
            }
            val before = capacity(db, start.plusDays(59)).refresh()
            assertEquals(59L, before.qualifyingDays)
            assertEquals(1, before.grantedSlots)
            val threshold = capacity(db, start.plusDays(60)).refresh()
            assertEquals(2, threshold.grantedSlots)
            assertEquals(start.plusDays(59), threshold.pendingGrants.single().qualifyingDate)
            val after = capacity(db, start.plusDays(61)).refresh()
            assertEquals(1, after.nextThreshold?.completedDays)
            assertEquals(threshold.pendingGrants, after.pendingGrants)

            val atMax = capacity(db, start.plusDays(300)).refresh()
            assertEquals(300L, atMax.qualifyingDays)
            assertEquals(5, atMax.grantedSlots)
            assertNull(atMax.nextThreshold)
            assertEquals(
                listOf(59L, 119L, 179L, 239L).map(start::plusDays),
                atMax.pendingGrants.map {
                    it.qualifyingDate
                }
            )
            val raised = defaultPolicy.copy(version = 2, maxSlots = 6)
            assertEquals(
                0,
                capacity(db, start.plusDays(300), raised).refresh().nextThreshold?.completedDays
            )
            assertEquals(5, capacity(db, start.plusDays(359), raised).refresh().grantedSlots)
            assertEquals(6, capacity(db, start.plusDays(360), raised).refresh().grantedSlots)
            val ack = capacity(db, start.plusDays(360), raised)
            val claims = ack.refresh().pendingGrants.map { it.id }.toSet()
            ack.acknowledgePresented(claims)
            ack.acknowledgePresented(claims)
            val rolledBack = capacity(db, start.plusDays(350), raised).refresh()
            assertEquals(360L, rolledBack.qualifyingDays)
            assertEquals(6, rolledBack.grantedSlots)
            assertTrue(rolledBack.pendingGrants.isEmpty())
        }
    }

    @Test
    fun previouslySavedPolicyHandlesCatchUpAndBlockedThresholdKeepsItsSnapshot() = runTest {
        withDatabase { db ->
            seedCycle(db, "habit", start, start.plusDays(20))
            val original = HabitCapacityPolicy(maxSlots = 4, daysPerThreshold = 2)
            capacity(db, start, original).refresh()
            val lower = HabitCapacityPolicy(version = 2, maxSlots = 2, daysPerThreshold = 5)
            val lowered = capacity(db, start.plusDays(3), lower).refresh()
            assertEquals(2, lowered.grantedSlots)
            assertNull(lowered.nextThreshold)
            assertEquals(listOf(start.plusDays(1)), lowered.pendingGrants.map { it.qualifyingDate })
            val raised =
                HabitCapacityPolicy(
                    version = 3,
                    maxSlots = 4,
                    daysPerThreshold = 1,
                    slotsPerGrant = 2
                )
            val reopened = capacity(db, start.plusDays(6), raised).refresh()
            assertEquals(6L, reopened.qualifyingDays)
            assertEquals(1, reopened.nextThreshold?.completedDays)
            assertEquals(original.version, reopened.nextThreshold?.policyVersion)
            val continued = capacity(db, start.plusDays(7), raised).refresh()
            assertEquals(3, continued.grantedSlots)
            assertEquals(1, continued.pendingGrants.last().addedSlots)
            assertEquals(raised.version, continued.nextThreshold?.policyVersion)
            val capped = capacity(db, start.plusDays(8), raised).refresh()
            assertEquals(4, capped.grantedSlots)
            assertEquals(1, capped.pendingGrants.last().addedSlots)
        }
    }

    @Test
    fun overlappingCalendarsAndAllPausedDaysAreCountedOnceAndClosedDatesCannotChange() = runTest {
        withDatabase { db ->
            val first = seedCycle(db, "first", start)
            val second = seedCycle(db, "second", start.plusDays(1))
            val skipDate = start.plusDays(1)
            RoomHabitSkipRepository(db, clock = clockOn(skipDate)).setSkip(
                HabitSkip(HabitPeriodId(first, start), 1),
                enabled = true,
                requestId = "skip",
                onDate = skipDate
            )
            db.habitCycleDao().insertPause(
                HabitCyclePauseEntity(
                    first,
                    start.plusDays(2).toEpochDay(),
                    start.plusDays(5).toEpochDay()
                )
            )
            db.habitCycleDao().insertPause(
                HabitCyclePauseEntity(second, start.plusDays(3).toEpochDay(), null)
            )
            val today = start.plusDays(6)
            val clock = clockOn(today)
            val store = capacity(db, today)
            val saved = store.refresh()
            assertEquals(4L, saved.qualifyingDays) // 0, 1, 2 and 5
            val cycles = RoomHabitCycleRepository(db, cyclePolicy, clock = clock)
            val resume = runCatching {
                cycles.resume("second", start.plusDays(3), start.plusDays(4), second)
            }.exceptionOrNull() as? HabitOperationException.PauseChangeRejected
            assertEquals(HabitPauseRejection.DATE_CONFLICT, resume?.reason)
            cycles.resume("second", start.plusDays(3), today, second)
            cycles.resume("second", start.plusDays(3), today, second)
            val history = history(db, clock)
            history.setHabitCompletedWithSchedule("first", start.plusDays(1), true, first)
            history.setHabitCompletedWithSchedule("first", start.plusDays(1), false, first)
            assertEquals(saved.qualifyingDays, store.refresh().qualifyingDays)
            assertEquals(5L, capacity(db, today.plusDays(1)).refresh().qualifyingDays)
        }
    }

    @Test
    fun creationGateAndConcurrentLastSlotRespectRetryAfterArchival() = runTest {
        withDatabase { db ->
            seedCycle(db, "archive", start, start.plusDays(1))
            val today = start.plusDays(2)
            val clock = clockOn(today)
            val policy = HabitCapacityPolicy(daysPerThreshold = 2)
            val history = history(db, clock)
            val blocked =
                RoomHabitRepository(
                    db,
                    history,
                    cyclePolicy,
                    capacityPolicy = policy,
                    clock = clock
                )
            val first = create(blocked, today, "first")
            assertTrue(
                runCatching { create(blocked, today, "blocked") }.exceptionOrNull()
                    is HabitOperationException.ActiveHabitLimitReached
            )
            assertEquals(2, capacity(db, today, policy).refresh().grantedSlots)
            val enabled = RoomHabitRepository(
                db,
                history,
                cyclePolicy,
                capacityPolicy = policy,
                availability = HabitCapacityAvailability(true),
                clock = clock
            )
            val results = listOf("a", "b").map { token ->
                async { token to runCatching { create(enabled, today, token) } }
            }.awaitAll()
            val success = results.single { it.second.isSuccess }
            assertEquals(2, db.habitDao().countActive())
            assertEquals(
                1,
                results.count {
                    it.second.exceptionOrNull() is HabitOperationException.ActiveHabitLimitReached
                }
            )
            enabled.archive(first.id, today.atStartOfDay(ZoneOffset.UTC))
            assertEquals(first.id, create(enabled, today.plusDays(1), "first").id)
            assertEquals(
                success.second.getOrThrow().id,
                create(enabled, today.plusDays(1), success.first).id
            )
            assertEquals(1, db.habitDao().countActive())
            assertFalse(capacity(db, today, policy).refresh().canCreate)
        }
    }

    @Test
    fun failedCreationRollsBackCapacityCatchUpAndTheSameTokenCanRetry() = runTest {
        withDatabase { db ->
            seedCycle(db, "archived", start, start.plusDays(1))
            val policy = HabitCapacityPolicy(daysPerThreshold = 2)
            assertEquals(1, capacity(db, start.plusDays(1), policy).refresh().grantedSlots)
            val today = start.plusDays(2)
            val clock = clockOn(today)
            val history = history(db, clock)
            val failing = object : HabitHistoryRepository by history {
                override suspend fun scheduleHabit(habitId: String, dates: Set<LocalDate>) {
                    history.scheduleHabit(habitId, dates)
                    throw IOException("Initial plan write failed")
                }
            }
            val repo =
                RoomHabitRepository(
                    db,
                    failing,
                    cyclePolicy,
                    capacityPolicy = policy,
                    clock = clock
                )
            assertTrue(
                runCatching {
                    create(repo, today, "retry")
                }.exceptionOrNull() is IOException
            )
            val afterFailure = capacity(db, start.plusDays(1), policy).refresh()
            assertEquals(1L, afterFailure.qualifyingDays)
            assertEquals(1, afterFailure.grantedSlots)
            assertEquals(0, afterFailure.occupiedSlots)
            assertTrue(afterFailure.pendingGrants.isEmpty())

            val working =
                RoomHabitRepository(
                    db,
                    history,
                    cyclePolicy,
                    capacityPolicy = policy,
                    clock = clock
                )
            val results = List(2) { async { create(working, today, "retry").id } }.awaitAll()
            assertEquals(1, results.toSet().size)
            val afterRetry = capacity(db, today, policy).refresh()
            assertEquals(2L, afterRetry.qualifyingDays)
            assertEquals(2, afterRetry.grantedSlots)
            assertEquals(1, afterRetry.occupiedSlots)
            assertEquals(start.plusDays(1), afterRetry.pendingGrants.single().qualifyingDate)
        }
    }

    @Test
    fun rollbackRejectsNewStartsAndPausesEvenWithoutScheduleOrSettlementObservations() = runTest {
        withDatabase { db ->
            val cycle = seedCycle(db, "habit", start)
            val policy = HabitCapacityPolicy(initialSlots = 2)
            val today = start.plusDays(3)
            val yesterday = today.minusDays(1)
            val saved = capacity(db, today, policy).refresh()
            val clock = clockOn(yesterday)
            val repo = RoomHabitRepository(
                db,
                history(db, clock),
                cyclePolicy,
                capacityPolicy = policy,
                availability = HabitCapacityAvailability(true),
                clock = clock
            )
            assertTrue(
                runCatching { create(repo, yesterday, "new") }.exceptionOrNull()
                    is HabitOperationException.ClosedProfileDate
            )
            val cycles = RoomHabitCycleRepository(db, cyclePolicy, clock = clock)
            val pause = runCatching {
                cycles.pause("habit", yesterday, cycle)
            }.exceptionOrNull() as? HabitOperationException.PauseChangeRejected
            assertEquals(HabitPauseRejection.DATE_CONFLICT, pause?.reason)
            assertEquals(saved, capacity(db, yesterday, policy).refresh())
            cycles.pause("habit", today, cycle)
            capacity(db, today.plusDays(1), policy).refresh()
            cycles.pause("habit", today, cycle)
        }
    }

    @Test
    fun individualArchiveRejectsRollbackAndKeepsCommittedRetryIdempotent() = runTest {
        assertSingleArchiveRespectsProfileWindow(scoped = false)
    }

    @Test
    fun cycleArchiveRejectsRollbackAndKeepsCommittedRetryIdempotent() = runTest {
        assertSingleArchiveRespectsProfileWindow(scoped = true)
    }

    private suspend fun assertSingleArchiveRespectsProfileWindow(scoped: Boolean) {
        withDatabase { db ->
            val cycleId = seedCycle(db, "habit", start)
            val today = start.plusDays(3)
            val closedPlan = today.minusDays(1)
            val rollback = closedPlan.minusDays(1)
            val policy = HabitCapacityPolicy(daysPerThreshold = 2)
            val history = history(db, clockOn(today))
            history.scheduleHabit("habit", setOf(start, closedPlan))
            history.setHabitCompletedWithSchedule("habit", start, true, cycleId)
            val habits = RoomHabitRepository(db, history, cyclePolicy, capacityPolicy = policy)
            val savedCycle = db.habitCycleDao().getById(cycleId)
            val saved = capacity(db, today, policy).refresh()
            assertEquals(2, saved.grantedSlots)
            assertEquals(1, saved.pendingGrants.size)

            suspend fun archive(date: LocalDate) {
                if (scoped) {
                    RoomHabitCycleRepository(
                        db,
                        cyclePolicy,
                        clock = clockOn(date),
                        capacityPolicy = policy
                    ).archiveCycle("habit", cycleId)
                } else {
                    habits.archive("habit", date.atStartOfDay(ZoneOffset.UTC))
                }
            }

            for (closedDate in listOf(rollback, closedPlan)) {
                assertTrue(
                    "Cycle-scoped: $scoped, closed date: $closedDate",
                    runCatching { archive(closedDate) }.exceptionOrNull()
                        is HabitOperationException.ClosedProfileDate
                )
            }
            assertNull(habits.getById("habit")?.archivedAt)
            assertEquals(savedCycle, db.habitCycleDao().getById(cycleId))
            val calendar = db.habitHistoryDao()
            assertTrue(calendar.hasCyclePlan(cycleId, closedPlan.toEpochDay()))
            assertEquals(listOf(start.toEpochDay()), calendar.cycleCompletedDays(cycleId))
            assertEquals(saved, capacity(db, rollback, policy).refresh())

            archive(today)
            archive(rollback)
            assertEquals(clockOn(today).instant(), habits.getById("habit")?.archivedAt)
            assertEquals(
                today.toEpochDay(),
                db.habitCycleDao().getById(cycleId)?.cycle?.archivedEpochDay
            )
            assertEquals(
                saved.pendingGrants,
                capacity(db, today, policy).refresh().pendingGrants
            )
        }
    }

    @Test
    fun legacyConflictResolutionRejectsRollbackForTheWholeSelection() = runTest {
        withDatabase { db ->
            seedCycle(db, "keep", start)
            val cycleId = seedCycle(db, "remove", start)
            val legacy = Habit("legacy", "Legacy", null, HabitSchedule.Daily, start)
            db.habitDao().insert(legacy.toEntity(start))
            val ids = setOf("keep", "remove", legacy.id)
            val today = start.plusDays(3)
            val closedPlan = today.minusDays(1)
            val rollback = closedPlan.minusDays(1)
            val policy = HabitCapacityPolicy(daysPerThreshold = 2)
            val history = history(db, clockOn(today))
            history.scheduleHabit("remove", setOf(closedPlan))
            history.scheduleHabit(legacy.id, setOf(closedPlan))
            val habits = RoomHabitRepository(db, history, cyclePolicy, capacityPolicy = policy)
            val saved = capacity(db, today, policy).refresh()
            val savedCycle = db.habitCycleDao().getById(cycleId)
            val archiveAt = rollback.atStartOfDay(ZoneOffset.UTC)
            assertTrue(
                runCatching {
                    habits.resolveActiveHabitConflict("keep", ids, archiveAt)
                }.exceptionOrNull() is HabitOperationException.ClosedProfileDate
            )
            assertEquals(ids, db.habitDao().getActiveIds().toSet())
            assertEquals(savedCycle, db.habitCycleDao().getById(cycleId))
            assertTrue(db.habitHistoryDao().hasCyclePlan(cycleId, closedPlan.toEpochDay()))
            assertTrue(db.habitHistoryDao().hasPlannedDate(legacy.id, closedPlan.toEpochDay()))
            assertEquals(saved, capacity(db, rollback, policy).refresh())

            habits.resolveActiveHabitConflict("keep", ids, today.atStartOfDay(ZoneOffset.UTC))
            assertTrue(
                runCatching {
                    habits.resolveActiveHabitConflict("keep", ids, archiveAt)
                }.exceptionOrNull() is HabitOperationException.ActiveHabitsChanged
            )
            assertEquals(listOf("keep"), db.habitDao().getActiveIds())
            assertEquals(clockOn(today).instant(), habits.getById(legacy.id)?.archivedAt)
            assertEquals(clockOn(today).instant(), habits.getById("remove")?.archivedAt)
            assertEquals(saved.pendingGrants, capacity(db, today, policy).refresh().pendingGrants)
        }
    }

    @Test
    fun changingTimeZoneKeepsClosedDateKeysAndDeduplication() = runTest {
        withDatabase { db ->
            seedCycle(db, "habit", start)
            val instant = start.plusDays(3).atStartOfDay(ZoneOffset.UTC).toInstant()
            val west = Clock.fixed(instant, ZoneOffset.ofHours(-5))
            val east = Clock.fixed(instant, ZoneOffset.ofHours(2))
            val availability = HabitCapacityAvailability()
            val before = RoomHabitCapacityRepository(db, west, defaultPolicy, availability)
            val after = RoomHabitCapacityRepository(db, east, defaultPolicy, availability)
            assertEquals(2L, before.refresh().qualifyingDays)
            assertEquals(3L, after.refresh().qualifyingDays)
            assertEquals(3L, before.refresh().qualifyingDays)
        }
    }

    private suspend fun seedCycle(
        db: JivanaDatabase,
        id: String,
        date: LocalDate,
        archived: LocalDate? = null
    ): String {
        val active = Habit(id, id, null, HabitSchedule.Daily, date).toEntity(date)
        db.habitDao().insert(active)
        val cycle = db.habitCycleDao().insertCycle(active, date, cyclePolicy)
        if (archived != null) {
            db.habitCycleDao().archive(cycle.id, archived.toEpochDay())
            db.habitDao().archive(id, clockOn(archived).millis())
        }
        return cycle.id
    }

    private fun capacity(
        db: JivanaDatabase,
        date: LocalDate,
        policy: HabitCapacityPolicy = defaultPolicy
    ) = RoomHabitCapacityRepository(db, clockOn(date), policy, HabitCapacityAvailability())

    private fun clockOn(date: LocalDate): Clock =
        Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    private fun history(db: JivanaDatabase, clock: Clock) =
        RoomHabitHistoryRepository(db, JiveScoringConfig(), HabitCompletionEvents(), clock)

    private suspend fun create(repo: RoomHabitRepository, today: LocalDate, token: String) =
        CreateHabitUseCase(
            repo,
            clockOn(today)
        ).createWithSchedule("Read", "", HabitSchedule.Daily, token)

    private inline fun withDatabase(block: (JivanaDatabase) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
        try {
            block(db)
        } finally {
            db.close()
        }
    }
}
