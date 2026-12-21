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
    fun `rewind between evaluation and waiting refreshes without a signal`() = runTest {
        val evaluatedAt = date.atTime(22, 0).atZone(ZoneOffset.UTC)
        val now = date.atTime(17, 0).toInstant(ZoneOffset.UTC)
        val midnight = date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC)
        val clock = TestClock { now }
        withTimeout(1) {
            clock.awaitHomeSnapshotRefresh(evaluatedAt, midnight, Channel())
        }
        assertTrue(testScheduler.currentTime == 0L)
    }

    @Test
    fun `running clock refreshes at the boundary without a write or caller signal`() = runTest {
        val clock = TestClock { origin.plusMillis(testScheduler.currentTime) }
        val refresh = async {
            clock.awaitHomeSnapshotRefresh(evaluatedAt, origin.plusMillis(125), Channel())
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
            clock.awaitHomeSnapshotRefresh(evaluatedAt, origin.plusMillis(50), signals)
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
            clock.awaitHomeSnapshotRefresh(evaluatedAt.minusDays(1), deadline)
            val anotherZone = evaluatedAt.withZoneSameInstant(ZoneOffset.ofHours(1))
            clock.awaitHomeSnapshotRefresh(anotherZone, deadline)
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
        val evaluatedAt = origin.atZone(ZoneOffset.UTC)
        val date: LocalDate = LocalDate.of(2026, 1, 5)
    }
}
