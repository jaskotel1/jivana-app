package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "achievement_records", primaryKeys = ["profileId", "badgeId", "scopeKey"])
data class AchievementRecordEntity(
    val profileId: String,
    val badgeId: String,
    val scopeKey: String,
    val ruleVersion: Int,
    val proofKeys: String,
    val evidence: String,
    val origin: String,
    val candidateAt: Long,
    val earnedAt: Long?,
    val homeNotice: Boolean,
    val newGrant: Boolean,
    val celebrationPending: Boolean
)

@Entity(tableName = "achievement_sources")
data class AchievementSourceEntity(
    @PrimaryKey val sourceKey: String,
    val recordedAt: Long,
    val origin: String
)

@Entity(tableName = "achievement_closure")
data class AchievementClosureEntity(
    @PrimaryKey val profileId: String,
    val throughEpochDay: Long,
    val historyThroughEpochDay: Long
)

@Entity(
    tableName = "achievement_home_presentations",
    primaryKeys = ["profileId", "badgeId", "scopeKey"]
)
data class AchievementHomePresentationEntity(
    val profileId: String,
    val badgeId: String,
    val scopeKey: String
)
