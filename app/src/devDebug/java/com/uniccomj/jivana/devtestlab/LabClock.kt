package com.uniccomj.jivana.devtestlab

import com.uniccomj.jivana.domain.time.DeviceClock
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.withContext

/** Zoned views share the same frozen instant and any transaction-local override. */
internal class LabClock private constructor(
    private val source: Source,
    private val fixedZone: ZoneId?
) : Clock() {
    constructor() : this(Source(), null)

    private class Source {
        val device = DeviceClock()
        val transaction = ThreadLocal<ZonedDateTime?>()

        @Volatile
        var committed: ZonedDateTime? = null
    }

    private fun current(): ZonedDateTime? = source.transaction.get() ?: source.committed

    override fun getZone(): ZoneId = fixedZone ?: current()?.zone ?: source.device.zone
    override fun instant(): Instant = current()?.toInstant() ?: source.device.instant()
    override fun withZone(zone: ZoneId): Clock = LabClock(source, zone)

    fun reading(): ZonedDateTime = current() ?: ZonedDateTime.now(source.device)

    fun publish(value: ZonedDateTime?) {
        source.committed = value
    }

    // Even returning to device time settles one coherent instant in this transaction.
    suspend fun <T> at(value: ZonedDateTime, action: suspend () -> T): T =
        withContext(source.transaction.asContextElement(value)) { action() }
}

/** Move a nonexistent local time forward across the gap and prefer the earlier offset in overlaps. */
internal fun labTime(local: LocalDateTime, zone: ZoneId): ZonedDateTime = local.atZone(zone)
