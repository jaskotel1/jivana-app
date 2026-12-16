package com.uniccomj.jivana.domain.model

import com.uniccomj.jivana.domain.repository.HabitPauseRejection

/** Calendar progress and pause permissions read together for one cycle. */
data class HabitCycleState(
    val cycleId: String,
    val progress: HabitCycleProgress,
    val pauseAllowance: HabitAllowance,
    val pauseStartRejection: HabitPauseRejection?,
    val resumeRejection: HabitPauseRejection?
) {
    val canStartPause: Boolean get() = pauseStartRejection == null
    val canResume: Boolean get() = progress.pause?.canResume == true && resumeRejection == null
}
