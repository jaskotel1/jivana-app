package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.AchievementSourceEntity
import com.uniccomj.jivana.data.local.entity.LocalProfileId
import com.uniccomj.jivana.domain.model.AchievementOrigin
import java.time.Instant
import java.time.LocalDate

internal fun achievementExecutionKey(habitId: String, cycleId: String?, date: LocalDate): String =
    "execution:${cycleId ?: "legacy:$habitId"}:$date"

internal fun achievementPeriodKey(cycleId: String, date: LocalDate): String =
    "period:$cycleId:$date"

internal fun achievementFinalizationKey(cycleId: String): String = "final:$cycleId"

internal suspend fun JivanaDatabase.recordAchievementSource(
    key: String,
    instant: Instant,
    origin: AchievementOrigin
) {
    achievementDao().saveSource(AchievementSourceEntity(key, instant.toEpochMilli(), origin.name))
}

internal suspend fun JivanaDatabase.recordAchievementSettlement(
    key: String,
    periodEnd: LocalDate,
    instant: Instant,
    corrected: Boolean
) {
    // The Home settlement may reach the pre-upgrade backlog before or after the collection loads.
    val importedThrough = achievementDao().closure(LocalProfileId)?.historyThroughEpochDay
    if (corrected || (importedThrough != null && periodEnd.toEpochDay() > importedThrough)) {
        recordAchievementSource(
            key,
            instant,
            if (corrected) AchievementOrigin.CORRECTION else AchievementOrigin.SETTLEMENT
        )
    }
}
