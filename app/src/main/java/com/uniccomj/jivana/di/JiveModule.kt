package com.uniccomj.jivana.di

import com.uniccomj.jivana.domain.model.HabitCompletionEvents
import com.uniccomj.jivana.domain.repository.HabitHistoryRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import com.uniccomj.jivana.domain.usecase.JiveConditionScorer
import com.uniccomj.jivana.domain.usecase.JiveScoringConfig
import com.uniccomj.jivana.domain.usecase.ObserveJiveConditionUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object JiveModule {
    @Provides
    @Singleton
    fun provideHabitCompletionEvents(): HabitCompletionEvents = HabitCompletionEvents()

    @Provides
    fun provideJiveScoringConfig(): JiveScoringConfig = JiveScoringConfig()

    @Provides
    fun provideJiveConditionScorer(config: JiveScoringConfig): JiveConditionScorer =
        JiveConditionScorer(config)

    @Provides
    fun provideObserveJiveConditionUseCase(
        repository: HabitHistoryRepository,
        scorer: JiveConditionScorer,
        ensureHabitSchedules: EnsureHabitSchedulesUseCase,
        time: BusinessTime
    ): ObserveJiveConditionUseCase =
        ObserveJiveConditionUseCase(repository, scorer, ensureHabitSchedules, time)

    @Provides
    @Singleton
    fun provideBusinessTime(environment: AppEnvironment): BusinessTime = environment.businessTime

    @Provides
    @Singleton
    fun provideClock(time: BusinessTime): Clock = time.clock
}
