package com.uniccomj.jivana.di

import com.uniccomj.jivana.data.repository.RoomHabitCapacityRepository
import com.uniccomj.jivana.data.repository.RoomHomeHabitActions
import com.uniccomj.jivana.data.repository.RoomHomeHabitSnapshotRepository
import com.uniccomj.jivana.domain.model.CyclePointsPolicy
import com.uniccomj.jivana.domain.model.HabitCapacityAvailability
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitCyclePolicySnapshot
import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.repository.HabitRepository
import com.uniccomj.jivana.domain.repository.HomeHabitActions
import com.uniccomj.jivana.domain.repository.HomeHabitSnapshotRepository
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.EnsureHabitSchedulesUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
object HabitModule {
    @Provides
    fun provideHabitCapacityPolicy(): HabitCapacityPolicy = HabitCapacityPolicy()

    @Provides
    fun provideHabitCapacityAvailability(): HabitCapacityAvailability =
        HabitCapacityAvailability(multipleHabitsAvailable = true)

    @Provides
    fun provideHabitCapacityRepository(
        repository: RoomHabitCapacityRepository
    ): HabitCapacityRepository = repository

    @Provides
    fun provideHomeHabitSnapshotRepository(
        repository: RoomHomeHabitSnapshotRepository
    ): HomeHabitSnapshotRepository = repository

    @Provides
    fun provideHomeHabitActions(actions: RoomHomeHabitActions): HomeHabitActions = actions

    @Provides
    fun provideCyclePointsPolicy(): CyclePointsPolicy = CyclePointsPolicy()

    @Provides
    fun provideNewCyclePolicy(): HabitCyclePolicySnapshot = HabitCyclePolicyDefaults.newCycle

    @Provides
    fun provideCreateHabit(repository: HabitRepository, clock: Clock): CreateHabitUseCase =
        CreateHabitUseCase(repository, clock)

    @Provides
    fun provideEnsureHabitSchedules(
        repository: HabitRepository,
        clock: Clock,
        capacity: HabitCapacityRepository
    ): EnsureHabitSchedulesUseCase = EnsureHabitSchedulesUseCase(repository, clock, capacity)
}
