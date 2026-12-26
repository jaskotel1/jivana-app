package com.uniccomj.jivana.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.HabitEntity
import com.uniccomj.jivana.data.local.entity.HabitScheduleType
import com.uniccomj.jivana.data.local.entity.OnboardingEntity
import com.uniccomj.jivana.domain.model.OnboardingProgress.Finished
import com.uniccomj.jivana.domain.model.OnboardingProgress.Reading
import com.uniccomj.jivana.domain.model.OnboardingStep
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoomOnboardingRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun reopeningDatabaseResumesEachStepAndKeepsTerminalCompletion() = runTest {
        val name = "onboarding-${UUID.randomUUID()}.db"
        try {
            var expected = Reading(OnboardingStep.WELCOME)
            for (step in OnboardingStep.entries) {
                Room.databaseBuilder(
                    context,
                    JivanaDatabase::class.java,
                    name
                ).build().useDatabase { db ->
                    val store = RoomOnboardingRepository(db) { false }
                    assertEquals(expected, store.initialize())
                    assertEquals(Reading(step), store.save(expected, Reading(step)))
                    expected = Reading(step)
                }
            }
            Room.databaseBuilder(
                context,
                JivanaDatabase::class.java,
                name
            ).build().useDatabase { db ->
                val store = RoomOnboardingRepository(db) { false }
                val prev = Reading(OnboardingStep.SUPPORT)
                assertEquals(prev, store.save(expected, prev))
                assertEquals(prev, store.initialize())
                assertEquals(expected, store.save(prev, expected))
                assertEquals(Finished.VIEWED, store.save(expected, Finished.VIEWED))
            }
            Room.databaseBuilder(
                context,
                JivanaDatabase::class.java,
                name
            ).build().useDatabase { db ->
                val store = RoomOnboardingRepository(db) { false }
                assertEquals(Finished.VIEWED, store.initialize())
                assertEquals(Finished.VIEWED, store.save(expected, Finished.SKIPPED))
                assertEquals(0, db.habitDao().countActive())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun archivedAndFutureHabitsQualifyAsPriorUse() = runTest {
        for ((key, archivedAt) in listOf("archived" to 123L, "scheduled" to null)) {
            memoryDatabase().useDatabase { db ->
                db.habitDao().insert(
                    HabitEntity(
                        id = key,
                        name = "Read",
                        description = null,
                        scheduledDaysMask = 127,
                        startEpochDay = 40_000,
                        archivedAtEpochMillis = archivedAt,
                        scheduledThroughEpochDay = 40_000,
                        scheduleType = HabitScheduleType.DAILY,
                        weeklyTarget = null
                    )
                )
                val store = RoomOnboardingRepository(db) { false }
                assertEquals(Finished.SKIPPED_ON_UPGRADE, store.initialize())
                assertEquals(archivedAt, db.habitDao().getById(key)?.archivedAtEpochMillis)
                assertEquals("Read", db.habitDao().getById(key)?.name)
            }
        }
    }

    @Test
    fun onlyHistoryOrAValidPriorSelectionAlsoQualifiesAsPriorUse() = runTest {
        memoryDatabase().useDatabase { db ->
            db.openHelper.writableDatabase.execSQL(
                "INSERT INTO habit_completions VALUES ('legacy', 20000)"
            )
            val store = RoomOnboardingRepository(db) { false }
            assertEquals(Finished.SKIPPED_ON_UPGRADE, store.initialize())
            assertNull(db.habitDao().getById("legacy"))
        }
        memoryDatabase().useDatabase { db ->
            val store = RoomOnboardingRepository(db) { true }
            assertEquals(Finished.SKIPPED_ON_UPGRADE, store.initialize())
        }
    }

    @Test
    fun invalidSavedStepFallsBackToWelcomeOnlyWithoutPriorUse() = runTest {
        memoryDatabase().useDatabase { db ->
            db.onboardingDao().write(OnboardingEntity(step = 9, outcome = null))
            val store = RoomOnboardingRepository(db) { false }
            assertEquals(Reading(OnboardingStep.WELCOME), store.initialize())
            assertEquals(
                Finished.SKIPPED,
                store.save(Reading(OnboardingStep.WELCOME), Finished.SKIPPED)
            )
            assertEquals(Finished.SKIPPED, store.initialize())
        }
        memoryDatabase().useDatabase { db ->
            db.onboardingDao().write(OnboardingEntity(step = 9, outcome = null))
            val store = RoomOnboardingRepository(db) { true }
            assertEquals(Finished.SKIPPED_ON_UPGRADE, store.initialize())
        }
    }

    @Test
    fun storageFailureCannotAdvanceAndTheSameWriteCanBeRetried() = runTest {
        memoryDatabase().useDatabase { db ->
            val store = RoomOnboardingRepository(db) { false }
            val first = Reading(OnboardingStep.WELCOME)
            val second = Reading(OnboardingStep.RHYTHM)
            assertEquals(first, store.initialize())
            val sql = db.openHelper.writableDatabase
            sql.execSQL(
                """
                CREATE TRIGGER reject_progress_update BEFORE UPDATE ON onboarding
                BEGIN SELECT RAISE(ABORT, 'onboarding test write failure'); END
                """
            )
            val failure = runCatching { store.save(first, second) }.exceptionOrNull()
            assertEquals(SQLiteConstraintException::class.java, failure?.javaClass)
            assertEquals(first, store.initialize())
            sql.execSQL("DROP TRIGGER reject_progress_update")
            assertEquals(second, store.save(first, second))
        }
    }

    private inline fun JivanaDatabase.useDatabase(block: (JivanaDatabase) -> Unit) {
        try {
            block(this)
        } finally {
            close()
        }
    }

    private fun memoryDatabase() =
        Room.inMemoryDatabaseBuilder(context, JivanaDatabase::class.java).build()
}
