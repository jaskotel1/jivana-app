package com.uniccomj.jivana.di

import android.content.Context
import android.util.AtomicFile
import com.google.firebase.FirebaseApp
import com.uniccomj.jivana.devtestlab.LabClock
import com.uniccomj.jivana.devtestlab.LabStore
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.time.DeviceClock
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class AppEnvironment @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val store: Lazy<LabStore>
) {
    private val selection = AtomicFile(File(context.noBackupFilesDir, "test-lab-selection"))
    private val labDatabase = File(context.noBackupFilesDir, "jivana-test-lab.db").absolutePath

    // A Room singleton and Firebase initialization belong to this selection for the whole process.
    val isLab = try {
        selection.readFully().contentEquals(byteArrayOf(1))
    } catch (_: FileNotFoundException) {
        false
    }

    val databaseName = if (isLab) labDatabase else "jivana.db"
    val labClock = LabClock()
    val businessTime = BusinessTime(if (isLab) labClock else DeviceClock(), serialized = isLab)
    val requiresRestore = isLab

    fun initializeTelemetry() {
        if (!isLab) FirebaseApp.initializeApp(context)
    }

    suspend fun restore() {
        if (isLab) store.get().restore()
    }

    fun selectForNextStart(lab: Boolean) {
        val output = selection.startWrite()
        try {
            output.write(if (lab) 1 else 0)
            selection.finishWrite(output)
        } catch (error: java.io.IOException) {
            selection.failWrite(output)
            throw error
        }
    }

    fun checkLabDatabase(actualName: String?) {
        check(isLab && actualName == labDatabase)
    }
}
