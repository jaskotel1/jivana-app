package com.uniccomj.jivana.presentation.habitcreate

import com.uniccomj.jivana.domain.usecase.HabitValidationError
import java.time.LocalDate

enum class HabitSaveFailure { ACTIVE_HABIT, REQUEST_TOKEN, STORAGE }

data class CreateHabitUiState(
    val configuring: Boolean = false,
    val name: String = "",
    val description: String = "",
    val weekly: Boolean = false,
    val weeklyTarget: Int = DefaultWeeklyTarget,
    val startDate: LocalDate? = null,
    val saving: Boolean = false,
    val validationError: HabitValidationError? = null,
    val saveFailure: HabitSaveFailure? = null,
    val saved: Boolean = false,
    val savedHabitName: String? = null,
    val discarded: Boolean = false,
    val hasDraft: Boolean = false
) {
    internal val finished get() = saved || discarded
    internal val canEdit get() = configuring && !saving && !finished
}

internal const val DefaultWeeklyTarget = 3
