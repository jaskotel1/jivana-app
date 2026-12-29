package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.ProgressSelection
import com.uniccomj.jivana.domain.repository.CycleContinuationException
import com.uniccomj.jivana.domain.repository.CycleContinuationRejection
import com.uniccomj.jivana.domain.repository.CyclePointsException
import com.uniccomj.jivana.domain.repository.CyclePointsRejection
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleContinuationRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)
    private val lastDay = monday.plusDays(59)
    private val existingPolicy = HabitCyclePolicySnapshot(3, 2)
    private val nextPolicy = HabitCyclePolicySnapshot(2, 1)

    @Test
    fun successiveCyclesSettleSeparatePeriodsInTheSameWeekAndFreezeHistory() = runTest {
        val name = "cycle-continuation-${UUID.randomUUID()}"
        try {
            val saved = Room.databaseBuilder(
                context,
                JivanaDatabase::class.java,
                name
            ).build().useDatabase { db ->
                val old = store(db, lastDay)
                val habit = old.create(HabitSchedule.WeeklyTarget(3))
                val first = checkNotNull(old.cycles.observeCycle(habit).first())
                old.history.setHabitCompletedWithSchedule(
                    habit,
                    lastDay.minusDays(1),
                    true,
                    first.id
                )
                old.history.setHabitCompletedWithSchedule(habit, lastDay, true, first.id)
                assertNull(old.cycles.readCycleResult(first.id)?.summary)
                old.points.reset(first.id, "old-reset", lastDay)

                val friday = lastDay.plusDays(1)
                val next = store(db, friday, nextPolicy)
                val frozen = checkNotNull(next.cycles.readCycleResult(first.id)?.summary)
                assertEquals(2, frozen.completionDates.size)
                assertEquals(lastDay, frozen.periods.last().endDate)
                assertEquals(2, frozen.periods.last().effectiveTarget)
                assertEquals(50L, frozen.finalBalance)
                next.cycles.saveEaseRating(habit, first.id, CycleEaseRating.MANAGEABLE)
                val second = List(6) { index ->
                    async { next.cycles.continueHabit(habit, first.id, friday, "request-$index") }
                }.awaitAll().distinct().single()
                assertNotEquals(first.id, second.id)
                assertEquals(first.habitId, second.habitId)
                assertEquals(nextPolicy, second.policy)
                assertEquals(0L, next.points.observe(second.id, friday).first().balance)
                assertFalse(checkNotNull(next.cycles.readCycleResult(first.id)).canContinue)
                assertTrue(
                    runCatching {
                        next.history.setHabitCompletedWithSchedule(habit, lastDay, false, first.id)
                    }.exceptionOrNull() is HabitOperationException.CompletionRejected
                )
                next.points.reset(first.id, "old-reset", friday) // committed retry
                assertEquals(
                    CyclePointsRejection.FINALIZED_CYCLE,
                    (
                        runCatching { next.points.reset(first.id, "new-reset", friday) }
                            .exceptionOrNull() as? CyclePointsException
                        )?.reason
                )
                next.history.setHabitCompletedWithSchedule(habit, friday, true, second.id)
                val endOfWeek = store(db, friday.plusDays(2))
                endOfWeek.history.setHabitCompletedWithSchedule(
                    habit,
                    friday.plusDays(1),
                    true,
                    second.id
                )
                val later = store(db, friday.plusDays(3))
                val observation = db.habitPeriodDao().observedThrough(second.id)
                assertEquals(frozen, later.cycles.readCycleResult(first.id)?.summary)
                assertEquals(observation, db.habitPeriodDao().observedThrough(second.id))
                assertFalse(
                    db.habitPeriodDao().periods(second.id).any {
                        it.startEpochDay == frozen.periods.last().id.startDate.toEpochDay()
                    }
                )
                assertEquals(
                    50L,
                    later.points.observe(second.id, friday.plusDays(3)).first().balance
                )
                val newPeriod = db.habitPeriodDao().periods(second.id).single()
                assertEquals(
                    frozen.periods.last().id.startDate.toEpochDay(),
                    newPeriod.startEpochDay
                )
                assertEquals(3, newPeriod.activeDays)
                assertEquals(2, newPeriod.effectiveTarget)
                val readAt = friday.plusDays(3).atStartOfDay(ZoneOffset.UTC).toInstant()
                val progress = RoomHabitProgressRepository(
                    db,
                    BusinessTime(Clock.fixed(readAt, ZoneOffset.UTC)),
                    CyclePointsPolicy(),
                    HabitCapacityPolicy(),
                    HabitCapacityAvailability(true)
                )
                val historical = checkNotNull(
                    progress.observe(ProgressSelection(habit, first.id), null).first().selected
                )
                val current = checkNotNull(
                    progress.observe(ProgressSelection(habit, second.id), null).first().selected
                )
                assertEquals(frozen.completionDates.toSet(), historical.completedDates)
                assertEquals(frozen.periods, historical.periods)
                assertEquals(frozen.finalBalance, historical.balance)
                assertEquals(2, current.entry.number)
                assertEquals(setOf(friday, friday.plusDays(1)), current.completedDates)
                assertTrue(current.points.all { it.cycleId == second.id })
                assertEquals(first.id, historical.periods.last().id.cycleId)
                first.id to frozen
            }
            openDatabase(name).useDatabase { db ->
                val rolledBack = store(db, monday)
                val restored = checkNotNull(rolledBack.cycles.readCycleResult(saved.first))
                assertEquals(HabitCycleResultStatus.FINALIZED, restored.status)
                assertEquals(saved.second, restored.summary)
                assertEquals(CycleEaseRating.MANAGEABLE, restored.easeRating)
                assertEquals(
                    saved.first,
                    rolledBack.cycles.observeCompletedCycles().first().single().cycleId
                )
                assertTrue(
                    runCatching {
                        rolledBack.history.setHabitCompletedWithSchedule(
                            restored.cycle.habitId,
                            monday,
                            true,
                            restored.cycle.id
                        )
                    }.exceptionOrNull() is HabitOperationException.CompletionRejected
                )
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun dailyIncludesCoveredDaysAndFreezesRatingAndResultWhenArchived() = runTest {
        openDatabase().useDatabase { db ->
            val habit = store(db, monday).create(HabitSchedule.Daily)
            val first = checkNotNull(store(db, monday).cycles.observeCycle(habit).first())
            repeat(42) { index ->
                val date = monday.plusDays(index.toLong())
                store(db, date).history.setHabitCompletedWithSchedule(habit, date, true, first.id)
            }
            repeat(2) { index ->
                val date = monday.plusDays(42 + index.toLong())
                store(db, date).skip(habit, "daily-skip-$index")
            }
            val cycles = store(db, lastDay.plusDays(1)).cycles
            val before = checkNotNull(cycles.readCycleResult(first.id)?.summary)
            assertEquals(42, before.completionDates.size)
            assertEquals(42, before.fullSuccesses)
            assertEquals(60, before.assessablePeriods)
            assertEquals(0.7, checkNotNull(before.successRate), 0.0001)
            assertEquals(2, before.coveredBySkip)
            assertEquals(16, before.failedPeriods)
            assertEquals(16, before.consecutiveFailures)
            assertEquals(16, before.longestFailureSeries)
            assertEquals(42, before.longestSuccessSeries)
            assertEquals(0L, before.finalBalance)
            cycles.saveEaseRating(habit, first.id, CycleEaseRating.DIFFICULT)
            cycles.saveEaseRating(habit, first.id, CycleEaseRating.EASY)
            cycles.archiveCompletedCycle(habit, first.id)
            cycles.archiveCompletedCycle(habit, first.id)
            val after = checkNotNull(cycles.readCycleResult(first.id))
            assertFalse(after.canContinue)
            assertEquals(CycleEaseRating.DIFFICULT, after.easeRating)
            assertEquals(before, after.summary)
        }
    }

    @Test
    fun weeklyWaitsForSixtiethActiveDayAndUsesConditionalPartialWeekAfterPause() = runTest {
        openDatabase().useDatabase { db ->
            val initial = store(db, monday)
            val habit = initial.create(HabitSchedule.WeeklyTarget(3))
            val first = checkNotNull(initial.cycles.observeCycle(habit).first())
            val pause = monday.plusWeeks(1)
            store(db, pause).cycles.pause(habit, pause, first.id)
            val resume = pause.plusWeeks(1)
            store(db, resume).cycles.resume(habit, pause, resume, first.id)
            assertNull(store(db, lastDay.plusDays(1)).cycles.readCycleResult(first.id)?.summary)
            val shiftedEnd = lastDay.plusWeeks(1)
            val finalDay = store(db, shiftedEnd)
            finalDay.history.setHabitCompletedWithSchedule(habit, shiftedEnd, true, first.id)
            finalDay.skip(habit, "conditional-final-week")
            assertNull(finalDay.cycles.readCycleResult(first.id)?.summary)
            val summary = checkNotNull(
                store(db, shiftedEnd.plusDays(1)).cycles.readCycleResult(first.id)?.summary
            )
            val finalWeek = summary.periods.last()
            assertEquals(4, finalWeek.activeDays)
            assertEquals(2, finalWeek.effectiveTarget)
            assertEquals(HabitPeriodOutcome.CONDITIONAL_SUCCESS, finalWeek.outcome)
            assertEquals(1, summary.completionDates.size)
            assertEquals(9, summary.assessablePeriods)
            assertEquals(1, summary.conditionalSuccesses)
            assertEquals(0, summary.fullSuccesses)
            assertEquals(0L, summary.lastPeriodPoints)
            assertEquals(7L, summary.pausedDays)
        }
    }

    @Test
    fun futureContinuationKeepsItsDateAcrossRetriesAndRejectsAnExpiredStart() = runTest {
        openDatabase().useDatabase { db ->
            val today = lastDay.plusDays(1)
            val store = store(db, today)
            val habit = store.create(HabitSchedule.Daily)
            val source = checkNotNull(store.cycles.observeCycle(habit).first())
            assertEquals(
                HabitCycleResultStatus.FINALIZED,
                store.cycles.readCycleResult(source.id)?.status
            )
            val error = runCatching {
                store.cycles.continueHabit(habit, source.id, lastDay, "too-early")
            }.exceptionOrNull()
            assertEquals(
                CycleContinuationRejection.START_DATE,
                (error as? CycleContinuationException)?.reason
            )
            val future = today.plusDays(7)
            val saved = store.cycles.continueHabit(habit, source.id, future, "future")
            assertEquals(HabitCycleStatus.SCHEDULED, saved.progressOn(today).status)
            assertEquals(
                saved,
                store(
                    db,
                    today.plusDays(1)
                ).cycles.continueHabit(habit, source.id, future, "future")
            )
            assertTrue(db.habitHistoryDao().cycleCompletedDays(saved.id).isEmpty())
        }
    }

    @Test
    fun creatingAnotherHabitDoesNotResolveOrConsumeTheSourceCycle() = runTest {
        for (addFirst in listOf(true, false)) {
            openDatabase().useDatabase { db ->
                val sourceHabit = store(db, monday).create(HabitSchedule.Daily)
                val today = lastDay.plusDays(1)
                val current = store(db, today)
                val source = checkNotNull(current.cycles.observeCycle(sourceHabit).first())
                val frozen = checkNotNull(current.cycles.readCycleResult(source.id)?.summary)
                if (addFirst) current.createToday("Additional habit")
                assertTrue(checkNotNull(current.cycles.readCycleResult(source.id)).canContinue)
                val next = current.cycles.continueHabit(sourceHabit, source.id, today, "continue")
                if (!addFirst) current.createToday("Additional habit")
                assertEquals(sourceHabit, next.habitId)
                assertNotEquals(source.id, next.id)
                assertEquals(0L, current.points.observe(next.id, today).first().balance)
                assertEquals(frozen, current.cycles.readCycleResult(source.id)?.summary)
                assertTrue(
                    runCatching { current.cycles.archiveCompletedCycle(sourceHabit, source.id) }
                        .exceptionOrNull() is HabitOperationException.ActiveHabitsChanged
                )
            }
        }
    }

    @Test
    fun daySixtyArchiveCanOnlyFinalizeAfterClosureAndEarlierArchiveNeverCompletes() = runTest {
        openDatabase().useDatabase { db ->
            val early = store(db, lastDay.minusDays(1))
            val first = early.create(HabitSchedule.Daily)
            val interrupted = checkNotNull(early.cycles.observeCycle(first).first())
            early.cycles.archiveCycle(first, interrupted.id)
            val later = store(db, lastDay.plusDays(1))
            assertEquals(
                HabitCycleResultStatus.INTERRUPTED,
                later.cycles.readCycleResult(interrupted.id)?.status
            )
        }
        openDatabase().useDatabase { db ->
            val daySixty = store(db, lastDay)
            val second = daySixty.create(HabitSchedule.Daily)
            val archived = checkNotNull(daySixty.cycles.observeCycle(second).first())
            daySixty.cycles.archiveCycle(second, archived.id)
            assertNull(daySixty.cycles.readCycleResult(archived.id)?.summary)
            val later = store(db, lastDay.plusDays(1))
            val result = checkNotNull(later.cycles.readCycleResult(archived.id))
            assertEquals(HabitCycleResultStatus.FINALIZED, result.status)
            assertEquals(lastDay, result.summary?.lastActiveDate)
            assertFalse(result.canContinue)
            assertFalse(result.canArchive)
            assertTrue(
                runCatching {
                    later.cycles.continueHabit(second, archived.id, lastDay.plusDays(1), "archived")
                }.exceptionOrNull() is CycleContinuationException
            )
        }
    }

    @Test
    fun failureWritingContinuationReceiptRollsBackSuccessorAndKeepsSourceAvailable() = runTest {
        openDatabase().useDatabase { db ->
            val today = lastDay.plusDays(1)
            val store = store(db, today)
            val habit = store.create(HabitSchedule.Daily)
            val first = checkNotNull(store.cycles.observeCycle(habit).first())
            assertTrue(checkNotNull(store.cycles.readCycleResult(first.id)).canContinue)
            val sqlite = db.openHelper.writableDatabase
            sqlite.execSQL(
                """
                CREATE TRIGGER reject_continuation BEFORE INSERT ON cycle_continuation_requests
                BEGIN SELECT RAISE(ABORT, 'fixture failure'); END
                """.trimIndent()
            )
            assertTrue(
                runCatching {
                    store.cycles.continueHabit(habit, first.id, today, "retry")
                }.isFailure
            )
            assertEquals(listOf(first.id), store.cycles.observeHistory(habit).first().map { it.id })
            assertTrue(checkNotNull(store.cycles.readCycleResult(first.id)).canContinue)
            sqlite.execSQL("DROP TRIGGER reject_continuation")
            val saved = store.cycles.continueHabit(habit, first.id, today, "retry")
            assertEquals(saved, store.cycles.continueHabit(habit, first.id, today, "retry"))
        }
    }

    private fun openDatabase(name: String? = null): JivanaDatabase = if (name == null) {
        Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
    } else {
        Room.databaseBuilder(context, JivanaDatabase::class.java, name).build()
    }

    private inline fun <T> JivanaDatabase.useDatabase(block: (JivanaDatabase) -> T): T = try {
        block(this)
    } finally {
        close()
    }

    private fun store(
        db: JivanaDatabase,
        date: LocalDate,
        policy: HabitCyclePolicySnapshot = existingPolicy
    ) = Store(
        db,
        Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC),
        policy
    )

    private inner class Store(
        db: JivanaDatabase,
        val clock: Clock,
        policy: HabitCyclePolicySnapshot
    ) {
        val history =
            RoomHabitHistoryRepository(db, JiveScoringConfig(), HabitCompletionEvents(), clock)
        val cycles = RoomHabitCycleRepository(db, policy, clock = clock)
        val points = RoomCyclePointsRepository(db, clock)
        private val skips = RoomHabitSkipRepository(db, clock = clock)
        private val habits = RoomHabitRepository(
            db,
            history,
            policy,
            availability = HabitCapacityAvailability(true)
        )

        suspend fun create(schedule: HabitSchedule): String = CreateHabitUseCase(
            habits,
            clock.forFixtureStart(monday)
        ).createWithSchedule("Habit", "", schedule, startDate = monday).id

        suspend fun createToday(name: String): String =
            CreateHabitUseCase(habits, clock).createWithSchedule(name, "", HabitSchedule.Daily).id

        suspend fun skip(habit: String, requestId: String) {
            val date = LocalDate.now(clock)
            val skip = checkNotNull(skips.observe(habit, date).first()?.nextSkip)
            skips.setSkip(skip, true, requestId, date)
        }
    }
}
