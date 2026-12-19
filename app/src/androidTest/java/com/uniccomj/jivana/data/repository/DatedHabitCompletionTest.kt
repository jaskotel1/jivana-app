package com.uniccomj.jivana.data.repository

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitWeekOutcome
import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.SetHabitCompletionUseCase
import com.uniccomj.jivana.domain.usecase.SettleWeeklyHabitUseCase
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DatedHabitCompletionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monday = LocalDate.of(2026, 1, 5)
    private val sunday = monday.plusDays(6)
    private val clock = Clock.fixed(Instant.parse("2026-01-12T00:30:00Z"), ZoneOffset.UTC)
    private val weekly = HabitSchedule.WeeklyTarget(3)
    private lateinit var database: JivanaDatabase
    private lateinit var store: CompletionStore

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
        store = CompletionStore(database, clock)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun weeklyDatesFeedSettlementAndCorrectionFromTheSameRoomObservation() = runTest {
        val habit = store.create(weekly, monday)
        val wednesday = monday.plusDays(2)
        for (date in listOf(sunday, monday, wednesday, monday)) {
            store.setCompletion(habit.id, date, true)
        }
        assertTrue(store.history.observeDailyPerformance(sunday).first().isEmpty())
        assertEquals(
            listOf(wednesday, sunday),
            store.history.observeCompletedDates(habit.id, wednesday, sunday).first()
        )

        val snapshots = Channel<List<LocalDate>>(Channel.UNLIMITED)
        backgroundScope.launch {
            store.history.observeCompletedDates(habit.id, monday, sunday).collect {
                snapshots.send(it)
            }
        }
        val storedCycle = store.cycle(habit.id)
        val cycle = storedCycle.calendar
        val progress = storedCycle.progressOn(sunday)
        val settle = SettleWeeklyHabitUseCase(clock)
        val fullWeek = snapshots.receive()
        assertEquals(listOf(monday, wednesday, sunday), fullWeek)
        val before = settle(cycle, weekly, fullWeek).settledWeeks.single()
        assertEquals(3, before.progress.completedDays)
        assertEquals(HabitWeekOutcome.SUCCESS, before.outcome)

        store.setCompletion(habit.id, sunday, false)
        val correctedWeek = snapshots.receive()
        assertEquals(listOf(monday, wednesday), correctedWeek)
        val after = settle(cycle, weekly, correctedWeek).settledWeeks.single()
        assertEquals(2, after.progress.completedDays)
        assertEquals(HabitWeekOutcome.FAILURE, after.outcome)
        assertEquals(before.progress.id, after.progress.id)
        assertEquals(storedCycle.id, after.progress.id.cycleId)
        assertEquals(progress, store.cycle(habit.id).progressOn(sunday))
    }

    @Test
    fun dailyCompletesAnEligibleDayUsingTheExistingScheduleGenerator() = runTest {
        val habit = store.create(HabitSchedule.Daily, monday)
        val wednesday = monday.plusDays(2)

        assertRejected(HabitCompletionRejection.UNSCHEDULED) {
            store.history.setHabitCompleted(habit.id, wednesday, true)
        }
        store.setCompletion(habit.id, wednesday, true)
        val before = store.history.observeDailyPerformance(wednesday).first()
        assertEquals(listOf(monday, monday.plusDays(1), wednesday), before.map { it.date })
        assertEquals(listOf(0, 0, 1), before.map { it.completedHabitCount })

        store.setCompletion(habit.id, wednesday, false)
        val corrected = store.history.observeDailyPerformance(wednesday).first()
        assertEquals(before.take(2), corrected.take(2))
        assertEquals(1, corrected.last().plannedHabitCount)
        assertEquals(0, corrected.last().completedHabitCount)
        assertTrue(corrected.last().activityRecorded)
        assertEquals(3, store.cycle(habit.id).progressOn(wednesday).activeDays)
    }

    @Test
    fun legacyScheduleRequiresAPlannedDayAndOldHistoryCanStillBeCorrected() = runTest {
        val schedule = HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        val habit = store.create(schedule, monday)
        val friday = monday.plusDays(4)
        val tuesday = monday.plusDays(1)

        store.setCompletion(habit.id, friday, true)
        assertRejected(HabitCompletionRejection.UNSCHEDULED) {
            store.setCompletion(habit.id, tuesday, true)
        }
        store.history.scheduleHabit(habit.id, setOf(tuesday))
        assertRejected(HabitCompletionRejection.UNSCHEDULED) {
            store.history.setHabitCompleted(habit.id, tuesday, true)
        }
        assertEquals(listOf(friday), store.completedDates(habit.id, monday, sunday))
        assertEquals(2, store.cycle(habit.id).progressOn(tuesday).activeDays)

        store.history.scheduleHabit("legacy", setOf(monday))
        store.setCompletion("legacy", monday, true)
        assertEquals(listOf(monday), store.completedDates("legacy", monday, sunday))
        store.setCompletion("legacy", monday, false)
        assertEquals(emptyList<LocalDate>(), store.completedDates("legacy", monday, sunday))
        assertEquals(listOf(friday), store.completedDates(habit.id, monday, sunday))
        assertRejected(HabitCompletionRejection.NOT_FOUND) {
            store.setCompletion("unknown", monday, true)
        }
    }

    @Test
    fun futureAndPreStartDatesCannotBeCompleted() = runTest {
        val today = LocalDate.now(clock)
        val futureStart = today.plusDays(2)
        val habit = store.create(weekly, futureStart)

        assertRejected(HabitCompletionRejection.FUTURE_DATE) {
            store.setCompletion(habit.id, futureStart, true)
        }
        assertRejected(HabitCompletionRejection.BEFORE_START) {
            store.setCompletion(habit.id, today, true)
        }
        assertEquals(emptyList<LocalDate>(), store.completedDates(habit.id, monday, futureStart))
    }

    @Test
    fun archivingPreservesCompletionsAndRejectsSubsequentEdits() = runTest {
        val habit = store.create(weekly, monday)
        store.setCompletion(habit.id, monday, true)
        store.habits.archive(habit.id, ZonedDateTime.now(clock))

        assertRejected(HabitCompletionRejection.ARCHIVED) {
            store.setCompletion(habit.id, monday, false)
        }
        assertRejected(HabitCompletionRejection.ARCHIVED) {
            store.setCompletion(habit.id, sunday, true)
        }
        assertEquals(listOf(monday), store.completedDates(habit.id, monday, sunday))
    }

    @Test
    fun archivalAndCompletionRacingHaveAConsistentOutcome() = runTest {
        val habit = store.create(weekly, monday)
        val go = CompletableDeferred<Unit>()
        val archive = async {
            go.await()
            store.habits.archive(habit.id, ZonedDateTime.now(clock))
        }
        val completion = async {
            go.await()
            runCatching { store.setCompletion(habit.id, monday, true) }
        }
        go.complete(Unit)

        val write = completion.await()
        archive.await()
        val dates = store.completedDates(habit.id, monday, sunday)
        if (write.isSuccess) {
            assertEquals(listOf(monday), dates)
        } else {
            val rejection = write.exceptionOrNull() as? HabitOperationException.CompletionRejected
            assertEquals(HabitCompletionRejection.ARCHIVED, rejection?.reason)
            assertTrue(dates.isEmpty())
        }
    }

    @Test
    fun concurrentRetriesEmitOnceAndUndoThenRedoChangesTheStoredState() = runTest {
        val habit = store.create(weekly, monday)
        var reactions = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            store.events.completions.collect { reactions++ }
        }
        val go = CompletableDeferred<Unit>()
        val requests = List(8) {
            async {
                go.await()
                store.setCompletion(habit.id, monday, true)
            }
        }
        go.complete(Unit)
        requests.awaitAll()
        assertEquals(1, reactions)
        assertEquals(listOf(monday), store.completedDates(habit.id, monday, sunday))

        repeat(2) { store.setCompletion(habit.id, monday, false) }
        assertEquals(1, reactions)
        assertEquals(emptyList<LocalDate>(), store.completedDates(habit.id, monday, sunday))

        repeat(2) { store.setCompletion(habit.id, monday, true) }
        assertEquals(2, reactions)
        assertEquals(listOf(monday), store.completedDates(habit.id, monday, sunday))
    }

    @Test
    fun failingInteractionInsertRollsBackTheCompletionAndEmitsNoReaction() = runTest {
        val habit = store.create(weekly, monday)
        var reactions = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            store.events.completions.collect { reactions++ }
        }
        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_interaction BEFORE INSERT ON habit_day_interactions
            BEGIN
                SELECT RAISE(ABORT, 'forced completion rollback');
            END
            """.trimIndent()
        )

        val failure = runCatching { store.setCompletion(habit.id, monday, true) }.exceptionOrNull()
        assertTrue(failure is SQLiteException)
        assertEquals(emptyList<LocalDate>(), store.completedDates(habit.id, monday, sunday))
        assertEquals(0, reactions)
    }

    @Test
    fun storedDatesAndCorrectionsSurviveReopenAndADeviceZoneChange() = runTest {
        val name = "dated-completions-${UUID.randomUUID()}.db"
        val nextMonday = monday.plusWeeks(1)
        val westernClock = clock.withZone(ZoneId.of("America/Los_Angeles"))
        try {
            val cycle = withDatabase(name) { first ->
                val original = CompletionStore(first, clock)
                val habit = original.create(weekly, monday)
                original.setCompletion(habit.id, sunday, true)
                original.setCompletion(habit.id, nextMonday, true)
                original.cycle(habit.id)
            }
            val habitId = cycle.habitId

            withDatabase(name) { second ->
                val reopened = CompletionStore(second, westernClock)
                assertEquals(cycle, reopened.cycle(habitId))
                assertEquals(
                    7,
                    reopened.cycle(habitId).progressOn(LocalDate.now(westernClock)).activeDays
                )
                assertEquals(
                    listOf(sunday, nextMonday),
                    reopened.completedDates(habitId, monday, nextMonday)
                )
                assertRejected(HabitCompletionRejection.FUTURE_DATE) {
                    reopened.setCompletion(habitId, nextMonday, false)
                }
                reopened.setCompletion(habitId, sunday, false)
            }

            withDatabase(name) { third ->
                val reopened = CompletionStore(third, clock)
                assertEquals(cycle, reopened.cycle(habitId))
                assertEquals(8, reopened.cycle(habitId).progressOn(LocalDate.now(clock)).activeDays)
                val dates = reopened.completedDates(habitId, monday, nextMonday)
                assertEquals(listOf(nextMonday), dates)
                reopened.setCompletion(habitId, sunday, true)
                assertEquals(
                    listOf(sunday, nextMonday),
                    reopened.completedDates(habitId, monday, nextMonday)
                )
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun pauseIntervalsAndArchivedCycleSurviveReopen() = runTest {
        val name = "habit-cycle-${UUID.randomUUID()}.db"
        val pause = monday.plusDays(25)
        val resume = pause.plusDays(7)
        try {
            val original = withDatabase(name) { db ->
                val habits = CompletionStore(db, clock)
                val habit = habits.create(weekly, monday)
                val cycle = habits.cycle(habit.id)
                db.openHelper.writableDatabase.execSQL(
                    "INSERT INTO habit_cycle_pauses VALUES (?, ?, NULL)",
                    arrayOf<Any>(cycle.id, pause.toEpochDay())
                )
                cycle
            }
            withDatabase(name) { db ->
                val habits = CompletionStore(db, clock)
                val paused = habits.cycle(original.habitId)
                assertEquals(25, paused.progressOn(resume.minusDays(1)).activeDays)
                assertEquals(null, paused.calendar.endDate)
                db.openHelper.writableDatabase.execSQL(
                    "UPDATE habit_cycle_pauses SET resumeEpochDay = ? WHERE cycleId = ?",
                    arrayOf<Any>(resume.toEpochDay(), paused.id)
                )
                val archive = resume.plusDays(1).atStartOfDay(ZoneOffset.UTC)
                habits.habits.archive(original.habitId, archive)
            }
            withDatabase(name) { db ->
                val reopened = CompletionStore(db, clock).cycle(original.habitId)
                assertEquals(original.id, reopened.id)
                assertEquals(26, reopened.progressOn(resume).activeDays)
                assertEquals(27, reopened.progressOn(resume.plusWeeks(1)).activeDays)
                assertEquals(resume.plusDays(1), reopened.archivedOn)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun daySixtyIsEditableAndDaySixtyOneIsReadOnlyWithAndWithoutPause() = runTest {
        val schedules = listOf(HabitSchedule.Daily, weekly)
        for (schedule in schedules) {
            for (pauseDays in listOf(0L, 7L)) {
                val name = "cycle-boundary-${UUID.randomUUID()}.db"
                try {
                    withDatabase(name) { db ->
                        val initial = CompletionStore(db, clockOn(monday))
                        val habit = initial.create(schedule, monday)
                        if (pauseDays != 0L) {
                            val pause = monday.plusDays(3)
                            val resume = pause.plusDays(pauseDays)
                            val paused = CompletionStore(db, clockOn(pause))
                            paused.cycles.pause(habit.id, pause)
                            paused.cycles.resume(habit.id, pause, resume)
                        }
                        val daySixty = monday.plusDays(59 + pauseDays)
                        val lastDay = CompletionStore(db, clockOn(daySixty))
                        val cycle = lastDay.cycle(habit.id)
                        assertEquals(daySixty, cycle.calendar.endDate)
                        assertEquals(HabitCycleStatus.ACTIVE, cycle.progressOn(daySixty).status)
                        lastDay.setCompletion(habit.id, daySixty, true)
                        lastDay.history.setHabitCompleted(habit.id, daySixty, false)
                        lastDay.history.setHabitCompleted(habit.id, daySixty, true)
                        assertEquals(
                            listOf(daySixty),
                            lastDay.completedDates(habit.id, monday, daySixty)
                        )

                        val daySixtyOne = daySixty.plusDays(1)
                        assertEquals(
                            HabitCycleStatus.COMPLETED,
                            cycle.progressOn(daySixtyOne).status
                        )
                        val finished = CompletionStore(db, clockOn(daySixtyOne))
                        val before = completionTables(db)
                        for (completed in listOf(true, false)) {
                            assertRejected(HabitCompletionRejection.AFTER_END) {
                                finished.setCompletion(habit.id, daySixtyOne, completed)
                            }
                            assertRejected(HabitCompletionRejection.COMPLETED) {
                                finished.history.setHabitCompleted(habit.id, daySixty, completed)
                            }
                        }
                        assertEquals(before, completionTables(db))
                    }
                } finally {
                    context.deleteDatabase(name)
                }
            }
        }
    }

    @Test
    fun completedObservationAndArchiveStayReadOnlyAfterReopenAndClockRollback() = runTest {
        val name = "read-only-cycle-${UUID.randomUUID()}.db"
        val daySixtyOne = monday.plusDays(60)
        try {
            val (completedId, archivedId) = withDatabase(name) { db ->
                val initial = CompletionStore(db, clockOn(monday))
                val archived = initial.create(HabitSchedule.Daily, monday)
                initial.setCompletion(archived.id, monday, true)
                initial.habits.archive(archived.id, monday.atStartOfDay(ZoneOffset.UTC))
                val completed = initial.create(HabitSchedule.Daily, monday)
                initial.setCompletion(completed.id, monday, true)
                val cycleId = initial.cycle(completed.id).id
                RoomCyclePointsRepository(
                    db,
                    clockOn(daySixtyOne)
                ).synchronize(cycleId, daySixtyOne)
                completed.id to archived.id
            }
            withDatabase(name) { db ->
                val backdated = CompletionStore(db, clockOn(monday.plusDays(3)))
                val before = completionTables(db)
                for (completed in listOf(true, false)) {
                    assertRejected(HabitCompletionRejection.COMPLETED) {
                        backdated.history.setHabitCompleted(completedId, monday, completed)
                    }
                    assertRejected(HabitCompletionRejection.FUTURE_DATE) {
                        backdated.setCompletion(completedId, monday.plusDays(4), completed)
                    }
                    assertRejected(HabitCompletionRejection.ARCHIVED) {
                        backdated.history.setHabitCompleted(archivedId, monday, completed)
                    }
                }
                assertEquals(before, completionTables(db))
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun closedDailyAndWeeklyPeriodsCanBeCorrectedDuringAnOpenPause() = runTest {
        val scenarios = listOf(
            Triple(HabitSchedule.Daily, 2L, 10L),
            Triple(HabitSchedule.WeeklyTarget(1), 7L, 50L)
        )
        for ((index, scenario) in scenarios.withIndex()) {
            val (schedule, daysUntilPause, reward) = scenario
            val start = monday.plusWeeks(2L * index)
            val pause = start.plusDays(daysUntilPause)
            val habit = store.create(schedule, start)
            val paused = CompletionStore(database, clockOn(pause))
            paused.cycles.pause(habit.id, pause)
            val cycle = paused.cycle(habit.id)
            val before = database.habitPeriodDao().periods(cycle.id).first()
            val ledger = RoomCyclePointsRepository(database, clockOn(pause))
            assertEquals(HabitCycleStatus.PAUSED, cycle.progressOn(pause).status)
            assertEquals(null, cycle.calendar.endDate)
            val beforeRejected = completionTables(database)
            for (completed in listOf(true, false)) {
                assertRejected(HabitCompletionRejection.PAUSED) {
                    paused.setCompletion(habit.id, pause, completed)
                }
            }
            assertEquals(beforeRejected, completionTables(database))

            paused.history.setHabitCompleted(habit.id, start, true)
            val corrected = database.habitPeriodDao().periods(cycle.id).first()
            assertEquals(before.revision + 1, corrected.revision)
            assertEquals(before.settledEpochDay, corrected.settledEpochDay)
            assertEquals(reward, ledger.observe(cycle.id, pause).first().balance)
            paused.setCompletion(habit.id, start, false)
            val undone = database.habitPeriodDao().periods(cycle.id).first()
            assertEquals(before.revision + 2, undone.revision)
            assertEquals(before.settledEpochDay, undone.settledEpochDay)
            assertEquals(0L, ledger.observe(cycle.id, pause).first().balance)
            paused.habits.archive(habit.id, pause.atStartOfDay(ZoneOffset.UTC))
        }
    }

    @Test
    fun dailyCompletionAndUndoLeaveSkipAttachedToTheSameDate() = runTest {
        val today = monday.plusDays(2)
        val current = CompletionStore(database, clockOn(today))
        val habit = current.create(HabitSchedule.Daily, monday)
        val cycle = current.cycle(habit.id)
        val skips = RoomHabitSkipRepository(database)
        val skip = HabitSkip(HabitPeriodId(cycle.id, monday), 1)
        skips.setSkip(skip, true, "same-date-skip", today)
        val skipped = checkNotNull(skips.observe(habit.id, today).first())
        assertEquals(HabitPeriodOutcome.CONDITIONAL_SUCCESS, skipped.periods.first().outcome)
        assertFalse(
            current.history.observeDailyPerformance(today).first().any {
                it.date == monday
            }
        )

        current.setCompletion(habit.id, monday, true)
        val full = checkNotNull(skips.observe(habit.id, today).first())
        assertEquals(HabitPeriodOutcome.FULL_SUCCESS, full.periods.first().outcome)
        assertEquals(listOf(skip), full.activeSkips)
        assertEquals(skipped.remaining, full.remaining)
        val activity = current.history.observeDailyPerformance(today).first().single()
        assertEquals(1, activity.completedHabitCount)
        val ledger = RoomCyclePointsRepository(database, clockOn(today))
        assertEquals(10L, ledger.observe(cycle.id, today).first().balance)

        current.setCompletion(habit.id, monday, false)
        val undone = checkNotNull(skips.observe(habit.id, today).first())
        assertEquals(HabitPeriodOutcome.CONDITIONAL_SUCCESS, undone.periods.first().outcome)
        assertEquals(full.history, undone.history)
        assertEquals(full.remaining, undone.remaining)
        assertFalse(
            current.history.observeDailyPerformance(today).first().any {
                it.date == monday
            }
        )
        assertEquals(0L, ledger.observe(cycle.id, today).first().balance)
    }

    @Test
    fun rejectedOrFailedWriteDoesNotAdvanceThePlanOrObservationAndRetryCommitsOnce() = runTest {
        val wednesday = monday.plusDays(2)
        val current = CompletionStore(database, clockOn(wednesday))
        val habit = current.create(HabitSchedule.Daily, monday)
        val cycle = current.cycle(habit.id)
        var reactions = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            current.events.completions.collect { reactions++ }
        }
        val before = completionTables(database)
        assertRejected(HabitCompletionRejection.FUTURE_DATE) {
            current.setCompletion(habit.id, wednesday.plusDays(1), true)
        }
        assertRejected(HabitCompletionRejection.UNSCHEDULED) {
            current.history.setHabitCompleted(habit.id, wednesday, true)
        }
        assertEquals(before, completionTables(database))

        database.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER reject_interaction BEFORE INSERT ON habit_day_interactions
            BEGIN SELECT RAISE(ABORT, 'after plan materialization'); END
            """.trimIndent()
        )
        val failure = runCatching {
            current.setCompletion(habit.id, wednesday, true)
        }.exceptionOrNull()
        assertTrue(failure is SQLiteException)
        assertEquals(before, completionTables(database))
        assertEquals(0, reactions)
        database.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_interaction")

        List(2) { async { current.setCompletion(habit.id, wednesday, true) } }.awaitAll()
        assertEquals(listOf(wednesday), current.completedDates(habit.id, monday, wednesday))
        val savedCycle = checkNotNull(database.habitCycleDao().getLatestCycle(habit.id)).cycle
        assertEquals(wednesday.toEpochDay(), savedCycle.scheduledThroughEpochDay)
        assertEquals(wednesday.toEpochDay(), database.habitPeriodDao().observedThrough(cycle.id))
        val plannedDays = current.history.observeDailyPerformance(wednesday).first().map { it.date }
        assertEquals(listOf(monday, monday.plusDays(1), wednesday), plannedDays)
        assertEquals(1, reactions)
        val committed = completionTables(database)
        current.setCompletion(habit.id, wednesday, true)
        assertEquals(committed, completionTables(database))
        assertEquals(1, reactions)
    }

    @Test
    fun explicitCycleRejectsStaleOrForeignActionsWithoutChangingTheReplacement() = runTest {
        val first = CompletionStore(database, clockOn(monday))
        val old = first.create(HabitSchedule.Daily, monday)
        val oldCycleId = first.cycle(old.id).id
        first.setCompletion(old.id, monday, true, cycleId = oldCycleId)

        val tuesday = monday.plusDays(1)
        val next = CompletionStore(database, clockOn(tuesday))
        next.habits.archive(old.id, tuesday.atStartOfDay(ZoneOffset.UTC))
        val current = next.create(HabitSchedule.Daily, tuesday)
        val currentCycleId = next.cycle(current.id).id
        next.cycles.pause(current.id, tuesday, cycleId = currentCycleId)
        val before = completionTables(database)

        assertRejected(HabitCompletionRejection.NOT_FOUND) {
            next.setCompletion(current.id, tuesday, true, cycleId = oldCycleId)
        }
        assertRejected(HabitCompletionRejection.NOT_FOUND) {
            next.setCompletion(current.id, tuesday, true, cycleId = current.id)
        }
        assertRejected(HabitCompletionRejection.ARCHIVED) {
            next.setCompletion(old.id, monday, false, cycleId = oldCycleId)
        }
        val pauseError = runCatching {
            next.cycles.pause(current.id, tuesday, cycleId = oldCycleId)
        }.exceptionOrNull() as? HabitOperationException.PauseChangeRejected
        val resumeError = runCatching {
            next.cycles.resume(current.id, tuesday, tuesday, cycleId = oldCycleId)
        }.exceptionOrNull() as? HabitOperationException.PauseChangeRejected
        assertEquals(HabitPauseRejection.INACTIVE_CYCLE, pauseError?.reason)
        assertEquals(HabitPauseRejection.INACTIVE_CYCLE, resumeError?.reason)
        assertEquals(before, completionTables(database))
        assertEquals(HabitCycleStatus.PAUSED, next.cycle(current.id).progressOn(tuesday).status)

        next.cycles.resume(current.id, tuesday, tuesday, cycleId = currentCycleId)
        next.setCompletion(current.id, tuesday, true, cycleId = currentCycleId)
        assertEquals(listOf(monday), next.completedDates(old.id, monday, tuesday))
        assertEquals(listOf(tuesday), next.completedDates(current.id, monday, tuesday))
    }

    private fun clockOn(date: LocalDate): Clock =
        Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    // Raw reads avoid the settlement side effects of the public observers.
    private fun completionTables(db: JivanaDatabase) = listOf(
        "habits", "habit_schedules", "habit_completions", "habit_day_interactions",
        "cycle_schedules", "cycle_completions", "cycle_finalizations",
        "habit_cycle_observations", "habit_periods", "habit_skip_changes",
        "cycle_points_events", "cycle_points_periods", "cycle_points_epochs",
        "failure_effects", "failure_reconciliations"
    ).associateWith { table ->
        db.openHelper.readableDatabase.query("SELECT * FROM $table ORDER BY rowid").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(List(cursor.columnCount) { column -> cursor.getString(column) })
                }
            }
        }
    }

    private inline fun <T> withDatabase(name: String, block: (JivanaDatabase) -> T): T {
        val opened = Room.databaseBuilder(context, JivanaDatabase::class.java, name).build()
        try {
            return block(opened)
        } finally {
            opened.close()
        }
    }

    private suspend fun assertRejected(
        reason: HabitCompletionRejection,
        operation: suspend () -> Unit
    ) {
        val error = runCatching { operation() }.exceptionOrNull()
        assertEquals(reason, (error as? HabitOperationException.CompletionRejected)?.reason)
    }

    private class CompletionStore(database: JivanaDatabase, private val clock: Clock) {
        val events = HabitCompletionEvents()
        val history = RoomHabitHistoryRepository(database, JiveScoringConfig(), events, clock)
        val habits = RoomHabitRepository(database, history, HabitCyclePolicyDefaults.newCycle)
        val cycles = RoomHabitCycleRepository(database, HabitCyclePolicyDefaults.newCycle)
        val setCompletion = SetHabitCompletionUseCase(history)

        suspend fun create(schedule: HabitSchedule, date: LocalDate): Habit =
            CreateHabitUseCase(habits, clock.forFixtureStart(date))
                .createWithSchedule("Habit", "", schedule, startDate = date)

        suspend fun completedDates(id: String, from: LocalDate, through: LocalDate) =
            history.observeCompletedDates(id, from, through).first()

        suspend fun cycle(habitId: String) = checkNotNull(cycles.observeCycle(habitId).first())
    }
}
