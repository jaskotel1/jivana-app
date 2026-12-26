package com.uniccomj.jivana.di

import com.uniccomj.jivana.data.repository.RoomOnboardingRepository
import com.uniccomj.jivana.domain.repository.OnboardingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class OnboardingModule {
    @Binds
    abstract fun bindOnboardingRepository(
        repository: RoomOnboardingRepository
    ): OnboardingRepository
}
