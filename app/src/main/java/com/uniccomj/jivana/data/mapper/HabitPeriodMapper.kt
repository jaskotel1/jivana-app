package com.uniccomj.jivana.data.mapper

import com.uniccomj.jivana.data.local.entity.HabitPeriodEntity
import com.uniccomj.jivana.data.local.entity.HabitSkipChangeEntity
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSkip
import com.uniccomj.jivana.domain.model.HabitSkipChange
import java.time.LocalDate

fun HabitPeriodEntity.toDomain() = HabitPeriod(
    HabitPeriodId(cycleId, LocalDate.ofEpochDay(startEpochDay)),
    LocalDate.ofEpochDay(endEpochDay),
    activeDays,
    completedDays,
    effectiveTarget,
    skipCount,
    LocalDate.ofEpochDay(settledEpochDay),
    revision
)

fun HabitPeriod.toEntity() = HabitPeriodEntity(
    id.cycleId, id.startDate.toEpochDay(), endDate.toEpochDay(), activeDays,
    completedDays, effectiveTarget, skipCount, checkNotNull(settledOn).toEpochDay(), revision
)

fun HabitSkipChangeEntity.toDomain() = HabitSkipChange(
    requestId,
    HabitSkip(HabitPeriodId(cycleId, LocalDate.ofEpochDay(periodEpochDay)), unit),
    LocalDate.ofEpochDay(dateEpochDay),
    enabled
)
