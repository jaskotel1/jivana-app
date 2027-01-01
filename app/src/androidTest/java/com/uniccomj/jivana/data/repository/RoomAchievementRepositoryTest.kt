package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementRecord
import com.uniccomj.jivana.domain.model.FailureEffectKind
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.EvaluateAchievements
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomAchievementRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val date = LocalDate.of(2026, 12, 7)
    private val clock = AdjustableClock(Instant.parse("2026-12-07T18:00:00Z"))
    private val time = BusinessTime(clock)
    private val firstKey = AchievementKey(AchievementBadge.FIRST)

    @Test
    fun undoAndRetryReplaceCandidateThenRestartPreservesGrantAndOneOutboxEvent() = runBlocking {
        val name = "achievement-restart"
        context.deleteDatabase(name)
        try {
            open(name).useDatabase { db ->
                val repository = achievements(db)
                val history = history(db)
                val (habit, cycle) = createHabit(db, history)
                history.setCardCompletion(
                    habit,
                    cycle,
                    date,
                    true,
                    clock.instant().atZone(clock.zone)
                )
                assertTrue(repository.firstRecord()!!.homeNotice)
                repository.acknowledgeHomeNotice(listOf(firstKey))
                history.setCardCompletion(
                    habit,
                    cycle,
                    date,
                    false,
                    clock.instant().atZone(clock.zone)
                )
                assertNull(repository.firstRecord())
                history.setCardCompletion(
                    habit,
                    cycle,
                    date,
                    true,
                    clock.instant().atZone(clock.zone)
                )
                assertFalse(repository.firstRecord()!!.homeNotice)
                assertTrue(repository.observeCelebrations().first().isEmpty())
            }
            clock.now = clock.now.plusSeconds(48 * 3600 - 1)
            open(name).useDatabase { db ->
                val repository = achievements(db)
                val before = repository.firstRecord()
                assertNotNull(before)
                assertNull(before!!.earnedAt)
                clock.now = clock.now.plusSeconds(1)
                val a = async { repository.firstRecord() }
                val b = async { achievements(db).firstRecord() }
                assertEquals(clock.now, a.await()?.earnedAt)
                assertEquals(clock.now, b.await()?.earnedAt)
                assertEquals(listOf(firstKey), repository.observeCelebrations().first())
            }
            open(name).useDatabase { db ->
                val repository = achievements(db)
                val habit = db.habitDao().allInCreationOrder().single()
                val cycle = db.habitCycleDao().calendarsInWindow(
                    date.toEpochDay(),
                    date.toEpochDay()
                ).single().cycle.id
                history(db).setHabitCompletedWithSchedule(habit.id, date, false, cycle)
                clock.now = clock.now.minusSeconds(72 * 3600)
                clock.zoneId = ZoneId.of("America/Los_Angeles")
                assertNotNull(repository.firstRecord()?.earnedAt)
                assertEquals(listOf(firstKey), repository.observeCelebrations().first())
                repository.acknowledgeCelebration(firstKey)
                assertTrue(repository.observeCelebrations().first().isEmpty())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun importedClosedHistoryAwardsWithoutHomeOrFutureCelebration() = runBlocking {
        Room.inMemoryDatabaseBuilder(
            context,
            JivanaDatabase::class.java
        ).build().useDatabase { db ->
            val history = history(db)
            val (_, cycle) = createHabit(db, history)
            for (day in 0L..6L) {
                db.openHelper.writableDatabase.execSQL(
                    "INSERT INTO cycle_completions VALUES (?, ?)",
                    arrayOf<Any>(cycle, date.plusDays(day).toEpochDay())
                )
            }
            clock.now = clock.now.plusSeconds(7 * 24 * 3600)
            val repository = achievements(db)
            val badge = checkNotNull(repository.firstRecord())
            assertEquals(clock.now, badge.earnedAt)
            assertFalse(badge.homeNotice)
            assertFalse(badge.newGrant)
            RoomCyclePointsRepository(db, clock).synchronize(cycle, LocalDate.now(clock))
            val daily = repository.observe().first().records.single {
                it.key.badge ==
                    AchievementBadge.DAILY_07
            }
            assertEquals(clock.now, daily.earnedAt)
            assertFalse(daily.newGrant)
            assertTrue(repository.observeCelebrations().first().isEmpty())
        }
    }

    @Test
    fun f3F4PointResetAndArchiveKeepTheSameDurableGrant() = runBlocking {
        Room.inMemoryDatabaseBuilder(
            context,
            JivanaDatabase::class.java
        ).build().useDatabase { db ->
            val history = history(db)
            val (habit, cycle) = createHabit(db, history)
            val repository = achievements(db)
            history.setCardCompletion(habit, cycle, date, true, clock.instant().atZone(clock.zone))
            assertNull(repository.firstRecord()?.earnedAt)
            clock.now = clock.now.plusSeconds(5 * 24 * 3600)
            val earned = checkNotNull(repository.firstRecord()?.earnedAt)
            val today = LocalDate.now(clock)
            val recovery = RoomFailureRecoveryRepository(db, clock).observe(cycle, today).first()
            assertTrue(recovery.projection.hidden)
            assertTrue(recovery.events.any { it.kind == FailureEffectKind.RESET_POINTS })
            RoomCyclePointsRepository(db, clock).reset(cycle, "jiv122-durable-award", today)
            val habits =
                RoomHabitRepository(db, history, HabitCyclePolicyDefaults.newCycle, clock = clock)
            habits.archive(habit, clock.instant().atZone(clock.zone))
            assertEquals(earned, repository.firstRecord()?.earnedAt)
            assertEquals(listOf(firstKey), repository.observeCelebrations().first())
        }
    }

    private inline fun <T> JivanaDatabase.useDatabase(block: (JivanaDatabase) -> T): T = try {
        block(this)
    } finally {
        close()
    }

    private fun open(name: String) =
        Room.databaseBuilder(context, JivanaDatabase::class.java, name).build()

    private fun history(db: JivanaDatabase) =
        RoomHabitHistoryRepository(db, JiveScoringConfig(), HabitCompletionEvents(), clock)

    private fun achievements(db: JivanaDatabase) =
        RoomAchievementRepository(db, time, EvaluateAchievements())

    private suspend fun createHabit(
        db: JivanaDatabase,
        history: RoomHabitHistoryRepository
    ): Pair<String, String> {
        val habits =
            RoomHabitRepository(db, history, HabitCyclePolicyDefaults.newCycle, clock = clock)
        val habit = CreateHabitUseCase(
            habits,
            clock
        ).createWithSchedule("Walk", "", HabitSchedule.Daily)
        val cycle = db.habitCycleDao().calendarsInWindow(
            date.toEpochDay(),
            date.toEpochDay()
        ).single().cycle.id
        return habit.id to cycle
    }

    private suspend fun RoomAchievementRepository.firstRecord(): AchievementRecord? =
        observe().first().records.singleOrNull { it.key == firstKey }

    private class AdjustableClock(var now: Instant, var zoneId: ZoneId = ZoneOffset.UTC) : Clock() {
        override fun instant() = now
        override fun getZone() = zoneId
        override fun withZone(zone: ZoneId) = AdjustableClock(now, zone)
    }
}
