package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.OnboardingProgress

internal interface OnboardingRepository {
    suspend fun initialize(): OnboardingProgress

    /** An already committed transition is safe to retry. Terminal results cannot be overwritten. */
    suspend fun save(from: OnboardingProgress.Reading, to: OnboardingProgress): OnboardingProgress
}
