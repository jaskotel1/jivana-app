package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.dao.AchievementDao
import com.uniccomj.jivana.data.local.dao.HabitCycleDao
import com.uniccomj.jivana.data.local.dao.HabitDao
import com.uniccomj.jivana.data.local.dao.HabitHistoryDao
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HabitCompletionEventsTest {
    @AfterEach
    fun releaseTransactionMock() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun `only successful new completions notify listeners`() = runTest {
        val dao = mockk<HabitHistoryDao>()
        val database = mockk<JivanaDatabase>()
        every { database.habitHistoryDao() } returns dao
        every { database.achievementDao() } returns mockk<AchievementDao>(relaxUnitFun = true)
        val cycles = mockk<HabitCycleDao>()
        val habits = mockk<HabitDao>()
        every { database.habitCycleDao() } returns cycles
        every { database.habitDao() } returns habits
        coEvery { cycles.countForHabit(any()) } returns 0
        coEvery { cycles.getLatestCycle(any()) } returns null
        coEvery { habits.getById("habit") } returns null
        coEvery { dao.hasPlannedDate(eq("habit"), any()) } returns true
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { database.withTransaction(any<suspend () -> Boolean>()) } coAnswers {
            secondArg<suspend () -> Boolean>().invoke()
        }
        val events = HabitCompletionEvents()
        val date = LocalDate.of(2026, 11, 5)
        val clock = Clock.fixed(date.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)
        val repository = RoomHabitHistoryRepository(database, JiveScoringConfig(), events, clock)
        var completions = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            events.completions.collect { completions++ }
        }
        coEvery { dao.writeHabitCompletion("habit", date.toEpochDay(), true) } returnsMany
            listOf(true, false)
        coEvery { dao.writeHabitCompletion("habit", date.toEpochDay(), false) } returns true

        repository.setHabitCompleted("habit", date, true)
        repository.setHabitCompleted("habit", date, true)
        repository.setHabitCompleted("habit", date, false)
        assertEquals(1, completions)

        coEvery { dao.writeHabitCompletion("habit", date.toEpochDay(), true) } throws
            IOException("Write failed")
        var failed = false
        try {
            repository.setHabitCompleted("habit", date, true)
        } catch (_: IOException) {
            failed = true
        }
        assertEquals(true, failed)
        assertEquals(1, completions)
    }
}
