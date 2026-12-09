package com.uniccomj.jivana.data.mapper

import com.uniccomj.jivana.data.local.entity.CyclePointsEventEntity
import com.uniccomj.jivana.domain.model.CyclePointsEvent
import com.uniccomj.jivana.domain.model.HabitPeriodId
import java.time.Instant
import java.time.LocalDate

fun CyclePointsEventEntity.toDomain() = CyclePointsEvent(
    id = id,
    cycleId = cycleId,
    operation = operation,
    delta = delta,
    createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
    periodId = periodEpochDay?.let { HabitPeriodId(cycleId, LocalDate.ofEpochDay(it)) },
    sourceRevision = sourceRevision,
    sourceOutcome = sourceOutcome,
    epoch = epoch
)
