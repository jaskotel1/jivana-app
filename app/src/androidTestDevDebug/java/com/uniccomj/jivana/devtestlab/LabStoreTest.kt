package com.uniccomj.jivana.devtestlab

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.repository.RoomCyclePointsRepository
import com.uniccomj.jivana.data.repository.RoomHabitCycleRepository
import com.uniccomj.jivana.data.repository.RoomHabitHistoryRepository
import com.uniccomj.jivana.data.repository.RoomHabitRepository
import com.uniccomj.jivana.data.repository.RoomHabitSkipRepository
import com.uniccomj.jivana.data.repository.RoomHomeHabitActions
import com.uniccomj.jivana.data.repository.RoomHomeHabitSnapshotRepository
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.HomeJiveReturnSession
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.model.MotivationIntensity
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.domain.repository.HomeHabitActionResult
import com.uniccomj.jivana.domain.repository.HomeHabitContext
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.JiveConditionScorer
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.ManageCyclePointsUseCase
import com.uniccomj.jivana.domain.usecase.ManageHabitSkipsUseCase
import com.uniccomj.jivana.presentation.localDateChanges
import dagger.Lazy
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LabStoreTest {
    @Test
    fun motivationScenariosTrackSameDateClockAndSeparateOutcomes() = withLab { fixture ->
        val initial = fixture.prepare("motivation-weekend").snapshot
        val daily = initial.habits.first().habitId
        val weekly = initial.habits.last().habitId
        assertEquals(MotivationIntensity.CALM, initial.selectedMotivation(daily).context.intensity)
        val alarm = initial.selectedMotivation(weekly)
        assertEquals(MotivationEvent.THRESHOLD_UNREACHABLE, alarm.context.event)
        assertEquals(MotivationIntensity.ALARM, alarm.context.intensity)
        assertFalse(alarm.canPromptForGoalToday)

        withTimeout(10_000) {
            val observedCalm = CompletableDeferred<Unit>()
            val watched = async { fixture.observeWatchful(daily, observedCalm) }
            observedCalm.await()
            val later = fixture.store.update { state ->
                state.copy(simulated = checkNotNull(state.simulated).plusMinutes(1))
            }.snapshot
            assertEquals(initial.date, later.date)
            assertEquals(alarm.context, watched.await().selectedMotivation(weekly).context)
        }

        val paused = fixture.act(0, LabAction.PAUSE).snapshot
        assertEquals(MotivationEvent.PAUSED, paused.selectedMotivation(daily).context.event)
        assertEquals(alarm.context, paused.selectedMotivation(weekly).context)
        val withSkip = fixture.act(1, LabAction.SKIP).snapshot.selectedMotivation(weekly)
        assertEquals(MotivationIntensity.PUSHY, withSkip.context.intensity)
        assertTrue(withSkip.canPromptForGoalToday)
        assertFalse(withSkip.progress!!.fullTargetReachable)

        val snapshot = fixture.prepare("motivation-success").snapshot
        assertEquals(MotivationEvent.READY, snapshot.selectedMotivation(null).context.event)
        val weeklySuccess = snapshot.motivationByHabit.getValue(snapshot.habits.last().habitId)
        assertEquals(MotivationEvent.TARGET_REACHED, weeklySuccess.context.event)
        assertEquals(3, weeklySuccess.progress!!.period.completedDays)
        assertFalse(weeklySuccess.canPromptForGoalToday)
    }

    @Test
    fun boundariesAndCapacityFollowRealPeriodClosures() = withLab { fixture ->
        val daily = fixture.prepare("daily")
        assertEquals(59, daily.snapshot.habits.single().currentCycle!!.state.progress.activeDays)
        val day60 = fixture.advance()
        val lastDay = day60.snapshot.habits.single().currentCycle!!
        assertEquals(60, lastDay.state.progress.activeDays)
        assertEquals(HabitCycleResultStatus.IN_PROGRESS, lastDay.resultStatus)
        assertNull(lastDay.skips.periods.last().settledOn)
        assertEquals(1, day60.snapshot.capacity.grantedSlots)
        val day61 = fixture.advance()
        assertEquals(60L, day61.snapshot.capacity.qualifyingDays)
        assertEquals(2, day61.snapshot.capacity.grantedSlots)
        assertEquals(
            HabitCycleResultStatus.FINALIZED,
            day61.snapshot.habits.single().currentCycle!!.resultStatus
        )

        val weekly = fixture.prepare("weekly")
        val untilLast = fixture.advance()
        assertEquals(weekly.snapshot.date.plusDays(1), untilLast.snapshot.date)
        val lastWeek = untilLast.snapshot.habits.single().currentCycle!!
        assertEquals(HabitCycleResultStatus.IN_PROGRESS, lastWeek.resultStatus)
        assertNull(lastWeek.skips.periods.last().settledOn)
        assertEquals(
            HabitCycleResultStatus.FINALIZED,
            fixture.advance().snapshot.habits.single().currentCycle!!.resultStatus
        )
        val repeat = fixture.prepare("daily")
        assertEquals(daily.state, repeat.state)
        assertEquals(daily.snapshot.capacity, repeat.snapshot.capacity)
        assertEquals(daily.snapshot.habits.single().habit, repeat.snapshot.habits.single().habit)
        assertEquals(
            daily.snapshot.habits.single().currentCycle!!.balance,
            repeat.snapshot.habits.single().currentCycle!!.balance
        )
        assertEquals(LocalDate.of(2027, 3, 3), repeat.snapshot.date)
    }

    @Test
    fun homeCommandsKeepParallelCyclesSeparateAcrossPausesAndTimeChanges() = withLab { fixture ->
        val initial = fixture.prepare("parallel").snapshot
        val a = initial.homeContext(0)
        val b = initial.homeContext(1)
        val completion = HomeHabitAction.Completion(b.date, completed = true)
        coroutineScope {
            val first = async { fixture.homeActions.execute(b, completion) }
            val duplicate = async { fixture.homeActions.execute(b, completion) }
            assertEquals(
                setOf(HomeHabitActionResult.RECORDED, HomeHabitActionResult.APPLIED),
                setOf(first.await(), duplicate.await())
            )
        }
        val next = fixture.advance().snapshot
        try {
            fixture.homeActions.execute(a, HomeHabitAction.Pause)
            error("A confirmation from yesterday must not pause today's cycle")
        } catch (_: HabitOperationException.ActiveHabitsChanged) {
            assertEquals(next, fixture.observeHome())
        }
        val currentA = next.homeContext(0)
        fixture.homeActions.execute(currentA, HomeHabitAction.Pause)
        val paused = fixture.observeHome()
        val pausedA = checkNotNull(paused.habits.first().currentCycle)
        assertEquals(HabitCycleStatus.PAUSED, pausedA.state.progress.status)
        assertEquals(1, pausedA.state.progress.activeDays)
        // The parallel scenario seeds a completion on A's first date.
        assertEquals(setOf(a.date), pausedA.completedDates)
        fixture.homeActions.execute(currentA, HomeHabitAction.Completion(a.date, completed = false))
        assertTrue(fixture.observeHome().habits.first().currentCycle!!.completedDates.isEmpty())
        assertEquals(
            HomeHabitActionResult.RECORDED,
            fixture.homeActions.execute(
                currentA,
                HomeHabitAction.Completion(a.date, completed = true)
            )
        )
        val corrected = fixture.observeHome()
        assertEquals(setOf(a.date), corrected.habits.first().currentCycle?.completedDates)
        assertEquals(next.habits.last(), corrected.habits.last())

        val later = fixture.advance(7).snapshot
        assertEquals(1, later.habits.first().currentCycle?.state?.progress?.activeDays)
        fixture.homeActions.execute(later.homeContext(0), HomeHabitAction.Resume(currentA.date))
        val resumed = fixture.observeHome()
        assertEquals(2, resumed.habits.first().currentCycle?.state?.progress?.activeDays)
        fixture.homeActions.execute(resumed.homeContext(0), HomeHabitAction.Archive)
        val archived = fixture.observeHome()
        assertEquals(b.habitId, archived.resolveSelection(a.habitId)?.habitId)
        assertEquals(1, archived.capacity.freeSlots)
        assertFalse(archived.capacity.canCreate)
    }

    @Test
    fun lastDayCompletionUsesVerifiedDateAcrossMidnight() = withLab { fixture ->
        fixture.prepare("daily")
        val lastDay = fixture.advance().snapshot
        val before = lastDay.date.plusDays(1).atStartOfDay(lastDay.zone).minusSeconds(1)
        fixture.completeThroughClockChange(lastDay.homeContext(0), before, before.plusSeconds(1))
    }

    @Test
    fun lastDayCompletionUsesVerifiedZoneWhenDeviceZoneChanges() = withLab { fixture ->
        fixture.prepare("daily")
        val lastDay = fixture.advance().snapshot
        val before = lastDay.date.atStartOfDay(lastDay.zone).plusMinutes(1)
        fixture.completeThroughClockChange(
            lastDay.homeContext(0),
            before,
            before.withZoneSameInstant(ZoneOffset.UTC)
        )
    }

    private fun HomeHabitSnapshot.homeContext(index: Int): HomeHabitContext {
        val habit = habits[index]
        return HomeHabitContext(habit.habitId, habit.cycleId, date, zone)
    }

    @Test
    fun realFailuresRestoreVisibilityOnceAndSurviveReopen() = withLab { fixture ->
        val initial = fixture.prepare("recovery")
        val a = initial.snapshot.habits.first()
        val b = initial.snapshot.habits.last()
        val f3 = fixture.advance(2)
        assertEquals(1, f3.resetCounts[a.cycleId])
        assertEquals(0, f3.resetCounts[b.cycleId])
        assertEquals(20L, f3.snapshot.habits.last().currentCycle!!.balance)
        val hidden = fixture.advance(2)
        assertEquals(
            MotivationEvent.READY,
            hidden.snapshot.selectedMotivation(a.habitId).context.event
        )
        assertTrue(hidden.snapshot.selectedMotivation(a.habitId).canPromptForGoalToday)
        assertTrue(hidden.snapshot.condition.hidden)
        val visit = HomeJiveReturnSession()
        assertNull(visit.accept(hidden.snapshot))
        fixture.act(0, LabAction.COMPLETE)
        val aSucceeded = fixture.advance()
        assertTrue(aSucceeded.snapshot.condition.hidden)
        assertNull(visit.accept(aSucceeded.snapshot))
        fixture.act(1, LabAction.COMPLETE)
        val recovered = fixture.advance()
        assertFalse(recovered.snapshot.condition.hidden)
        assertEquals(b.cycleId, visit.accept(recovered.snapshot)?.periodId?.cycleId)
        assertNull(visit.accept(fixture.store.inspect().snapshot))

        Fixture(fixture.context).use { reopened ->
            reopened.store.restore()
            val saved = reopened.store.inspect()
            assertEquals(recovered.state, saved.state)
            assertEquals(recovered.snapshot.returnSequence, saved.snapshot.returnSequence)
            assertNull(HomeJiveReturnSession().accept(saved.snapshot))
            val earlier = reopened.advance(-2)
            assertEquals(saved.resetCounts, earlier.resetCounts)
            assertEquals(saved.snapshot.returnSequence, earlier.snapshot.returnSequence)
            val actual = reopened.store.update { it.copy(simulated = null) }
            assertNull(actual.state.simulated)
            assertEquals(2, actual.snapshot.habits.size)
        }
    }

    @Test
    fun failedCommitKeepsProposedDateInvisibleToHome() = withLab { fixture ->
        val initial = fixture.prepare("daily")
        val time = fixture.environment.businessTime
        val revision = time.changes.value
        val observedDate = CompletableDeferred<LocalDate>()
        coroutineScope {
            fixture.commitFailure.armed = true
            val update = async {
                try {
                    fixture.advance(7)
                    error("Expected the transaction to fail")
                } catch (expected: SQLiteException) {
                    assertEquals("Forced LAB commit failure", expected.message)
                }
            }
            try {
                withTimeout(10_000) { fixture.commitFailure.beforeCommit.await() }
                val home = async {
                    try {
                        observedDate.complete(time.localDateChanges().first())
                    } finally {
                        fixture.commitFailure.finish.countDown()
                    }
                    fixture.observeHome()
                }
                update.await()
                assertEquals(initial.snapshot, home.await())
                assertEquals(initial.snapshot.date, observedDate.await())
            } finally {
                fixture.commitFailure.finish.countDown()
            }
        }
        assertEquals(initial, fixture.store.inspect())
        assertEquals(revision, time.changes.value)
    }

    @Test
    fun replacementRollsBackAndResetKeepsNormalDevData() = withLab { fixture ->
        val normal = File(fixture.context.noBackupFilesDir.parentFile, "normal-dev-sentinel")
        normal.writeText("DEV")
        val original = fixture.prepare("parallel")
        assertEquals(2, original.snapshot.habits.size)
        assertNotEquals(
            original.snapshot.habits.first().cycleId,
            original.snapshot.habits.last().cycleId
        )
        try {
            fixture.store.update(replace = true) { error("Interrupted setup") }
            error("Expected setup to fail")
        } catch (expected: IllegalStateException) {
            assertEquals("Interrupted setup", expected.message)
        }
        assertEquals(original.state, fixture.store.inspect().state)
        assertEquals(2, fixture.store.inspect().snapshot.habits.size)
        assertNotNull(fixture.environment.labClock.reading())
        val reset = fixture.store.update(replace = true) { LabState() }
        assertEquals(LabState(), reset.state)
        assertTrue(reset.snapshot.habits.isEmpty())
        assertTrue(reset.resetCounts.isEmpty())
        assertEquals("DEV", normal.readText())
    }

    private fun withLab(test: suspend (Fixture) -> Unit) = runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(target.cacheDir, "lab-test-${UUID.randomUUID()}").apply { mkdirs() }
        val context = object : ContextWrapper(target) {
            override fun getNoBackupFilesDir() = File(directory, "no-backup").apply { mkdirs() }
        }
        try {
            AppEnvironment(context, Lazy { error("Unexpected store") }).selectForNextStart(true)
            Fixture(context).use { test(it) }
        } finally {
            directory.deleteRecursively()
        }
        Unit
    }

    private class Fixture(val context: Context) : AutoCloseable {
        lateinit var store: LabStore
            private set
        val environment = AppEnvironment(context, Lazy { store })
        val commitFailure = LabCommitFailure()
        private val database = Room.databaseBuilder(
            context,
            JivanaDatabase::class.java,
            environment.databaseName
        ).openHelperFactory(commitFailure).build()
        private val clock = environment.businessTime.clock
        private val policy = HabitCyclePolicyDefaults.newCycle
        private val capacity = HabitCapacityPolicy()
        private val points = CyclePointsPolicy()
        private val scoring = JiveScoringConfig()
        private val history =
            RoomHabitHistoryRepository(database, scoring, HabitCompletionEvents(), clock, points)
        private val habits =
            RoomHabitRepository(database, history, policy, points, capacity, clock = clock)
        private val cycles = RoomHabitCycleRepository(database, policy, points, clock, capacity)
        private val skips = RoomHabitSkipRepository(database, points, clock)
        val homeActions = RoomHomeHabitActions(
            database,
            environment.businessTime,
            habits,
            cycles,
            history,
            skips
        )
        private val snapshots = RoomHomeHabitSnapshotRepository(
            database, clock, history, cycles, EnsureHabitSchedulesUseCase(habits, clock),
            JiveConditionScorer(scoring), points, capacity, HabitCapacityAvailability(),
            environment.businessTime
        )
        private val actions = LabScenarioActions(
            database, environment, scoring, points, capacity, policy, cycles, snapshots,
            ManageHabitSkipsUseCase(skips, clock),
            ManageCyclePointsUseCase(RoomCyclePointsRepository(database, clock, points), clock)
        )

        init {
            store = LabStore(database, environment, snapshots)
        }

        suspend fun prepare(id: String): LabReadout = store.update(replace = true) {
            val scenario = LabScenarios.entries.single { it.id == id }
            LabState(scenario.prepare(actions), id)
        }

        suspend fun advance(days: Long = 1): LabReadout = store.update {
            it.copy(simulated = checkNotNull(it.simulated).plusDays(days))
        }

        suspend fun completeThroughClockChange(
            context: HomeHabitContext,
            before: ZonedDateTime,
            after: ZonedDateTime
        ) {
            val changingClock = ClockChangesAfterFirstRead(before, after)
            val historyWithChangingClock = RoomHabitHistoryRepository(
                database,
                scoring,
                HabitCompletionEvents(),
                changingClock,
                points
            )
            val commands = RoomHomeHabitActions(
                database,
                BusinessTime(changingClock),
                habits,
                cycles,
                historyWithChangingClock,
                skips
            )
            val result = commands.execute(
                context,
                HomeHabitAction.Completion(context.date, completed = true)
            )
            assertEquals(HomeHabitActionResult.RECORDED, result)
            val updated = checkNotNull(observeHome().habits.single().currentCycle)
            assertTrue(context.date in updated.completedDates)
            assertEquals(HabitCycleResultStatus.IN_PROGRESS, updated.resultStatus)
        }

        suspend fun observeHome() = snapshots.observe(emptyFlow()).first()

        suspend fun observeWatchful(habitId: String, observedCalm: CompletableDeferred<Unit>) =
            snapshots.observe().onEach {
                if (it.selectedMotivation(habitId).context.intensity == MotivationIntensity.CALM) {
                    observedCalm.complete(Unit)
                }
            }.first {
                it.selectedMotivation(habitId).context.intensity ==
                    MotivationIntensity.WATCHFUL
            }

        suspend fun act(index: Int, action: LabAction): LabReadout = store.update {
            actions.apply(snapshots.snapshot().habits[index], action, "test/${UUID.randomUUID()}")
            it
        }

        override fun close() = database.close()
    }

    private class ClockChangesAfterFirstRead(
        private val before: ZonedDateTime,
        private val after: ZonedDateTime
    ) : Clock() {
        private var reads = 0

        override fun instant(): Instant = if (reads++ ==
            0
        ) {
            before.toInstant()
        } else {
            after.toInstant()
        }

        override fun getZone(): ZoneId = if (reads <= 1) before.zone else after.zone

        override fun withZone(zone: ZoneId): Clock = ClockChangesAfterFirstRead(
            before.withZoneSameInstant(zone),
            after.withZoneSameInstant(zone)
        )
    }
}
