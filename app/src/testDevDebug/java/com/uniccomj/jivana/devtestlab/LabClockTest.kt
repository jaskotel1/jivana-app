package com.uniccomj.jivana.devtestlab

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabClockTest {
    @Test
    fun `zoned views share committed time and transaction-local time`() = runTest {
        val clock = LabClock()
        val utc = clock.withZone(ZoneOffset.UTC)
        val warsaw = ZoneId.of("Europe/Warsaw")
        val initial = LocalDateTime.of(2027, 3, 27, 9, 0).atZone(warsaw)
        val next = initial.plusDays(1)

        clock.publish(initial)
        assertEquals(initial.toInstant(), utc.instant())
        val otherReader = async { utc.instant() }
        clock.at(next) {
            withContext(Dispatchers.Default) {
                assertEquals(next.toInstant(), utc.instant())
                assertEquals(warsaw, clock.zone)
            }
        }
        assertEquals(initial.toInstant(), otherReader.await())
        assertEquals(initial.toInstant(), utc.instant())
        clock.publish(next)
        assertEquals(next.toInstant(), utc.instant())
        assertEquals(ZoneOffset.UTC, utc.zone)
        assertEquals(23L * 3_600, utc.instant().epochSecond - initial.toEpochSecond())
    }

    @Test
    fun `time picker handles missing and repeated local hours`() {
        val warsaw = ZoneId.of("Europe/Warsaw")
        val missing = labTime(LocalDateTime.of(2027, 3, 28, 2, 30), warsaw)
        val repeated = labTime(LocalDateTime.of(2027, 10, 31, 2, 30), warsaw)
        assertEquals(3, missing.hour)
        assertEquals(ZoneOffset.ofHours(2), repeated.offset)
    }
}
