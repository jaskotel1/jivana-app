package com.uniccomj.jivana.devtestlab

import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.repository.RoomHomeHabitSnapshotRepository
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal data class LabState(val simulated: ZonedDateTime? = null, val scenarioId: String? = null)

internal data class LabReadout(
    val state: LabState,
    val snapshot: HomeHabitSnapshot,
    val resetCounts: Map<String, Int>
)

/** The clock, scenario marker and business writes commit or roll back together in LAB Room. */
@Singleton
internal class LabStore @Inject constructor(
    private val database: JivanaDatabase,
    private val environment: AppEnvironment,
    private val snapshots: RoomHomeHabitSnapshotRepository
) {
    private val clock get() = environment.labClock

    suspend fun restore() {
        environment.businessTime.write {
            val state = database.withTransaction { storage().read() }
            clock.publish(state.simulated)
            snapshots.snapshot()
        }
    }

    suspend fun inspect(): LabReadout = environment.businessTime.write {
        database.withTransaction { readout(storage().read(), snapshots.snapshot()) }
    }

    suspend fun update(
        replace: Boolean = false,
        operation: suspend (LabState) -> LabState
    ): LabReadout = environment.businessTime.write {
        // Do not cancel between the database commit and publishing the observable revision.
        withContext(NonCancellable) {
            var previous: LabState? = null
            var committed = false
            try {
                val readout = database.withTransaction {
                    val sql = storage()
                    val before = sql.read()
                    previous = before
                    if (replace) sql.clearScenarioData()
                    val next = operation(before)
                    val at = next.simulated ?: ZonedDateTime.now()
                    val snapshot = clock.at(at) { snapshots.snapshot() }
                    sql.save(next)
                    // Publish before Room releases other readers waiting on this transaction.
                    clock.publish(next.simulated)
                    readout(next, snapshot)
                }
                committed = true
                environment.businessTime.invalidate()
                readout
            } finally {
                if (!committed) previous?.let { clock.publish(it.simulated) }
            }
        }
    }

    private suspend fun readout(state: LabState, snapshot: HomeHabitSnapshot): LabReadout {
        val resets = snapshot.habits.mapNotNull { it.cycleId }.associateWith { cycleId ->
            database.cyclePointsDao().history(cycleId).count {
                it.operation ==
                    CyclePointsOperation.RESET
            }
        }
        return LabReadout(state, snapshot, resets)
    }

    private fun storage(): SupportSQLiteDatabase {
        val helper = database.openHelper
        environment.checkLabDatabase(helper.databaseName)
        return helper.writableDatabase.also {
            it.execSQL(
                """
                CREATE TABLE IF NOT EXISTS lab_session (
                    id INTEGER PRIMARY KEY,
                    simulated_time TEXT,
                    scenario_id TEXT
                )
                """.trimIndent()
            )
        }
    }

    private fun SupportSQLiteDatabase.read(): LabState =
        query("SELECT simulated_time, scenario_id FROM lab_session WHERE id = 1").use {
            if (it.moveToFirst()) {
                LabState(
                    if (it.isNull(0)) null else ZonedDateTime.parse(it.getString(0)),
                    if (it.isNull(1)) null else it.getString(1)
                )
            } else {
                LabState()
            }
        }

    private fun SupportSQLiteDatabase.save(state: LabState) {
        execSQL(
            "INSERT OR REPLACE INTO lab_session VALUES (1, ?, ?)",
            arrayOf(state.simulated?.toString(), state.scenarioId)
        )
    }

    private fun SupportSQLiteDatabase.clearScenarioData() {
        // This runs only on the process-selected, verified LAB database.
        // Querying Room tables keeps reset complete as scenario domains are added.
        execSQL("PRAGMA defer_foreign_keys = ON")
        val tables = query(
            """
            SELECT name FROM sqlite_master WHERE type = 'table'
            AND name NOT IN ('android_metadata', 'room_master_table', 'lab_session')
            AND name NOT GLOB 'sqlite_*'
            """.trimIndent()
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getString(0))
            }
        }
        for (table in tables) {
            val quoted = table.replace("\"", "\"\"")
            execSQL("DELETE FROM \"$quoted\"")
        }
        query("SELECT 1 FROM sqlite_master WHERE name = 'sqlite_sequence'").use {
            if (it.moveToFirst()) execSQL("DELETE FROM sqlite_sequence")
        }
    }
}
