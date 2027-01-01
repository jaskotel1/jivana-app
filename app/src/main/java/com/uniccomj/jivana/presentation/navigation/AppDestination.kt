package com.uniccomj.jivana.presentation.navigation

sealed class AppDestination(val route: String) {
    data object Home : AppDestination("home")
    data object Progress : AppDestination("progress")
    data object CreateHabit : AppDestination("habits/create")
    data object CycleSummary : AppDestination(
        "$CycleSummaryPath?$CycleFromProgressArgument={$CycleFromProgressArgument}"
    )
    data object Jive : AppDestination("jive")
    data object OnboardingReview : AppDestination("onboarding/review")
    data object Achievements : AppDestination("achievements")
    data object AchievementDetail : AppDestination("achievements/{badgeId}") {
        fun route(badgeId: String) = "achievements/$badgeId"
    }
    data object Settings : AppDestination("settings")
}
