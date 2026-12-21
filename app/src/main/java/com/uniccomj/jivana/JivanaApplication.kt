package com.uniccomj.jivana

import android.app.Application
import com.uniccomj.jivana.di.AppEnvironment
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class JivanaApplication : Application() {
    @Inject
    internal lateinit var environment: AppEnvironment

    override fun onCreate() {
        super.onCreate()
        environment.initializeTelemetry()
    }
}
