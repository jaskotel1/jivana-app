package com.uniccomj.jivana.data.repository

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeSnapshotRefreshTest {
    @Test
    fun `running clock refreshes at the boundary without a write or caller signal`() = runTest {
        val clock = TestClock { origin.plusMillis(testScheduler.currentTime) }
        val refresh = async {
            clock.awaitHomeSnapshotRefresh(date, ZoneOffset.UTC, origin.plusMillis(125), Channel())
        }
        advanceTimeBy(124)
        runCurrent()
        assertFalse(refresh.isCompleted)
        advanceTimeBy(1)
        runCurrent()
        assertTrue(refresh.isCompleted)
    }

    @Test
    fun `a timer on frozen time waits until a committed clock refresh`() = runTest {
        val clock = TestClock { origin }
        val signals = Channel<Unit>(Channel.CONFLATED)
        val refresh = async {
            clock.awaitHomeSnapshotRefresh(date, ZoneOffset.UTC, origin.plusMillis(50), signals)
        }
        advanceTimeBy(101)
        runCurrent()
        assertFalse(refresh.isCompleted)
        signals.send(Unit)
        runCurrent()
        assertTrue(refresh.isCompleted)
    }

    @Test
    fun `a different local date or zone invalidates the observed boundary`() = runTest {
        val clock = TestClock { origin }
        val deadline = origin.plusSeconds(60)
        withTimeout(1) {
            clock.awaitHomeSnapshotRefresh(date.plusDays(1), ZoneOffset.UTC, deadline)
            clock.awaitHomeSnapshotRefresh(date, ZoneOffset.ofHours(1), deadline)
        }
        assertTrue(testScheduler.currentTime == 0L)
    }

    private class TestClock(
        private val offset: ZoneId = ZoneOffset.UTC,
        private val read: () -> Instant
    ) : Clock() {
        override fun instant() = read()
        override fun getZone() = offset
        override fun withZone(zone: ZoneId) = TestClock(zone, read)
    }

    private companion object {
        val origin: Instant = Instant.parse("2026-01-05T16:59:59Z")
        val date: LocalDate = LocalDate.of(2026, 1, 5)
    }
}
