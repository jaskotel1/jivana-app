package com.uniccomj.jivana.domain.model

// Step numbers are part of the persisted format.
@Suppress("MagicNumber")
internal enum class OnboardingStep(val number: Int) {
    WELCOME(1),
    RHYTHM(2),
    SUPPORT(3),
    FIRST_HABIT(4);

    fun previous(): OnboardingStep? = entries.getOrNull(ordinal - 1)
    fun next(): OnboardingStep? = entries.getOrNull(ordinal + 1)
}

internal sealed interface OnboardingProgress {
    data class Reading(val step: OnboardingStep) : OnboardingProgress

    enum class Finished(val storedValue: String) : OnboardingProgress {
        VIEWED("viewed"),
        SKIPPED("skipped"),
        SKIPPED_ON_UPGRADE("skipped_on_upgrade")
    }
}
