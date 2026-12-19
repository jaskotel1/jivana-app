package com.uniccomj.jivana.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private const val SourceVersion = 10
private const val TargetVersion = 11

internal object RoomV11Migration : Migration(SourceVersion, TargetVersion) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE profile_habit_capacity (
                profileId TEXT NOT NULL PRIMARY KEY,
                initialSlotsGranted INTEGER NOT NULL,
                closedThroughEpochDay INTEGER,
                policyAppliedThroughEpochDay INTEGER NOT NULL,
                policy_version INTEGER NOT NULL,
                policy_initialSlots INTEGER NOT NULL,
                policy_maxSlots INTEGER NOT NULL,
                policy_daysPerThreshold INTEGER NOT NULL,
                policy_slotsPerGrant INTEGER NOT NULL,
                threshold_policyVersion INTEGER,
                threshold_requiredDays INTEGER,
                threshold_slotsPerGrant INTEGER,
                threshold_completedDays INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE profile_active_dates (
                profileId TEXT NOT NULL REFERENCES profile_habit_capacity(profileId),
                localEpochDay INTEGER NOT NULL,
                PRIMARY KEY (profileId, localEpochDay)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE profile_habit_slot_grants (
                profileId TEXT NOT NULL REFERENCES profile_habit_capacity(profileId),
                thresholdNumber INTEGER NOT NULL,
                addedSlots INTEGER NOT NULL,
                qualifyingEpochDay INTEGER NOT NULL,
                policyVersion INTEGER NOT NULL,
                requiredDays INTEGER NOT NULL,
                slotsPerGrant INTEGER NOT NULL,
                presentedAtEpochMillis INTEGER,
                PRIMARY KEY (profileId, thresholdNumber)
            )
            """.trimIndent()
        )
    }
}
