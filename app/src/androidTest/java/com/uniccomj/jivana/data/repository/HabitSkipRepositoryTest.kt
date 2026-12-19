package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.repository.HabitSkipException
import com.uniccomj.jivana.domain.repository.HabitSkipRejection
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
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
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HabitSkipRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)

    @Test
    fun threeUnitsShareOneCycleLimitAndUndoFreesItWithoutRevivingAnOldRequest() = runTest {
        withDatabase { db ->
            val store = Store(db, monday.plusWeeks(1))
            val habit = store.create(HabitSchedule.WeeklyTarget(3))
            val id = store.state(habit.id).cycleId
            val units = (1..3).map { HabitSkip(HabitPeriodId(id, monday), it) }
            units.forEachIndexed { index, skip ->
                store.set(skip, true, "use-$index")
                assertEquals(2 - index, store.state(habit.id).remaining)
            }
            val nextWeek = HabitSkip(HabitPeriodId(id, monday.plusWeeks(1)), 1)
            assertRejected(HabitSkipRejection.LIMIT_REACHED) { store.set(nextWeek, true) }
            store.set(units.first(), false, "undo")
            store.set(units.first(), true, "use-0")
            assertEquals(1, store.state(habit.id).remaining)
            assertEquals(4, store.state(habit.id).history.size)
            store.set(nextWeek, true)
            assertEquals(0, store.state(habit.id).remaining)
            assertEquals(5, store.state(habit.id).history.size)
        }
    }

    @Test
    fun concurrentLastSlotRequestsCommitOnlyOneSkip() = runTest {
        withDatabase { db ->
            val store = Store(db, monday.plusWeeks(2))
            val habit = store.create(HabitSchedule.WeeklyTarget(3))
            val id = store.state(habit.id).cycleId
            for (unit in 1..2) store.set(HabitSkip(HabitPeriodId(id, monday), unit), true)
            val attempts = listOf(monday.plusWeeks(1), monday.plusWeeks(2)).map { date ->
                async { runCatching { store.set(HabitSkip(HabitPeriodId(id, date), 1), true) } }
            }.awaitAll()
            assertEquals(1, attempts.count { it.isSuccess })
            assertEquals(
                1,
                attempts.count {
                    (it.exceptionOrNull() as? HabitSkipException)?.reason ==
                        HabitSkipRejection.LIMIT_REACHED
                }
            )
            assertEquals(3, store.state(habit.id).activeSkips.size)
        }
    }

    @Test
    fun weeklyCorrectionsKeepPeriodIdentityAndAdvanceOnlyTheExplicitRevision() = runTest {
        withDatabase { db ->
            val store = Store(db, monday.plusWeeks(1))
            val habit = store.create(HabitSchedule.WeeklyTarget(3))
            store.complete(habit.id, monday, true)
            store.complete(habit.id, monday.plusDays(2), true)
            val before = store.state(habit.id).periods.first()
            assertEquals(HabitPeriodOutcome.FAILURE, before.outcome)
            val skip = HabitSkip(before.id, 1)
            store.set(skip, true, "skip")
            val conditional = store.state(habit.id).periods.first()
            assertEquals(HabitPeriodOutcome.CONDITIONAL_SUCCESS, conditional.outcome)
            store.complete(habit.id, monday.plusDays(3), true)
            val full = store.state(habit.id).periods.first()
            assertEquals(HabitPeriodOutcome.FULL_SUCCESS, full.outcome)
            assertEquals(2, store.state(habit.id).remaining)
            store.set(skip, false)
            assertEquals(
                HabitPeriodOutcome.FULL_SUCCESS,
                store.state(habit.id).periods.first().outcome
            )
            store.complete(habit.id, monday.plusDays(3), false)
            val corrected = store.state(habit.id).periods.first()
            assertEquals(HabitPeriodOutcome.FAILURE, corrected.outcome)
            assertEquals(before.id, corrected.id)
            assertEquals(before.settledOn, corrected.settledOn)
            assertEquals(before.revision + 4, corrected.revision)
        }
    }

    @Test
    fun dailySkipCreatesNoCompletionOrReactionAndLegacyDaysStillRequireAPlannedDay() = runTest {
        for (schedule in listOf(
            HabitSchedule.Daily,
            HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        )) {
            withDatabase { db ->
                val store = Store(db, monday.plusDays(2))
                var reactions = 0
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    store.events.completions.collect { reactions++ }
                }
                val habit = store.create(schedule)
                store.ensure()
                val initial = store.state(habit.id)
                val skip = HabitSkip(HabitPeriodId(initial.cycleId, monday), 1)
                val end = store.cycles.observeCycle(habit.id).first()?.calendar?.endDate
                store.set(skip, true)
                val period = store.state(habit.id).periods.first()
                assertEquals(HabitPeriodOutcome.CONDITIONAL_SUCCESS, period.outcome)
                assertEquals(0, period.completedDays)
                assertTrue(
                    store.history.observeCompletedDates(
                        habit.id,
                        monday,
                        store.today
                    ).first().isEmpty()
                )
                assertTrue(
                    store.history.observeDailyPerformance(store.today).first().none {
                        it.date ==
                            monday
                    }
                )
                assertEquals(end, store.cycles.observeCycle(habit.id).first()?.calendar?.endDate)
                assertEquals(0, reactions)
                store.set(skip, false)
                assertEquals(
                    HabitPeriodOutcome.FAILURE,
                    store.state(habit.id).periods.first().outcome
                )
                assertTrue(
                    store.history.observeDailyPerformance(store.today).first().any {
                        it.date ==
                            monday
                    }
                )
                if (schedule is HabitSchedule.LegacyWeekdays) {
                    assertRejected(HabitSkipRejection.INELIGIBLE_PERIOD) {
                        store.set(
                            HabitSkip(HabitPeriodId(initial.cycleId, monday.plusDays(1)), 1),
                            true
                        )
                    }
                }
            }
        }
    }

    @Test
    fun pauseAndSkipCannotCoverTheSameDateAndAWholePausedWeekCannotUseAllowance() = runTest {
        withDatabase { db ->
            val store = Store(db, monday)
            val habit = store.create(HabitSchedule.WeeklyTarget(3))
            store.cycles.pause(habit.id, monday)
            val id = store.state(habit.id).cycleId
            assertRejected(HabitSkipRejection.INELIGIBLE_PERIOD) {
                store.set(HabitSkip(HabitPeriodId(id, monday), 1), true)
            }
            store.cycles.resume(habit.id, monday, monday.plusWeeks(2))
            val later = Store(db, monday.plusWeeks(2))
            assertRejected(HabitSkipRejection.INELIGIBLE_PERIOD) {
                later.set(HabitSkip(HabitPeriodId(id, monday.plusWeeks(1)), 1), true)
            }
            assertEquals(3, later.state(habit.id).remaining)
        }
    }

    @Test
    fun skipThenPauseRequiresUndoAndOutsideCycleOrCompletedCycleChangesAreRejected() = runTest {
        withDatabase { db ->
            val store = Store(db, monday)
            val habit = store.create(HabitSchedule.Daily)
            val skip = HabitSkip(HabitPeriodId(store.state(habit.id).cycleId, monday), 1)
            store.set(skip, true)
            val error = runCatching { store.cycles.pause(habit.id, monday) }.exceptionOrNull()
            assertEquals(
                HabitPauseRejection.SKIP_CONFLICT,
                (error as? HabitOperationException.PauseChangeRejected)?.reason
            )
            assertRejected(HabitSkipRejection.INELIGIBLE_PERIOD) {
                store.set(
                    skip.copy(periodId = skip.periodId.copy(startDate = monday.minusDays(1))),
                    true
                )
            }
            val finished = Store(db, monday.plusDays(60))
            finished.state(habit.id)
            assertRejected(HabitSkipRejection.INACTIVE_CYCLE) { finished.set(skip, false) }
            assertRejected(HabitSkipRejection.INACTIVE_CYCLE) { store.set(skip, false) }
        }
    }

    @Test
    fun durableOutcomesAndAllowanceSurviveReopenAndClockRollback() = runTest {
        val name = "skip-${UUID.randomUUID()}.db"
        try {
            val habitId = withDatabase(name) { db ->
                val store = Store(db, monday.plusWeeks(1))
                val habit = store.create(HabitSchedule.WeeklyTarget(3))
                val id = store.state(habit.id).cycleId
                store.set(HabitSkip(HabitPeriodId(id, monday), 1), true, "original")
                habit.id
            }
            withDatabase(name) { db ->
                val store = Store(db, monday.plusDays(2))
                val before = store.state(habitId)
                assertEquals(2, before.remaining)
                assertEquals(monday.plusWeeks(1), before.periods.first().settledOn)
                val skip = before.activeSkips.single()
                List(3) { async { store.set(skip, true, "original") } }.awaitAll()
                val after = store.state(habitId)
                assertEquals(before, after)
                store.set(skip, false, "explicit-correction")
                assertEquals(3, store.state(habitId).remaining)
                store.set(skip, true, "original")
                assertEquals(3, store.state(habitId).remaining)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private suspend fun assertRejected(reason: HabitSkipRejection, action: suspend () -> Unit) {
        assertEquals(
            reason,
            (
                runCatching {
                    action()
                }.exceptionOrNull() as? HabitSkipException
                )?.reason
        )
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
        val events = HabitCompletionEvents()
        val history = RoomHabitHistoryRepository(db, JiveScoringConfig(), events, clock)
        private val habits = RoomHabitRepository(db, history, HabitCyclePolicyDefaults.newCycle)
        val cycles = RoomHabitCycleRepository(db, HabitCyclePolicyDefaults.newCycle)
        private val skips = RoomHabitSkipRepository(db)
        val ensure = EnsureHabitSchedulesUseCase(habits, clock)
        val complete = SetHabitCompletionUseCase(history)

        suspend fun create(schedule: HabitSchedule) = CreateHabitUseCase(
            habits,
            clock.forFixtureStart(monday)
        ).createWithSchedule("Habit", "", schedule, startDate = monday)

        suspend fun state(habitId: String) = checkNotNull(skips.observe(habitId, today).first())

        suspend fun set(
            skip: HabitSkip,
            enabled: Boolean,
            request: String = UUID.randomUUID().toString()
        ) = skips.setSkip(skip, enabled, request, today)
    }
}
