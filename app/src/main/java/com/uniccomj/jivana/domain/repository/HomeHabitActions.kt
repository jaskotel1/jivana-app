package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.HabitSkip
import java.time.LocalDate
import java.time.ZoneId

/** The card and business date the person saw when starting an action. */
data class HomeHabitContext(
    val habitId: String,
    val cycleId: String?,
    val date: LocalDate,
    val zone: ZoneId
)

sealed interface HomeHabitAction {
    data class Completion(val date: LocalDate, val completed: Boolean) : HomeHabitAction
    data class Skip(val skip: HabitSkip, val enabled: Boolean, val requestId: String) :
        HomeHabitAction
    data class Resume(val pauseStart: LocalDate) : HomeHabitAction
    data object Pause : HomeHabitAction
    data object Archive : HomeHabitAction
    data object StartFirstCycle : HomeHabitAction
}

enum class HomeHabitActionResult { RECORDED, APPLIED }

interface HomeHabitActions {
    suspend fun execute(context: HomeHabitContext, action: HomeHabitAction): HomeHabitActionResult
}
