package com.uniccomj.jivana.di

import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.time.DeviceClock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class AppEnvironment @Inject constructor() {
    val isLab = false
    val databaseName = "jivana.db"
    val businessTime = BusinessTime(DeviceClock())
    val requiresRestore = false

    fun initializeTelemetry() = Unit

    suspend fun restore() = Unit
}
