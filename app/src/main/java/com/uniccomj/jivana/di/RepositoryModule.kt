package com.uniccomj.jivana.di

import com.uniccomj.jivana.data.repository.RoomAchievementRepository
import com.uniccomj.jivana.data.repository.RoomCyclePointsRepository
import com.uniccomj.jivana.data.repository.RoomFailureRecoveryRepository
import com.uniccomj.jivana.data.repository.RoomHabitCycleRepository
import com.uniccomj.jivana.data.repository.RoomHabitHistoryRepository
import com.uniccomj.jivana.data.repository.RoomHabitProgressRepository
import com.uniccomj.jivana.data.repository.RoomHabitRepository
import com.uniccomj.jivana.data.repository.RoomHabitSkipRepository
import com.uniccomj.jivana.domain.repository.AchievementRepository
import com.uniccomj.jivana.domain.repository.CyclePointsRepository
import com.uniccomj.jivana.domain.repository.FailureRecoveryRepository
import com.uniccomj.jivana.domain.repository.HabitCycleRepository
import com.uniccomj.jivana.domain.repository.HabitHistoryRepository
import com.uniccomj.jivana.domain.repository.HabitProgressRepository
import com.uniccomj.jivana.domain.repository.HabitRepository
import com.uniccomj.jivana.domain.repository.HabitSkipRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    internal abstract fun bindAchievementRepository(
        repository: RoomAchievementRepository
    ): AchievementRepository

    @Binds
    internal abstract fun bindHabitProgressRepository(
        repository: RoomHabitProgressRepository
    ): HabitProgressRepository

    @Binds
    abstract fun bindFailureRecoveryRepository(
        repository: RoomFailureRecoveryRepository
    ): FailureRecoveryRepository

    @Binds
    abstract fun bindCyclePointsRepository(
        repository: RoomCyclePointsRepository
    ): CyclePointsRepository

    @Binds
    abstract fun bindHabitSkipRepository(repository: RoomHabitSkipRepository): HabitSkipRepository

    @Binds
    @Singleton
    abstract fun bindHabitRepository(repository: RoomHabitRepository): HabitRepository

    @Binds
    abstract fun bindHabitCycleRepository(
        repository: RoomHabitCycleRepository
    ): HabitCycleRepository

    @Binds
    @Singleton
    abstract fun bindHabitHistoryRepository(
        repository: RoomHabitHistoryRepository
    ): HabitHistoryRepository
}
