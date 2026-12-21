package com.uniccomj.jivana.data.repository

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select

/** Recheck the business clock after a delay so a frozen clock cannot cross a boundary. */
@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun Clock.awaitHomeSnapshotRefresh(
    evaluatedAt: ZonedDateTime,
    refreshAt: Instant,
    signals: ReceiveChannel<Unit>? = null
) {
    val observedZone = evaluatedAt.zone
    val observedDate = evaluatedAt.toLocalDate()
    var previous = evaluatedAt.toInstant()
    while (true) {
        val now = instant()
        val clockChanged = now < previous || zone != observedZone
        val dateChanged = now.atZone(observedZone).toLocalDate() != observedDate
        if (now >= refreshAt || clockChanged || dateChanged) return
        val remaining = Duration.between(now, refreshAt).toMillis()
            .coerceIn(1, MaximumClockCheckMillis)
        if (signals == null) {
            delay(remaining)
        } else {
            val signalled = select {
                signals.onReceive { true }
                onTimeout(remaining) { false }
            }
            if (signalled) return
        }
        previous = now
    }
}

private const val MaximumClockCheckMillis = 60_000L
