package com.uniccomj.jivana.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private const val SourceVersion = 11
private const val TargetVersion = 12

internal object RoomV12Migration : Migration(SourceVersion, TargetVersion) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN creationOrder INTEGER NOT NULL DEFAULT 0")
        // Older versions saved the start date but did not record creation order.
        db.query("SELECT id FROM habits ORDER BY startEpochDay, id").use { habits ->
            var order = 0L
            while (habits.moveToNext()) {
                order += 1
                db.execSQL(
                    "UPDATE habits SET creationOrder = ? WHERE id = ?",
                    arrayOf(order, habits.getString(0))
                )
            }
        }
        db.execSQL(
            "CREATE UNIQUE INDEX index_habits_creationOrder ON habits (creationOrder)"
        )
        db.execSQL(
            """
            CREATE TABLE jive_returns (
                habitId TEXT NOT NULL,
                cycleId TEXT NOT NULL,
                periodEpochDay INTEGER NOT NULL,
                sourceRevision INTEGER NOT NULL,
                effectId TEXT NOT NULL,
                valid INTEGER NOT NULL,
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL
            )
            """.trimIndent()
        )
    }
}
