package com.uniccomj.jivana.presentation.home

import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.MotivationContext
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.domain.repository.HomeHabitActionResult
import com.uniccomj.jivana.domain.repository.HomeHabitContext
import com.uniccomj.jivana.presentation.message.ConfirmedJiveMessage
import java.util.UUID

internal data class HomeConfirmedAction(
    val context: HomeHabitContext,
    val action: HomeHabitAction,
    val result: HomeHabitActionResult,
    val selectionVersion: Long,
    val visitVersion: Long,
    val id: String = UUID.randomUUID().toString()
) {
    fun message(state: HomeUiState): ConfirmedJiveMessage? {
        val cycle = state.selected?.currentCycle ?: return null
        val period = cycle.skips.currentPeriod
        val event = when (action) {
            is HomeHabitAction.Completion -> MotivationEvent.RECORDED.takeIf {
                result == HomeHabitActionResult.RECORDED && action.date == context.date &&
                    action.date in cycle.completedDates
            }

            is HomeHabitAction.Skip -> MotivationEvent.SKIP.takeIf {
                action.enabled && action.skip in cycle.skips.activeSkips &&
                    cycle.skips.history.any { it.requestId == action.requestId && it.enabled }
            }

            is HomeHabitAction.Resume -> MotivationEvent.RESUME.takeIf {
                cycle.state.progress.status == HabitCycleStatus.ACTIVE
            }

            else -> null
        }
        return event?.let {
            val skip = action as? HomeHabitAction.Skip
            val periodId = skip?.skip?.periodId ?: period?.id
            ConfirmedJiveMessage(
                MotivationContext(context.habitId, cycle.cycle.id, periodId, it),
                "action/${skip?.requestId ?: id}",
                sequence = 0
            )
        }
    }
}
