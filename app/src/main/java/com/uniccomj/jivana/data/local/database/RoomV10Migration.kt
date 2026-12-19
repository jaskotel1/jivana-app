package com.uniccomj.jivana.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private const val SourceVersion = 9
private const val TargetVersion = 10

internal object RoomV10Migration : Migration(SourceVersion, TargetVersion) {
    override fun migrate(db: SupportSQLiteDatabase) {
        addCycleMetadata(db)
        createCycleHistory(db)
        db.query("SELECT id, habitId, startEpochDay, archivedEpochDay FROM habit_cycles").use {
            while (it.moveToNext()) {
                val cycleId = it.getString(0)
                val habitId = it.getString(1)
                val archivedOn = if (it.isNull(3)) null else it.getLong(3)
                val dates = v9ActiveDates(db, cycleId, it.getLong(2), archivedOn)
                moveOwnedDays(db, "habit_completions", "cycle_completions", cycleId, habitId, dates)
                moveOwnedDays(db, "habit_schedules", "cycle_schedules", cycleId, habitId, dates)
            }
        }
    }

    private fun addCycleMetadata(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE habit_cycles ADD COLUMN scheduleType TEXT NOT NULL DEFAULT 'LEGACY_WEEKDAYS'"
        )
        db.execSQL(
            "ALTER TABLE habit_cycles ADD COLUMN scheduledDaysMask INTEGER NOT NULL DEFAULT 127"
        )
        db.execSQL("ALTER TABLE habit_cycles ADD COLUMN weeklyTarget INTEGER")
        db.execSQL("ALTER TABLE habit_cycles ADD COLUMN scheduledThroughEpochDay INTEGER")
        db.execSQL("ALTER TABLE habit_cycles ADD COLUMN closedThroughEpochDay INTEGER")
        db.execSQL("ALTER TABLE habit_cycles ADD COLUMN openSlot INTEGER")
        db.execSQL(
            "ALTER TABLE habit_cycles ADD COLUMN predecessorCycleId TEXT REFERENCES habit_cycles(id)"
        )
        db.execSQL(
            """
            UPDATE habit_cycles
            SET scheduleType = (SELECT scheduleType FROM habits WHERE id = habit_cycles.habitId),
                scheduledDaysMask = (SELECT scheduledDaysMask FROM habits WHERE id = habit_cycles.habitId),
                weeklyTarget = (SELECT weeklyTarget FROM habits WHERE id = habit_cycles.habitId),
                scheduledThroughEpochDay = (
                    SELECT scheduledThroughEpochDay FROM habits WHERE id = habit_cycles.habitId
                ),
                openSlot = CASE WHEN archivedEpochDay IS NULL THEN 1 ELSE NULL END,
                closedThroughEpochDay = archivedEpochDay
            """.trimIndent()
        )
        db.execSQL("DROP INDEX index_habit_cycles_habitId")
        db.execSQL(
            "CREATE INDEX index_habit_cycles_habitId_startEpochDay_id ON habit_cycles(habitId,startEpochDay,id)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX index_habit_cycles_habitId_openSlot ON habit_cycles(habitId,openSlot)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX index_habit_cycles_predecessorCycleId ON habit_cycles(predecessorCycleId)"
        )
    }

    private fun createCycleHistory(db: SupportSQLiteDatabase) {
        for (table in listOf("cycle_completions", "cycle_schedules")) {
            db.execSQL(
                """
                CREATE TABLE $table (
                    cycleId TEXT NOT NULL REFERENCES habit_cycles(id),
                    dateEpochDay INTEGER NOT NULL,
                    PRIMARY KEY (cycleId, dateEpochDay)
                )
                """.trimIndent()
            )
        }
        db.execSQL(
            """
            CREATE TABLE cycle_finalizations (
                cycleId TEXT NOT NULL PRIMARY KEY REFERENCES habit_cycles(id),
                lastActiveEpochDay INTEGER NOT NULL,
                finalizedAtEpochMillis INTEGER NOT NULL,
                finalBalance INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE cycle_continuation_requests (
                requestId TEXT NOT NULL PRIMARY KEY,
                requestedStartEpochDay INTEGER NOT NULL,
                successorCycleId TEXT NOT NULL REFERENCES habit_cycles(id)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX index_cycle_continuation_requests_successorCycleId " +
                "ON cycle_continuation_requests(successorCycleId)"
        )
    }

    // Frozen v9 rules: 60 local dates, pauses [start,resume), inclusive archive boundary.
    private fun v9ActiveDates(
        db: SupportSQLiteDatabase,
        cycleId: String,
        start: Long,
        archive: Long?
    ): List<Long> {
        val pauses = db.query(
            "SELECT startEpochDay, resumeEpochDay FROM habit_cycle_pauses WHERE cycleId = ?",
            arrayOf(cycleId)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getLong(0) to if (cursor.isNull(1)) null else cursor.getLong(1))
                }
            }
        }
        return buildList {
            var candidate: Long? = start
            while (size < V9CycleLength) {
                val date = candidate?.takeIf { it <= (archive ?: Long.MAX_VALUE) } ?: break
                val pause = pauses.firstOrNull { (from, resume) ->
                    date >= from && (resume == null || date < resume)
                }
                candidate = if (pause != null) {
                    pause.second
                } else {
                    add(date)
                    if (date == Long.MAX_VALUE) null else date + 1
                }
            }
        }
    }

    private fun moveOwnedDays(
        db: SupportSQLiteDatabase,
        source: String,
        target: String,
        cycleId: String,
        habitId: String,
        dates: List<Long>
    ) {
        if (dates.isEmpty()) return
        val dateList = dates.joinToString(",")
        val selection = "habitId = ? AND dateEpochDay IN ($dateList)"
        db.execSQL(
            "INSERT INTO $target (cycleId, dateEpochDay) SELECT ?, dateEpochDay FROM $source WHERE $selection",
            arrayOf(cycleId, habitId)
        )
        db.execSQL("DELETE FROM $source WHERE $selection", arrayOf(habitId))
    }

    private const val V9CycleLength = 60
}
