package com.uniccomj.jivana.domain.time

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Serializes clock changes with commands and observations that write business state in LAB. */
class BusinessTime(val clock: Clock, serialized: Boolean = false) {
    private val writes = if (serialized) Mutex() else null
    private val revision = MutableStateFlow(0L)
    val changes = revision.asStateFlow()

    internal fun invalidate() = revision.update { it + 1 }

    suspend fun <T> write(action: suspend () -> T): T =
        if (writes == null) action() else writes.withLock { action() }
}

/** Like a system clock, but resolves the device's current zone on each read. */
internal class DeviceClock(private val fixedZone: ZoneId? = null) : Clock() {
    override fun getZone(): ZoneId = fixedZone ?: ZoneId.systemDefault()
    override fun instant(): Instant = Instant.now()
    override fun withZone(zone: ZoneId): Clock = DeviceClock(zone)
}
