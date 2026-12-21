package com.uniccomj.jivana.devtestlab

import android.database.sqlite.SQLiteException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred

/** Lets the transaction body finish, then fails Room's attempt to mark it successful. */
internal class LabCommitFailure : SupportSQLiteOpenHelper.Factory {
    val beforeCommit = CompletableDeferred<Unit>()
    val finish = CountDownLatch(1)

    @Volatile
    var armed = false

    override fun create(
        configuration: SupportSQLiteOpenHelper.Configuration
    ): SupportSQLiteOpenHelper {
        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        val stateWritten = ThreadLocal<Boolean>()
        return object : SupportSQLiteOpenHelper by helper {
            override val writableDatabase: SupportSQLiteDatabase
                get() = intercept(helper.writableDatabase)

            override val readableDatabase: SupportSQLiteDatabase
                get() = intercept(helper.readableDatabase)

            private fun intercept(database: SupportSQLiteDatabase): SupportSQLiteDatabase =
                object : SupportSQLiteDatabase by database {
                    override fun execSQL(sql: String, bindArgs: Array<out Any?>) {
                        database.execSQL(sql, bindArgs)
                        if (armed && sql.startsWith("INSERT OR REPLACE INTO lab_session")) {
                            stateWritten.set(true)
                        }
                    }

                    override fun setTransactionSuccessful() {
                        if (stateWritten.get() == true) {
                            stateWritten.remove()
                            armed = false
                            beforeCommit.complete(Unit)
                            check(finish.await(10, TimeUnit.SECONDS)) { "Observer did not read" }
                            throw SQLiteException("Forced LAB commit failure")
                        }
                        database.setTransactionSuccessful()
                    }
                }
        }
    }
}
