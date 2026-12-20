package com.uniccomj.jivana.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object JivanaMigrations {
    val Migration11To12: Migration = RoomV12Migration
    val Migration10To11: Migration = RoomV11Migration
    val Migration9To10: Migration = RoomV10Migration

    // Historical SQL defaults are pinned to schema 8 behavior.
    internal const val LegacySkipLimit = "3"
    internal const val LegacyPauseStartLimit = "2"

    val Migration8To9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE habit_cycles ADD COLUMN skipLimit INTEGER NOT NULL " +
                    "DEFAULT $LegacySkipLimit"
            )
            db.execSQL(
                "ALTER TABLE habit_cycles ADD COLUMN pauseStartLimit INTEGER NOT NULL " +
                    "DEFAULT $LegacyPauseStartLimit"
            )
        }
    }

    val Migration7To8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE failure_effects (
                    id TEXT NOT NULL PRIMARY KEY,
                    cycleId TEXT NOT NULL REFERENCES habit_cycles(id),
                    kind TEXT NOT NULL,
                    triggerEpochDay INTEGER NOT NULL,
                    sourceRevision INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    firstFailureEpochDay INTEGER NOT NULL,
                    lastFailureEpochDay INTEGER NOT NULL,
                    FOREIGN KEY(cycleId, triggerEpochDay) REFERENCES habit_periods(cycleId, startEpochDay)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE UNIQUE INDEX index_failure_effects_cycleId_kind_triggerEpochDay
                ON failure_effects(cycleId, kind, triggerEpochDay)
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE INDEX index_failure_effects_cycleId_triggerEpochDay
                ON failure_effects(cycleId, triggerEpochDay)
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE failure_reconciliations (
                    sequence INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    cycleId TEXT NOT NULL REFERENCES habit_cycles(id),
                    signature TEXT NOT NULL,
                    sourceHistory TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    consecutiveFailures INTEGER NOT NULL,
                    hidden INTEGER NOT NULL,
                    activeEffectIds TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE UNIQUE INDEX index_failure_reconciliations_cycleId_signature
                ON failure_reconciliations(cycleId, signature)
                """.trimIndent()
            )
        }
    }

    val Migration6To7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE cycle_points_events (
                    sequence INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    id TEXT NOT NULL,
                    cycleId TEXT NOT NULL REFERENCES habit_cycles(id),
                    operation TEXT NOT NULL,
                    delta INTEGER NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL,
                    epoch INTEGER NOT NULL,
                    periodEpochDay INTEGER,
                    sourceRevision INTEGER,
                    sourceOutcome TEXT
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX index_cycle_points_events_cycleId ON cycle_points_events(cycleId)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX index_cycle_points_events_id ON cycle_points_events(id)"
            )
            db.execSQL(
                """
                CREATE UNIQUE INDEX index_cycle_points_events_cycleId_periodEpochDay_sourceRevision
                ON cycle_points_events(cycleId, periodEpochDay, sourceRevision)
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE cycle_points_periods (
                    cycleId TEXT NOT NULL,
                    periodEpochDay INTEGER NOT NULL,
                    sourceRevision INTEGER NOT NULL,
                    fullReward INTEGER NOT NULL,
                    creditedPoints INTEGER NOT NULL,
                    epoch INTEGER NOT NULL,
                    PRIMARY KEY(cycleId, periodEpochDay),
                    FOREIGN KEY(cycleId, periodEpochDay)
                        REFERENCES habit_periods(cycleId, startEpochDay)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE cycle_points_epochs (
                    cycleId TEXT NOT NULL PRIMARY KEY REFERENCES habit_cycles(id),
                    epoch INTEGER NOT NULL,
                    resetThroughEpochDay INTEGER
                )
                """.trimIndent()
            )
        }
    }

    val Migration5To6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE habit_skip_changes (
                    sequence INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    requestId TEXT NOT NULL,
                    cycleId TEXT NOT NULL REFERENCES habit_cycles(id),
                    periodEpochDay INTEGER NOT NULL,
                    unit INTEGER NOT NULL,
                    dateEpochDay INTEGER NOT NULL,
                    enabled INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX index_habit_skip_changes_cycleId ON habit_skip_changes(cycleId)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX index_habit_skip_changes_requestId ON habit_skip_changes(requestId)"
            )
            db.execSQL(
                """
                CREATE TABLE habit_periods (
                    cycleId TEXT NOT NULL REFERENCES habit_cycles(id),
                    startEpochDay INTEGER NOT NULL,
                    endEpochDay INTEGER NOT NULL,
                    activeDays INTEGER NOT NULL,
                    completedDays INTEGER NOT NULL,
                    effectiveTarget INTEGER NOT NULL,
                    skipCount INTEGER NOT NULL,
                    settledEpochDay INTEGER NOT NULL,
                    revision INTEGER NOT NULL,
                    PRIMARY KEY(cycleId, startEpochDay)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE habit_cycle_observations (
                    cycleId TEXT NOT NULL PRIMARY KEY REFERENCES habit_cycles(id),
                    throughEpochDay INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }
    val Migration1To2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // No foreign keys to legacy history and no fabricated definitions or weekly rules.
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS habits (
                    id TEXT NOT NULL,
                    name TEXT NOT NULL,
                    description TEXT,
                    scheduledDaysMask INTEGER NOT NULL,
                    startEpochDay INTEGER NOT NULL,
                    archivedAtEpochMillis INTEGER,
                    scheduledThroughEpochDay INTEGER NOT NULL,
                    PRIMARY KEY(id)
                )
                """.trimIndent()
            )
        }
    }

    val Migration2To3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE habits ADD COLUMN scheduleType TEXT NOT NULL DEFAULT 'LEGACY_WEEKDAYS'"
            )
            db.execSQL("ALTER TABLE habits ADD COLUMN weeklyTarget INTEGER")
            // Version 2 used the seven-bit mask 127 for a habit planned every day.
            db.execSQL("UPDATE habits SET scheduleType = 'DAILY' WHERE scheduledDaysMask = 127")
        }
    }

    val Migration3To4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Weekly completions do not have a planned day. Preserve all existing completion keys.
            db.execSQL(
                """
                CREATE TABLE habit_completions_new (
                    habitId TEXT NOT NULL,
                    dateEpochDay INTEGER NOT NULL,
                    PRIMARY KEY(habitId, dateEpochDay)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO habit_completions_new (habitId, dateEpochDay)
                SELECT habitId, dateEpochDay FROM habit_completions
                """.trimIndent()
            )
            db.execSQL("DROP TABLE habit_completions")
            db.execSQL("ALTER TABLE habit_completions_new RENAME TO habit_completions")
        }
    }

    val Migration4To5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE habit_cycles (
                    id TEXT NOT NULL PRIMARY KEY,
                    habitId TEXT NOT NULL REFERENCES habits(id),
                    startEpochDay INTEGER NOT NULL,
                    archivedEpochDay INTEGER
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX index_habit_cycles_habitId ON habit_cycles(habitId)")
            db.execSQL(
                """
                CREATE TABLE habit_cycle_pauses (
                    cycleId TEXT NOT NULL REFERENCES habit_cycles(id),
                    startEpochDay INTEGER NOT NULL,
                    resumeEpochDay INTEGER,
                    PRIMARY KEY(cycleId, startEpochDay)
                )
                """.trimIndent()
            )
        }
    }
}
