package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.OnboardingProgress
import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.repository.OnboardingRepository
import javax.inject.Inject

internal class OnboardingJourney @Inject constructor(
    private val progress: OnboardingRepository,
    private val capacity: HabitCapacityRepository
) {
    suspend fun start() = progress.initialize()

    suspend fun advance(from: OnboardingProgress.Reading, to: OnboardingProgress) =
        progress.save(from, to)

    // Use the persisted, reconciled capacity also enforced by the existing habit writer.
    suspend fun canOpenCatalog(): Boolean = capacity.refresh().canCreate
}
