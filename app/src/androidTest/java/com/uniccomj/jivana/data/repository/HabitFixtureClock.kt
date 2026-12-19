package com.uniccomj.jivana.data.repository

import java.time.Clock
import java.time.LocalDate

internal fun Clock.forFixtureStart(start: LocalDate): Clock = if (LocalDate.now(this) >
    start
) {
    Clock.fixed(start.atStartOfDay(zone).toInstant(), zone)
} else {
    this
}
