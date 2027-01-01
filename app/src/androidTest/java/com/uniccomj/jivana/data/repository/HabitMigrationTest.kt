package com.uniccomj.jivana.data.repository

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.database.JivanaMigrations
import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitPauseRejection
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitMigrationTest {
    @Test
    fun versionOneLegacyHistorySurvivesUpgradeAndDatabaseReopensForCreate() = runTest {
        val databaseName = "habit-migration-test"
        val date = LocalDate.of(2026, 11, 4)
        createLegacyDatabase(databaseName, sourceVersion = 1).apply {
            execSQL(
                "INSERT INTO habit_schedules VALUES ('legacy-no-definition', ${date.toEpochDay()})"
            )
            execSQL(
                "INSERT INTO habit_completions VALUES ('legacy-no-definition', ${date.toEpochDay()})"
            )
            execSQL("INSERT INTO habit_day_interactions VALUES (${date.toEpochDay()})")
            close()
        }
        val database = openMigratedDatabase(databaseName)
        try {
            // Opening runs the production migration and Room's generated schema validation.
            assertEquals(15, database.openHelper.writableDatabase.version)
            database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM habits").use {
                it.moveToFirst()
                assertEquals(0, it.getInt(0))
            }
            val history =
                RoomHabitHistoryRepository(
                    database,
                    JiveScoringConfig(),
                    HabitCompletionEvents(),
                    clockOn(date)
                )
            val repository =
                RoomHabitRepository(database, history, HabitCyclePolicyDefaults.newCycle)
            assertNull(repository.getById("legacy-no-definition"))
            val old = history.observeDailyPerformance(date).first().single()
            assertEquals(1, old.plannedHabitCount)
            assertEquals(1, old.completedHabitCount)
            assertEquals(true, old.activityRecorded)
            CreateHabitUseCase(
                repository,
                Clock.fixed(
                    date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                    ZoneOffset.UTC
                )
            )("New habit", "", DayOfWeek.entries.toSet())
            assertEquals(old, history.observeDailyPerformance(date).first().single())
        } finally {
            database.close()
        }
    }

    @Test
    fun versionTwoKeepsDailyAndLegacyHabitsAndHistoryAfterReopen() = runTest {
        val name = "habit-migration-v2-test"
        val start = LocalDate.of(2026, 11, 2)
        val archivedAt = Instant.parse("2026-11-03T09:00:00Z")
        val cursor = start.plusDays(1)
        createLegacyDatabase(name, sourceVersion = 2).use { fixture ->
            fixture.execSQL(
                "INSERT INTO habits VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    "daily",
                    "Water",
                    "At lunch",
                    127,
                    start.toEpochDay(),
                    archivedAt.toEpochMilli(),
                    cursor.toEpochDay()
                )
            )
            fixture.execSQL(
                "INSERT INTO habits VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    "weekdays",
                    "Run",
                    null,
                    17,
                    start.toEpochDay(),
                    null,
                    cursor.toEpochDay()
                )
            )
            for (id in listOf("daily", "weekdays", "orphan")) {
                fixture.execSQL(
                    "INSERT INTO habit_schedules VALUES (?, ?)",
                    arrayOf<Any>(id, start.toEpochDay())
                )
            }
            for (id in listOf("weekdays", "orphan")) {
                fixture.execSQL(
                    "INSERT INTO habit_completions VALUES (?, ?)",
                    arrayOf<Any>(id, start.toEpochDay())
                )
            }
            fixture.execSQL(
                "INSERT INTO habit_day_interactions VALUES (?)",
                arrayOf(start.toEpochDay())
            )
        }
        val migrated = openMigratedDatabase(name)
        try {
            assertEquals(15, migrated.openHelper.writableDatabase.version)
        } finally {
            migrated.close()
        }

        val reopened = openMigratedDatabase(name)
        try {
            val history = RoomHabitHistoryRepository(
                reopened,
                JiveScoringConfig(),
                HabitCompletionEvents(),
                clockOn(start)
            )
            val repository =
                RoomHabitRepository(reopened, history, HabitCyclePolicyDefaults.newCycle)
            assertEquals(
                Habit("daily", "Water", "At lunch", HabitSchedule.Daily, start, archivedAt),
                repository.getById("daily")
            )
            val weekdays = HabitSchedule.LegacyWeekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
            assertEquals(
                Habit("weekdays", "Run", null, weekdays, start),
                repository.getById("weekdays")
            )
            assertEquals(
                cursor.toEpochDay(),
                reopened.habitDao().getById("weekdays")?.scheduledThroughEpochDay
            )
            assertNull(repository.getById("orphan"))
            val cycles = RoomHabitCycleRepository(reopened, HabitCyclePolicyDefaults.newCycle)
            assertNull(cycles.observeCycle("weekdays").first())
            assertLegacyHistory(reopened, start)

            val end = start.plusWeeks(1)
            val clock = Clock.fixed(end.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)
            val ensure = EnsureHabitSchedulesUseCase(repository, clock)
            ensure()
            ensure()
            val performance = history.observeDailyPerformance(end).first()
            assertEquals(listOf(start, start.plusDays(4), end), performance.map { it.date })
            assertEquals(listOf(3, 1, 1), performance.map { it.plannedHabitCount })
            assertLegacyHistory(reopened, start)
        } finally {
            reopened.close()
        }
    }

    @Test
    fun versionThreePreservesCompletionsAndAllowsWeeklyDatesWithoutPlans() = runTest {
        val name = "habit-migration-v3-test"
        val date = LocalDate.of(2026, 11, 2)
        val epochDay = date.toEpochDay()
        createLegacyDatabase(name, sourceVersion = 3).use { fixture ->
            fixture.execSQL(
                """
                INSERT INTO habits VALUES
                ('daily', 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL),
                ('weekly', 'Swim', NULL, 0, ?, NULL, ?, 'WEEKLY_TARGET', 3)
                """.trimIndent(),
                arrayOf(epochDay, epochDay, epochDay, epochDay)
            )
            for (id in listOf("daily", "orphan")) {
                val args = arrayOf<Any>(id, epochDay)
                fixture.execSQL("INSERT INTO habit_schedules VALUES (?, ?)", args)
                fixture.execSQL(
                    "INSERT INTO habit_completions VALUES (?, ?)",
                    args
                )
            }
            fixture.execSQL("INSERT INTO habit_day_interactions VALUES (?)", arrayOf(epochDay))
        }

        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = openMigratedDatabase(name)
        try {
            assertEquals(15, database.openHelper.writableDatabase.version)
            val history = RoomHabitHistoryRepository(
                database,
                JiveScoringConfig(),
                HabitCompletionEvents(),
                clockOn(date)
            )
            for (id in listOf("daily", "orphan")) {
                val dates = history.observeCompletedDates(id, date, date).first()
                assertEquals(listOf(date), dates)
            }
            val before = history.observeDailyPerformance(date).first()
            assertEquals(2, before.single().plannedHabitCount)
            assertEquals(2, before.single().completedHabitCount)
            assertEquals(true, before.single().activityRecorded)

            history.setHabitCompleted("weekly", date, true)
            val weeklyDates = history.observeCompletedDates("weekly", date, date).first()
            assertEquals(listOf(date), weeklyDates)
            assertEquals(before, history.observeDailyPerformance(date).first())
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun versionFourPreservesWeeklyCompletionsAndStartsAnExistingCycleOnlyOnRequest() = runTest {
        val name = "habit-migration-v4-test"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val start = LocalDate.of(2026, 11, 2)
        val optInDate = start.plusWeeks(2)
        createLegacyDatabase(name, sourceVersion = 4).use { fixture ->
            fixture.execSQL(
                "INSERT INTO habits VALUES ('weekly', 'Swim', NULL, 0, ?, NULL, ?, 'WEEKLY_TARGET', 3)",
                arrayOf(start.toEpochDay(), start.toEpochDay())
            )
            fixture.execSQL(
                "INSERT INTO habit_completions VALUES ('weekly', ?)",
                arrayOf(start.toEpochDay())
            )
        }
        try {
            val saved = withMigratedDatabase(name) { db ->
                val history =
                    RoomHabitHistoryRepository(
                        db,
                        JiveScoringConfig(),
                        HabitCompletionEvents(),
                        clockOn(optInDate)
                    )
                val newPolicy = HabitCyclePolicySnapshot(5, 1)
                val repository = RoomHabitCycleRepository(db, newPolicy)
                assertEquals(15, db.openHelper.writableDatabase.version)
                assertNull(repository.observeCycle("weekly").first())
                history.setHabitCompleted("weekly", start, false)
                assertTrue(
                    history.observeCompletedDates("weekly", start, optInDate).first().isEmpty()
                )
                history.setHabitCompleted("weekly", start, true)
                val starts = List(3) {
                    async { repository.startFirstCycle("weekly", optInDate) }
                }.awaitAll()
                assertEquals(1, starts.toSet().size)
                assertEquals(optInDate, starts.first().startDate)
                assertEquals(newPolicy, starts.first().policy)
                for (completed in listOf(true, false)) {
                    val error = runCatching {
                        history.setHabitCompleted("weekly", start, completed)
                    }.exceptionOrNull()
                    assertEquals(
                        HabitCompletionRejection.BEFORE_START,
                        (error as? HabitOperationException.CompletionRejected)?.reason
                    )
                }
                assertEquals(
                    listOf(start),
                    history.observeCompletedDates("weekly", start, optInDate).first()
                )
                starts.first()
            }
            withMigratedDatabase(name) { db ->
                assertEquals(saved.id, db.habitCycleDao().getLatestCycle("weekly")?.cycle?.id)
                assertEquals(start.toEpochDay(), db.habitDao().getById("weekly")?.startEpochDay)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private inline fun <T> withMigratedDatabase(name: String, block: (JivanaDatabase) -> T): T {
        val database = openMigratedDatabase(name)
        try {
            return block(database)
        } finally {
            database.close()
        }
    }

    @Test
    fun versionFivePreservesCyclePauseCompletionsAndPlansWhileAddingEmptySkipHistory() = runTest {
        val name = "habit-migration-v5-test"
        val date = LocalDate.of(2026, 11, 2)
        val epochDay = date.toEpochDay()
        createLegacyDatabase(name, sourceVersion = 5).use { fixture ->
            fixture.execSQL(
                "INSERT INTO habits VALUES ('daily', 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL)",
                arrayOf(epochDay, epochDay)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycles VALUES ('cycle', 'daily', ?, NULL)",
                arrayOf(epochDay)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_pauses VALUES ('cycle', ?, ?)",
                arrayOf(epochDay + 1, epochDay + 3)
            )
            fixture.execSQL("INSERT INTO habit_schedules VALUES ('daily', ?)", arrayOf(epochDay))
            fixture.execSQL("INSERT INTO habit_completions VALUES ('daily', ?)", arrayOf(epochDay))
            fixture.execSQL("INSERT INTO habit_day_interactions VALUES (?)", arrayOf(epochDay))
        }
        try {
            withMigratedDatabase(name) { db ->
                assertEquals(15, db.openHelper.writableDatabase.version)
                val cycle = checkNotNull(db.habitCycleDao().getLatestCycle("daily"))
                assertEquals("cycle", cycle.cycle.id)
                assertEquals(epochDay, cycle.cycle.startEpochDay)
                assertEquals(epochDay + 1, cycle.pauses.single().startEpochDay)
                assertEquals(epochDay + 3, cycle.pauses.single().resumeEpochDay)
                assertEquals(
                    listOf(epochDay),
                    db.habitPeriodDao().completedDates("daily", Long.MIN_VALUE, Long.MAX_VALUE)
                )
                assertEquals(emptyList<Any>(), db.habitPeriodDao().changes("cycle"))
                assertEquals(emptyList<Any>(), db.habitPeriodDao().periods("cycle"))
                assertNull(db.habitPeriodDao().observedThrough("cycle"))
                db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM cycle_schedules").use {
                    it.moveToFirst()
                    assertEquals(1, it.getInt(0))
                }
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    private fun assertLegacyHistory(database: JivanaDatabase, date: LocalDate) {
        val sqlite = database.openHelper.readableDatabase
        sqlite.query("SELECT habitId, dateEpochDay FROM habit_schedules ORDER BY habitId").use {
            val ids = buildList {
                while (it.moveToNext()) {
                    if (it.getLong(1) == date.toEpochDay()) add(it.getString(0))
                }
            }
            assertEquals(listOf("daily", "orphan", "weekdays"), ids)
        }
        sqlite.query("SELECT habitId, dateEpochDay FROM habit_completions ORDER BY habitId").use {
            val ids = buildList {
                while (it.moveToNext()) {
                    assertEquals(date.toEpochDay(), it.getLong(1))
                    add(it.getString(0))
                }
            }
            assertEquals(listOf("orphan", "weekdays"), ids)
        }
        sqlite.query("SELECT dateEpochDay FROM habit_day_interactions").use {
            assertEquals(1, it.count)
            it.moveToFirst()
            assertEquals(date.toEpochDay(), it.getLong(0))
        }
    }

    @Test
    fun versionSixKeepsSkipAndPeriodRevisionsAndReconstructsPointsOnlyOnExplicitRead() = runTest {
        val name = "habit-migration-v6-points"
        val date = LocalDate.of(2026, 11, 2)
        val day = date.toEpochDay()
        createLegacyDatabase(name, sourceVersion = 6).use { fixture ->
            fixture.execSQL(
                "INSERT INTO habits VALUES ('daily', 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL)",
                arrayOf(day, day)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycles VALUES ('cycle', 'daily', ?, NULL)",
                arrayOf(day)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_pauses VALUES ('cycle', ?, ?)",
                arrayOf(
                    day + 1,
                    day + 3
                )
            )
            fixture.execSQL("INSERT INTO habit_schedules VALUES ('daily', ?)", arrayOf(day))
            fixture.execSQL("INSERT INTO habit_completions VALUES ('daily', ?)", arrayOf(day))
            fixture.execSQL("INSERT INTO habit_day_interactions VALUES (?)", arrayOf(day))
            fixture.execSQL(
                """
                INSERT INTO habit_skip_changes
                (requestId, cycleId, periodEpochDay, unit, dateEpochDay, enabled)
                VALUES ('skip', 'cycle', ?, 1, ?, 1)
                """.trimIndent(),
                arrayOf(day + 3, day + 3)
            )
            fixture.execSQL(
                "INSERT INTO habit_periods VALUES ('cycle', ?, ?, 1, 1, 1, 0, ?, 2)",
                arrayOf(day, day, day + 1)
            )
            fixture.execSQL(
                "INSERT INTO habit_periods VALUES ('cycle', ?, ?, 1, 0, 1, 1, ?, 0)",
                arrayOf(day + 3, day + 3, day + 4)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_observations VALUES ('cycle', ?)",
                arrayOf(day + 4)
            )
        }
        try {
            val saved = withMigratedDatabase(name) { db ->
                assertEquals(15, db.openHelper.writableDatabase.version)
                assertTrue(db.cyclePointsDao().history("cycle").isEmpty())
                assertEquals(0L, db.cyclePointsDao().balance("cycle"))
                assertEquals(listOf(2, 0), db.habitPeriodDao().periods("cycle").map { it.revision })
                assertEquals(1, db.habitPeriodDao().changes("cycle").size)
                assertEquals(1, db.habitCycleDao().getLatestCycle("daily")?.pauses?.size)
                assertEquals(
                    listOf(day),
                    db.habitPeriodDao().completedDates("daily", Long.MIN_VALUE, Long.MAX_VALUE)
                )
                val points = RoomCyclePointsRepository(db, clockOn(date.plusDays(4)))
                    .observe("cycle", date.plusDays(4)).first()
                assertEquals(10L, points.balance)
                assertEquals(2, points.history.size)
                points
            }
            withMigratedDatabase(name) { db ->
                val reopened = RoomCyclePointsRepository(db, clockOn(date.plusDays(4)))
                    .observe("cycle", date.plusDays(4)).first()
                assertEquals(saved, reopened)
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    private fun openMigratedDatabase(name: String): JivanaDatabase = Room.databaseBuilder(
        ApplicationProvider.getApplicationContext(),
        JivanaDatabase::class.java,
        name
    ).addMigrations(
        JivanaMigrations.Migration1To2,
        JivanaMigrations.Migration2To3,
        JivanaMigrations.Migration3To4,
        JivanaMigrations.Migration4To5,
        JivanaMigrations.Migration5To6,
        JivanaMigrations.Migration6To7,
        JivanaMigrations.Migration7To8,
        JivanaMigrations.Migration8To9,
        JivanaMigrations.Migration9To10,
        JivanaMigrations.Migration10To11,
        JivanaMigrations.Migration11To12
    ).build()

    @Test
    fun versionSevenPreservesPointsAndSourceHistoryWhileAddingEmptyFailureAudit() = runTest {
        val name = "habit-migration-v7-failure-recovery"
        val date = LocalDate.of(2026, 11, 2)
        val day = date.toEpochDay()
        createLegacyDatabase(name, sourceVersion = 7).use { fixture ->
            fixture.execSQL(
                "INSERT INTO habits VALUES ('daily', 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL)",
                arrayOf(day, day)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycles VALUES ('cycle', 'daily', ?, NULL)",
                arrayOf(day)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_pauses VALUES ('cycle', ?, ?)",
                arrayOf(
                    day + 1,
                    day + 3
                )
            )
            fixture.execSQL("INSERT INTO habit_schedules VALUES ('daily', ?)", arrayOf(day))
            fixture.execSQL("INSERT INTO habit_completions VALUES ('daily', ?)", arrayOf(day))
            fixture.execSQL("INSERT INTO habit_day_interactions VALUES (?)", arrayOf(day))
            fixture.execSQL(
                """
                INSERT INTO habit_skip_changes
                (requestId, cycleId, periodEpochDay, unit, dateEpochDay, enabled)
                VALUES ('skip', 'cycle', ?, 1, ?, 1)
                """.trimIndent(),
                arrayOf(day + 4, day + 4)
            )
            fixture.execSQL(
                "INSERT INTO habit_periods VALUES ('cycle', ?, ?, 1, 1, 1, 0, ?, 0)",
                arrayOf(day, day, day + 1)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_observations VALUES ('cycle', ?)",
                arrayOf(day + 5)
            )
            fixture.execSQL("INSERT INTO cycle_points_epochs VALUES ('cycle', 0, NULL)")
            fixture.execSQL(
                "INSERT INTO cycle_points_periods VALUES ('cycle', ?, 0, 10, 10, 0)",
                arrayOf(day)
            )
            fixture.execSQL(
                """
                INSERT INTO cycle_points_events
                (id, cycleId, operation, delta, createdAtEpochMillis, epoch,
                 periodEpochDay, sourceRevision, sourceOutcome)
                VALUES ('saved-award', 'cycle', 'AWARD', 10, 12345, 0, ?, 0, 'FULL_SUCCESS')
                """.trimIndent(),
                arrayOf(day)
            )
        }
        try {
            withMigratedDatabase(name) { db ->
                assertEquals(15, db.openHelper.writableDatabase.version)
                assertEquals(10L, db.cyclePointsDao().balance("cycle"))
                assertEquals("saved-award", db.cyclePointsDao().history("cycle").single().id)
                assertEquals(10L, db.cyclePointsDao().period("cycle", day)?.creditedPoints)
                assertEquals(0L, db.cyclePointsDao().epoch("cycle")?.epoch)
                assertEquals(
                    listOf(day),
                    db.habitPeriodDao().completedDates("daily", Long.MIN_VALUE, Long.MAX_VALUE)
                )
                assertEquals(1, db.habitPeriodDao().changes("cycle").size)
                assertEquals(1, db.habitCycleDao().getLatestCycle("daily")?.pauses?.size)
                assertTrue(db.failureRecoveryDao().effects("cycle").isEmpty())
                assertTrue(db.failureRecoveryDao().reconciliations("cycle").isEmpty())
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    @Test
    fun versionEightPinsHistoricalLimitsAndPreservesHistoryBeforeAndAfterReopen() = runTest {
        val name = "habit-migration-v8-policies"
        val day = LocalDate.of(2026, 11, 2).toEpochDay()
        val activeDay = day + 3
        val before = createLegacyDatabase(name, sourceVersion = 8).use { fixture ->
            fixture.execSQL(
                "INSERT INTO habits VALUES ('daily', 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL)",
                arrayOf(day, day)
            )
            fixture.execSQL(
                "INSERT INTO habits VALUES ('archived', 'Walk', NULL, 127, ?, 12345, ?, 'DAILY', NULL)",
                arrayOf(day, day)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycles VALUES ('cycle', 'daily', ?, NULL)",
                arrayOf(day)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycles VALUES ('archive', 'archived', ?, ?)",
                arrayOf(day, day + 1)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_pauses VALUES ('cycle', ?, ?)",
                arrayOf(day + 1, day + 2)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_pauses VALUES ('cycle', ?, NULL)",
                arrayOf(day + 4)
            )
            fixture.execSQL("INSERT INTO habit_schedules VALUES ('daily', ?)", arrayOf(day))
            fixture.execSQL("INSERT INTO habit_completions VALUES ('daily', ?)", arrayOf(day))
            fixture.execSQL("INSERT INTO habit_day_interactions VALUES (?)", arrayOf(day))
            fixture.execSQL(
                """
                INSERT INTO habit_skip_changes
                (requestId, cycleId, periodEpochDay, unit, dateEpochDay, enabled)
                VALUES ('skip', 'cycle', ?, 1, ?, 1), ('undo', 'cycle', ?, 1, ?, 0)
                """.trimIndent(),
                arrayOf(activeDay, activeDay, activeDay, activeDay)
            )
            fixture.execSQL(
                "INSERT INTO habit_periods VALUES ('cycle', ?, ?, 1, 0, 1, 0, ?, 2)",
                arrayOf(activeDay, activeDay, activeDay + 1)
            )
            fixture.execSQL(
                "INSERT INTO habit_periods VALUES ('cycle', ?, ?, 1, 1, 1, 0, ?, 0)",
                arrayOf(day, day, day + 1)
            )
            fixture.execSQL(
                "INSERT INTO habit_cycle_observations VALUES ('cycle', ?)",
                arrayOf(day + 5)
            )
            fixture.execSQL(
                "INSERT INTO cycle_points_epochs VALUES ('cycle', 1, ?)",
                arrayOf(activeDay)
            )
            fixture.execSQL(
                "INSERT INTO cycle_points_periods VALUES ('cycle', ?, 0, 10, 10, 0)",
                arrayOf(day)
            )
            fixture.execSQL(
                """
                INSERT INTO cycle_points_events
                (id, cycleId, operation, delta, createdAtEpochMillis, epoch)
                VALUES ('reset', 'cycle', 'RESET', -10, 12345, 1)
                """.trimIndent()
            )
            fixture.execSQL(
                "INSERT INTO failure_effects VALUES ('hide', 'cycle', 'HIDE', ?, 2, 12345, ?, ?)",
                arrayOf(activeDay, day, activeDay)
            )
            fixture.execSQL(
                """
                INSERT INTO failure_reconciliations
                (cycleId, signature, sourceHistory, createdAtEpochMillis,
                 consecutiveFailures, hidden, activeEffectIds)
                VALUES ('cycle', 'signature', 'history', 12345, 4, 1, 'hide')
                """.trimIndent()
            )
            policyMigrationHistory { fixture.rawQuery(it, null) }
        }
        try {
            repeat(2) {
                withMigratedDatabase(name) { db ->
                    val sql = db.openHelper.writableDatabase
                    assertEquals(15, sql.version)
                    assertEquals(
                        before,
                        policyMigrationHistory(cycleOwned = true) {
                            sql.query(it)
                        }
                    )
                    sql.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
                    val repository = RoomHabitCycleRepository(db, HabitCyclePolicySnapshot(5, 1))
                    val active = checkNotNull(repository.observeCycle("daily").first())
                    val archived = checkNotNull(repository.observeCycle("archived").first())
                    val historical = HabitCyclePolicySnapshot(3, 2)
                    assertEquals(historical, active.policy)
                    assertEquals(historical, archived.policy)
                    val date = LocalDate.ofEpochDay(day + 5)
                    assertEquals(active, repository.startFirstCycle("daily", date))
                    assertEquals(
                        before,
                        policyMigrationHistory(cycleOwned = true) {
                            sql.query(it)
                        }
                    )
                }
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    private fun policyMigrationHistory(
        cycleOwned: Boolean = false,
        query: (String) -> Cursor
    ): List<List<List<String?>>> {
        val cycle =
            "SELECT id, habitId, startEpochDay, archivedEpochDay FROM habit_cycles ORDER BY id"
        val tables = listOf(
            "habit_cycle_pauses", "habit_schedules", "habit_completions",
            "habit_day_interactions", "habit_skip_changes", "habit_periods",
            "habit_cycle_observations", "cycle_points_epochs", "cycle_points_periods",
            "cycle_points_events", "failure_effects", "failure_reconciliations"
        )
        val selects = tables.map {
            if (it == "habit_schedules" || it == "habit_completions") {
                historySql(it, cycleOwned)
            } else {
                "SELECT * FROM $it ORDER BY rowid"
            }
        }
        // Compare every original habit column. The v11 fixture separately verifies the new order.
        val habits = "SELECT id, name, description, scheduledDaysMask, startEpochDay, " +
            "archivedAtEpochMillis, scheduledThroughEpochDay, scheduleType, weeklyTarget " +
            "FROM habits ORDER BY rowid"
        return (listOf(cycle, habits) + selects).map { select ->
            query(select).use { cursor ->
                List(cursor.count) {
                    check(cursor.moveToNext())
                    List(cursor.columnCount) { column -> cursor.getString(column) }
                }
            }
        }
    }

    @Test
    fun versionNineMovesOnlyProvenDatesAndPreservesLegacyCollisionAcrossReopen() = runTest {
        val name = "habit-migration-v9-cycle-identity"
        val start = LocalDate.of(2026, 1, 5)
        val day = start.toEpochDay()
        val disputedDay = day + 60
        val before = createLegacyDatabase(name, sourceVersion = 9).use { fixture ->
            fixture.execSQL(
                "INSERT INTO habits VALUES ('daily', 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL)",
                arrayOf(day, disputedDay)
            )
            fixture.execSQL(
                """
                INSERT INTO habit_cycles (id,habitId,startEpochDay,skipLimit,pauseStartLimit)
                VALUES ('cycle', 'daily', ?, 5, 1)
                """.trimIndent(),
                arrayOf(day)
            )
            for (entry in listOf(day, disputedDay)) {
                fixture.execSQL("INSERT INTO habit_schedules VALUES ('daily', ?)", arrayOf(entry))
                fixture.execSQL("INSERT INTO habit_completions VALUES ('daily', ?)", arrayOf(entry))
            }
            policyMigrationHistory { fixture.rawQuery(it, null) }
        }
        try {
            repeat(2) {
                withMigratedDatabase(name) { db ->
                    val sql = db.openHelper.writableDatabase
                    assertEquals(15, sql.version)
                    assertEquals(
                        before,
                        policyMigrationHistory(cycleOwned = true) {
                            sql.query(it)
                        }
                    )
                    assertEquals(listOf(day), db.habitHistoryDao().cycleCompletedDays("cycle"))
                    assertTrue(db.habitHistoryDao().hasPlannedDate("daily", disputedDay))
                    sql.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
                }
            }
            withMigratedDatabase(name) { db ->
                val today = start.plusDays(60)
                val clock = clockOn(today)
                val cycles =
                    RoomHabitCycleRepository(db, HabitCyclePolicySnapshot(3, 2), clock = clock)
                assertEquals(1, cycles.readCycleResult("cycle")?.summary?.completionDates?.size)
                val next = cycles.continueHabit("daily", "cycle", today, "migration-continuation")
                val history =
                    RoomHabitHistoryRepository(
                        db,
                        JiveScoringConfig(),
                        HabitCompletionEvents(),
                        clock
                    )
                val nextDates = history.observeCycleCompletedDates(next.id, start, today)
                val legacyDates = history.observeLegacyCompletedDates("daily", start, today)
                assertTrue(nextDates.first().isEmpty())
                assertEquals(listOf(today), legacyDates.first())
                history.setHabitCompletedWithSchedule("daily", today, true, next.id)
                assertEquals(listOf(today), nextDates.first())
                history.setHabitCompletedWithSchedule("daily", today, false, next.id)
                assertTrue(nextDates.first().isEmpty())
                assertEquals(listOf(today), legacyDates.first())
                assertTrue(db.habitHistoryDao().hasPlannedDate("daily", disputedDay))
                assertEquals(
                    listOf(start),
                    history.observeCycleCompletedDates("cycle", start, today).first()
                )
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    @Test
    fun versionNineKeepsPlannedFrontierAndRejectsPauseAfterClockRollbackAcrossReopen() = runTest {
        val name = "habit-migration-v9-planned-frontier"
        val start = LocalDate.of(2026, 1, 5)
        val frontier = start.plusDays(6)
        createV9Plans(name, start, frontier)
        try {
            repeat(2) {
                withMigratedDatabase(name) { db ->
                    val cycle = checkNotNull(db.habitCycleDao().getById("cycle")).cycle
                    assertEquals(frontier.toEpochDay(), cycle.scheduledThroughEpochDay)
                    assertNull(db.habitPeriodDao().observedThrough("cycle"))
                    assertTrue(db.habitHistoryDao().cycleCompletedDays("cycle").isEmpty())
                    assertTrue(db.habitHistoryDao().hasCyclePlan("cycle", frontier.toEpochDay()))
                    val rolledBack = frontier.minusDays(2)
                    val repo = RoomHabitCycleRepository(
                        db,
                        HabitCyclePolicySnapshot(5, 1),
                        clock = clockOn(rolledBack)
                    )
                    val failure = runCatching { repo.pause("daily", rolledBack, "cycle") }
                        .exceptionOrNull() as? HabitOperationException.PauseChangeRejected
                    assertEquals(HabitPauseRejection.DATE_CONFLICT, failure?.reason)
                    assertTrue(checkNotNull(db.habitCycleDao().getById("cycle")).pauses.isEmpty())
                    assertNull(db.habitPeriodDao().observedThrough("cycle"))
                }
            }
            withMigratedDatabase(name) { db ->
                val repo = RoomHabitCycleRepository(
                    db,
                    HabitCyclePolicySnapshot(5, 1),
                    clock = clockOn(frontier)
                )
                repo.pause("daily", frontier, "cycle")
                assertEquals(
                    frontier.toEpochDay(),
                    checkNotNull(db.habitCycleDao().getById("cycle")).pauses.single().startEpochDay
                )
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    @Test
    fun versionNineResumeRestoresPlansAlreadyMaterializedBehindTheMigratedCursor() = runTest {
        val name = "habit-migration-v9-paused-plans"
        val start = LocalDate.of(2026, 1, 5)
        val frontier = start.plusDays(6)
        val pause = start.plusDays(2)
        val resume = start.plusDays(4)
        createV9Plans(name, start, frontier, pause)
        try {
            withMigratedDatabase(name) { db ->
                val history = db.habitHistoryDao()
                assertFalse(history.hasCyclePlan("cycle", frontier.toEpochDay()))
                val repo = RoomHabitCycleRepository(
                    db,
                    HabitCyclePolicySnapshot(5, 1),
                    clock = clockOn(resume)
                )
                repo.resume("daily", pause, resume, "cycle")
                assertFalse(history.hasCyclePlan("cycle", pause.toEpochDay()))
                assertTrue(history.hasCyclePlan("cycle", resume.toEpochDay()))
                assertTrue(history.hasCyclePlan("cycle", frontier.toEpochDay()))
                val activity = history.observeDailyPerformance(
                    frontier.toEpochDay(),
                    frontier.toEpochDay()
                ).first().single()
                assertEquals(1, activity.plannedHabitCount)
            }
            withMigratedDatabase(name) { db ->
                assertTrue(db.habitHistoryDao().hasCyclePlan("cycle", frontier.toEpochDay()))
                assertEquals(
                    resume.toEpochDay(),
                    checkNotNull(db.habitCycleDao().getById("cycle")).pauses.single().resumeEpochDay
                )
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    private fun createV9Plans(
        name: String,
        start: LocalDate,
        frontier: LocalDate,
        pause: LocalDate? = null
    ) {
        createLegacyDatabase(name, sourceVersion = 9).use { fixture ->
            val day = start.toEpochDay()
            val cursor = frontier.toEpochDay()
            fixture.execSQL(
                "INSERT INTO habits VALUES ('daily', 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL)",
                arrayOf(day, cursor)
            )
            fixture.execSQL(
                """
                INSERT INTO habit_cycles (id,habitId,startEpochDay,skipLimit,pauseStartLimit)
                VALUES ('cycle', 'daily', ?, 5, 1)
                """.trimIndent(),
                arrayOf(day)
            )
            for (entry in day..cursor) {
                fixture.execSQL("INSERT INTO habit_schedules VALUES ('daily', ?)", arrayOf(entry))
            }
            if (pause != null) {
                fixture.execSQL(
                    "INSERT INTO habit_cycle_pauses VALUES ('cycle', ?, NULL)",
                    arrayOf(pause.toEpochDay())
                )
            }
        }
    }

    @Test
    fun versionTenBackfillsArchivedCalendarsOnceWithoutChangingHistoryAcrossReopen() = runTest {
        val name = "habit-migration-v10-capacity"
        val start = LocalDate.of(2026, 1, 5)
        val end = start.plusDays(59)
        val today = start.plusDays(60)
        val before = createLegacyDatabase(name, sourceVersion = 10).use { fixture ->
            for ((id, firstDay) in listOf("earlier" to start, "overlap" to start.plusDays(40))) {
                fixture.execSQL(
                    "INSERT INTO habits VALUES (?, 'Read', NULL, 127, ?, 123, ?, 'DAILY', NULL)",
                    arrayOf<Any>(id, firstDay.toEpochDay(), end.toEpochDay())
                )
                fixture.execSQL(
                    """
                    INSERT INTO habit_cycles (
                        id,habitId,startEpochDay,skipLimit,pauseStartLimit,archivedEpochDay,
                        closedThroughEpochDay,scheduleType,scheduledDaysMask
                    ) VALUES (?, ?, ?, 3, 2, ?, ?, 'DAILY', 127)
                    """.trimIndent(),
                    arrayOf<Any>(
                        "cycle-$id",
                        id,
                        firstDay.toEpochDay(),
                        end.toEpochDay(),
                        end.toEpochDay()
                    )
                )
            }
            fixture.execSQL(
                "INSERT INTO cycle_completions VALUES ('cycle-earlier', ?)",
                arrayOf(start.toEpochDay())
            )
            fixture.execSQL(
                "INSERT INTO habit_completions VALUES ('orphan', ?)",
                arrayOf(start.minusDays(1).toEpochDay())
            )
            policyMigrationHistory(cycleOwned = true) { fixture.rawQuery(it, null) }
        }
        val policy = HabitCapacityPolicy()
        try {
            repeat(3) { opening ->
                withMigratedDatabase(name) { db ->
                    val sql = db.openHelper.writableDatabase
                    assertEquals(15, sql.version)
                    val repository = RoomHabitCapacityRepository(
                        db,
                        clockOn(today),
                        policy,
                        HabitCapacityAvailability()
                    )
                    val state = repository.refresh()
                    assertEquals(60L, state.qualifyingDays)
                    assertEquals(2, state.grantedSlots)
                    assertEquals(0, state.occupiedSlots)
                    if (opening < 2) {
                        val grant = state.pendingGrants.single()
                        assertEquals(1L, grant.id.thresholdNumber)
                        assertEquals(end, grant.qualifyingDate)
                        if (opening == 1) repository.acknowledgePresented(setOf(grant.id))
                    } else {
                        assertTrue(state.pendingGrants.isEmpty())
                    }
                    assertEquals(
                        before,
                        policyMigrationHistory(cycleOwned = true) {
                            sql.query(it)
                        }
                    )
                    sql.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
                }
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    @Test
    fun versionElevenAssignsStableOrderWithoutInventingReturnEvidenceAcrossReopen() = runTest {
        val name = "habit-migration-v11-creation-order"
        val start = LocalDate.of(2026, 1, 5)
        try {
            createLegacyDatabase(name, sourceVersion = 11).use { fixture ->
                listOf("later" to 4L, "b" to 0L, "a" to 0L).forEach { (id, offset) ->
                    val date = start.plusDays(offset).toEpochDay()
                    fixture.execSQL(
                        "INSERT INTO habits VALUES (?, 'Read', NULL, 127, ?, NULL, ?, 'DAILY', NULL)",
                        arrayOf<Any>(id, date, date)
                    )
                }
            }
            repeat(2) { opening ->
                withMigratedDatabase(name) { db ->
                    val habits = db.habitDao().getActiveInCreationOrder()
                    assertEquals(
                        if (opening ==
                            0
                        ) {
                            listOf("a", "b", "later")
                        } else {
                            listOf("a", "later")
                        },
                        habits.map { it.id }
                    )
                    assertEquals(
                        if (opening ==
                            0
                        ) {
                            listOf(1L, 2L, 3L)
                        } else {
                            listOf(1L, 3L)
                        },
                        habits.map { it.creationOrder }
                    )
                    assertEquals(null, db.jiveReturnDao().latest())
                    val sql = db.openHelper.writableDatabase
                    assertEquals(15, sql.version)
                    sql.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
                    if (opening == 0) db.habitDao().archive("b", 123L)
                }
                if (opening == 0) {
                    // Inspect the same row after reopening, including archived source data.
                    withMigratedDatabase(name) { db ->
                        assertEquals(2L, db.habitDao().getById("b")?.creationOrder)
                    }
                }
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    private fun historySql(table: String, cycleOwned: Boolean): String {
        val legacy = "SELECT habitId, dateEpochDay FROM $table"
        if (!cycleOwned) return "$legacy ORDER BY habitId, dateEpochDay"
        val owned = table.replace("habit_", "cycle_")
        return "$legacy UNION ALL SELECT habitId, dateEpochDay FROM $owned " +
            "JOIN habit_cycles ON id = cycleId ORDER BY habitId, dateEpochDay"
    }

    @Test
    fun versionThirteenKeepsFinalizedResultAndAddsOneRatingAcrossReopen() = runTest {
        val name = "habit-migration-v13-cycle-rating"
        val start = LocalDate.of(2026, 1, 5)
        val end = start.plusDays(59)
        try {
            createLegacyDatabase(name, sourceVersion = 13).use { fixture ->
                fixture.execSQL(
                    "INSERT INTO habits (id, name, scheduledDaysMask, startEpochDay, " +
                        "scheduledThroughEpochDay, scheduleType, creationOrder) " +
                        "VALUES ('habit', 'Read', 127, ?, ?, 'DAILY', 1)",
                    arrayOf<Any>(start.toEpochDay(), end.toEpochDay())
                )
                fixture.execSQL(
                    "INSERT INTO habit_cycles (id, habitId, startEpochDay, scheduleType, " +
                        "closedThroughEpochDay) VALUES ('cycle', 'habit', ?, 'DAILY', ?)",
                    arrayOf<Any>(start.toEpochDay(), end.toEpochDay())
                )
                fixture.execSQL(
                    "INSERT INTO cycle_finalizations VALUES ('cycle', ?, 1, 40)",
                    arrayOf<Any>(end.toEpochDay())
                )
            }
            val clock = clockOn(end.plusDays(1))
            val policy = HabitCyclePolicySnapshot(3, 2)
            withMigratedDatabase(name) { db ->
                val cycles = RoomHabitCycleRepository(db, policy, clock = clock)
                assertEquals(40L, cycles.readCycleResult("cycle")?.summary?.finalBalance)
                assertEquals(null, cycles.readCycleResult("cycle")?.easeRating)
                cycles.saveEaseRating("habit", "cycle", CycleEaseRating.EASY)
            }
            withMigratedDatabase(name) { db ->
                val cycles = RoomHabitCycleRepository(db, policy, clock = clock)
                assertEquals(CycleEaseRating.EASY, cycles.readCycleResult("cycle")?.easeRating)
                assertEquals(end, cycles.readCycleResult("cycle")?.summary?.lastActiveDate)
                db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use {
                    assertEquals(0, it.count)
                }
            }
        } finally {
            ApplicationProvider.getApplicationContext<Context>().deleteDatabase(name)
        }
    }

    private fun clockOn(date: LocalDate): Clock =
        Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    @Test
    fun migrationFromFourteenPreservesHistoryAndCreatesAnEmptyAchievementVault() = runTest {
        val name = "achievement-migration-v14"
        val date = LocalDate.of(2026, 12, 4)
        createLegacyDatabase(name, sourceVersion = 14).use { fixture ->
            fixture.execSQL("INSERT INTO habit_schedules VALUES ('legacy', ${date.toEpochDay()})")
            fixture.execSQL("INSERT INTO habit_completions VALUES ('legacy', ${date.toEpochDay()})")
        }
        val db = openMigratedDatabase(name)
        try {
            val sqlite = db.openHelper.writableDatabase
            assertEquals(15, sqlite.version)
            sqlite.query("SELECT COUNT(*) FROM habit_completions").use {
                assertTrue(it.moveToFirst())
                assertEquals(1, it.getInt(0))
            }
            assertTrue(db.achievementDao().records("local").isEmpty())
        } finally {
            db.close()
        }
    }

    private fun createLegacyDatabase(name: String, sourceVersion: Int): SQLiteDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(name) // This name belongs exclusively to the migration fixture.
        val file = context.getDatabasePath(name)
        file.parentFile!!.mkdirs()
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val schema = assets.open("${JivanaDatabase::class.java.canonicalName}/$sourceVersion.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        return SQLiteDatabase.openOrCreateDatabase(file, null).apply {
            val entities = schema.getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                execSQL(
                    entity.getString(
                        "createSql"
                    ).replace("\u0024{TABLE_NAME}", entity.getString("tableName"))
                )
                val indices = entity.optJSONArray("indices") ?: JSONArray()
                for (indexPosition in 0 until indices.length()) {
                    execSQL(
                        indices.getJSONObject(indexPosition).getString("createSql")
                            .replace("\u0024{TABLE_NAME}", entity.getString("tableName"))
                    )
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (index in 0 until setup.length()) execSQL(setup.getString(index))
            version = sourceVersion
        }
    }
}
