package com.uniccomj.jivana.di

import android.content.Context
import androidx.room.Room
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.database.JivanaMigrations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        environment: AppEnvironment
    ): JivanaDatabase = Room.databaseBuilder(
        context,
        JivanaDatabase::class.java,
        environment.databaseName
    ).addMigrations(
        JivanaMigrations.Migration1To2,
        JivanaMigrations.Migration2To3,
        JivanaMigrations.Migration3To4,
        JivanaMigrations.Migration4To5,
        JivanaMigrations.Migration5To6,
        JivanaMigrations.Migration6To7,
        JivanaMigrations.Migration7To8,
        JivanaMigrations.Migration8To9,
        JivanaMigrations.Migration9To10,
        JivanaMigrations.Migration10To11,
        JivanaMigrations.Migration11To12
    ).build()
}
