package com.uniccomj.jivana.presentation.habitcorrection

import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import java.time.LocalDate

internal data class HabitCorrectionEntry(
    val date: LocalDate,
    val completed: Boolean,
    val rejection: HabitCompletionRejection?,
    val settled: Boolean
)
