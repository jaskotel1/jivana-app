package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitAllowance
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.repository.HabitSkipException
import com.uniccomj.jivana.domain.repository.HabitSkipRejection
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CyclePolicyRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)

    @Test
    fun originalCycleKeepsItsRulesAcrossReopenNewConfigurationRetryAndArchive() = runTest {
        val name = "cycle-policy-${UUID.randomUUID()}"
        val originalPolicy = HabitCyclePolicySnapshot(3, 2)
        val newPolicy = HabitCyclePolicySnapshot(5, 1)
        val old = habit("old", monday)
        val next = habit("new", monday.plusWeeks(3))
        try {
            val oldId = open(name).withOpenDatabase { db ->
                Store(db, originalPolicy).create(old).id
            }
            val newId = open(name).withOpenDatabase { db ->
                val store = Store(db, newPolicy)
                assertEquals(oldId, store.create(old).id)
                assertEquals(originalPolicy, store.cycles.startFirstCycle(old.id, monday).policy)
                val units = (1..4).map { HabitSkip(HabitPeriodId(oldId, monday), it) }
                val date = monday.plusWeeks(1)

                for (unit in units.take(3)) store.set(unit, true, date)
                val exhausted = store.skipState(old.id, date)
                assertEquals(HabitAllowance(3, 3), exhausted.allowance)
                assertNull(exhausted.nextSkip)
                assertEquals(HabitSkipRejection.LIMIT_REACHED, exhausted.rejection(units[3], true))
                assertEquals(
                    HabitSkipRejection.LIMIT_REACHED,
                    runCatching { store.set(units[3], true, date) }.exceptionOrNull()
                        .let { (it as? HabitSkipException)?.reason }
                )

                val firstPause = date.plusDays(1)
                store.cycles.pause(old.id, firstPause)
                store.cycles.resume(old.id, firstPause, firstPause)
                assertEquals(
                    HabitAllowance(2, 1),
                    store.cycleState(old.id, firstPause).pauseAllowance
                )
                val secondPause = firstPause.plusDays(1)
                store.cycles.pause(old.id, secondPause)
                val paused = store.cycleState(old.id, secondPause)
                assertEquals(HabitAllowance(2, 2), paused.pauseAllowance)
                assertTrue(paused.canResume)
                assertFalse(paused.canStartPause)
                val skipsDuringPause = store.skipState(old.id, secondPause)
                assertNull(skipsDuringPause.nextSkip)
                assertTrue(skipsDuringPause.canUndo(units.first()))
                store.set(units.first(), false, secondPause)
                assertEquals(1, store.skipState(old.id, secondPause).remaining)
                store.cycles.resume(old.id, secondPause, secondPause)
                store.cycles.resume(old.id, secondPause, secondPause)
                val resumeDay = secondPause.plusDays(1)
                assertEquals(
                    HabitAllowance(2, 2),
                    store.cycleState(old.id, resumeDay).pauseAllowance
                )
                assertEquals(
                    HabitPauseRejection.LIMIT_REACHED,
                    runCatching { store.cycles.pause(old.id, resumeDay) }.exceptionOrNull()
                        .let { (it as? HabitOperationException.PauseChangeRejected)?.reason }
                )
                store.habits.archive(old.id, resumeDay.atStartOfDay(ZoneOffset.UTC))
                assertEquals(originalPolicy, store.cycles.observeCycle(old.id).first()?.policy)
                assertFalse(store.skipState(old.id, resumeDay).canUndo(units[1]))
                store.create(next).also { assertEquals(newPolicy, it.policy) }.id
            }
            open(name).withOpenDatabase { db ->
                val store = Store(db, HabitCyclePolicySnapshot(0, 0))
                val date = next.startDate.plusWeeks(1)
                assertEquals(originalPolicy, store.cycles.observeCycle(old.id).first()?.policy)
                assertEquals(newPolicy, store.cycles.startFirstCycle(next.id, date).policy)
                assertEquals(HabitAllowance(1, 0), store.cycleState(next.id, date).pauseAllowance)
                assertEquals(HabitAllowance(5, 0), store.skipState(next.id, date).allowance)
                val period = HabitPeriodId(newId, next.startDate)
                for (unit in 1..5) store.set(HabitSkip(period, unit), true, date)
                assertEquals(HabitAllowance(5, 5), store.skipState(next.id, date).allowance)
                val pauseDate = date.plusDays(1)
                store.cycles.pause(next.id, pauseDate)
                assertEquals(
                    HabitAllowance(1, 1),
                    store.cycleState(next.id, pauseDate).pauseAllowance
                )
                assertTrue(store.cycleState(next.id, pauseDate).canResume)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun zeroLimitsDisableNewActionsAndRepositoriesRejectTheSameRequests() = runTest {
        val database = Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
        database.withOpenDatabase { db ->
            val store = Store(db, HabitCyclePolicySnapshot(0, 0))
            val habit = habit("zero", monday)
            val cycle = store.create(habit)
            val pause = store.cycleState(habit.id, monday)
            assertEquals(HabitAllowance(0, 0), pause.pauseAllowance)
            assertFalse(pause.canStartPause)
            assertFalse(pause.canResume)
            val pauseError = runCatching { store.cycles.pause(habit.id, monday) }
                .exceptionOrNull() as HabitOperationException.PauseChangeRejected
            assertEquals(HabitPauseRejection.LIMIT_REACHED, pauseError.reason)
            assertEquals(pause.pauseStartRejection, pauseError.reason)

            val skip = HabitSkip(HabitPeriodId(cycle.id, monday), 1)
            val skips = store.skipState(habit.id, monday)
            assertEquals(HabitAllowance(0, 0), skips.allowance)
            assertNull(skips.nextSkip)
            assertFalse(skips.canUndo(skip))
            val skipError = runCatching { store.set(skip, true, monday) }
                .exceptionOrNull() as HabitSkipException
            assertEquals(HabitSkipRejection.LIMIT_REACHED, skipError.reason)
            assertEquals(skips.rejection(skip, true), skipError.reason)
            assertTrue(store.skipState(habit.id, monday).history.isEmpty())
            assertTrue(store.cycles.observeCycle(habit.id).first()!!.pauses.isEmpty())
        }
    }

    private fun open(name: String) = Room.databaseBuilder(context, JivanaDatabase::class.java, name)
        .build()

    private inline fun <T> JivanaDatabase.withOpenDatabase(block: (JivanaDatabase) -> T): T = try {
        block(this)
    } finally {
        close()
    }

    private fun habit(id: String, date: LocalDate) =
        Habit(id, id, null, HabitSchedule.WeeklyTarget(7), date)

    private class Store(db: JivanaDatabase, policy: HabitCyclePolicySnapshot) {
        val cycles = RoomHabitCycleRepository(db, policy)
        private val history = RoomHabitHistoryRepository(
            db,
            JiveScoringConfig(),
            HabitCompletionEvents(),
            Clock.systemUTC()
        )
        val habits = RoomHabitRepository(db, history, policy)
        private val skips = RoomHabitSkipRepository(db)

        suspend fun create(habit: Habit) =
            habits.createForDate(habit, emptySet(), habit.startDate, habit.startDate).let {
                checkNotNull(cycles.observeCycle(it.id).first())
            }

        suspend fun cycleState(habitId: String, date: LocalDate) =
            checkNotNull(cycles.observeProgress(habitId, date).first())

        suspend fun skipState(habitId: String, date: LocalDate) =
            checkNotNull(skips.observe(habitId, date).first())

        suspend fun set(skip: HabitSkip, enabled: Boolean, date: LocalDate) =
            skips.setSkip(skip, enabled, UUID.randomUUID().toString(), date)
    }
}
