package com.uniccomj.jivana.presentation.home

import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.HomeJiveReturnSession
import com.uniccomj.jivana.domain.model.JiveReturnEvidence
import com.uniccomj.jivana.domain.model.MotivationContext
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.presentation.message.ConfirmedJiveMessage
import com.uniccomj.jivana.presentation.message.JiveMessageCatalog
import com.uniccomj.jivana.presentation.message.JiveMessageFamily
import com.uniccomj.jivana.presentation.message.JiveMessageRequest

internal class HomeMessageSession {
    private var returns = HomeJiveReturnSession()
    private var previous: HomeUiState? = null
    private var confirmed: ConfirmedJiveMessage? = null
    private var returning: JiveReturnEvidence? = null

    fun accept(state: HomeUiState, action: ConfirmedJiveMessage? = null): JiveMessageRequest? {
        val before = previous
        previous = state
        val snapshot = state.snapshot
        if (snapshot == null || state.readFailed) {
            returns = HomeJiveReturnSession()
            clearMessage()
            return null
        }
        val freshReturn = returns.accept(snapshot)
        return if (snapshot.condition.hidden) {
            clearMessage()
            JiveMessageCatalog.home(snapshot, state.selectedHabitId)
        } else {
            visibleRequest(before, state, snapshot, action, freshReturn)
        }
    }

    private fun visibleRequest(
        before: HomeUiState?,
        state: HomeUiState,
        snapshot: HomeHabitSnapshot,
        action: ConfirmedJiveMessage?,
        freshReturn: JiveReturnEvidence?
    ): JiveMessageRequest {
        val sameMessageContext = before?.context == state.context &&
            before?.snapshot?.selectedMotivation(before.selectedHabitId)?.context ==
            snapshot.selectedMotivation(state.selectedHabitId).context
        val occurrence = action ?: settledOccurrence(before, state, snapshot)
        if (!sameMessageContext || occurrence != null) clearMessage()
        returning = freshReturn ?: returning
        if (returning != null) {
            val request = JiveMessageCatalog.home(snapshot, state.selectedHabitId, returning)
            if (request.default.family == JiveMessageFamily.RETURN) return request
            returning = null
        }

        confirmed = occurrence ?: confirmed
        val request = JiveMessageCatalog.home(
            snapshot,
            state.selectedHabitId,
            confirmed = confirmed,
            dayOff = state.selected?.currentCycle?.cycle?.schedule
                ?.isPlannedOn(snapshot.date.dayOfWeek) == false
        )
        if (request.occurrence == null) confirmed = null
        return request
    }

    private fun clearMessage() {
        returning = null
        confirmed = null
    }

    private fun settledOccurrence(
        before: HomeUiState?,
        state: HomeUiState,
        snapshot: HomeHabitSnapshot
    ): ConfirmedJiveMessage? {
        val habit = state.selected
        val cycle = habit?.currentCycle
        val earlier = before?.selected?.currentCycle?.takeIf {
            before.context?.zone == snapshot.zone
        }
        if (cycle == null || earlier == null || earlier.cycle.id != cycle.cycle.id) return null
        val existing = earlier.skips.periods.filter {
            it.settledOn != null
        }.mapTo(hashSetOf()) { it.id }
        val period = cycle.skips.periods.lastOrNull {
            it.settledOn == snapshot.date && it.revision == 0 && it.id !in existing
        }
        return period?.let { settlementMessage(habit.habitId, it) }
    }

    private fun settlementMessage(habitId: String, period: HabitPeriod): ConfirmedJiveMessage? {
        val event = when (period.outcome) {
            HabitPeriodOutcome.FULL_SUCCESS -> MotivationEvent.FULL_SUCCESS
            HabitPeriodOutcome.CONDITIONAL_SUCCESS -> MotivationEvent.CONDITIONAL_SUCCESS
            HabitPeriodOutcome.FAILURE -> MotivationEvent.FAILURE
            else -> return null
        }
        return ConfirmedJiveMessage(
            MotivationContext(habitId, period.id.cycleId, period.id, event),
            "settlement/${period.id.cycleId}/${period.id.startDate}/${period.revision}",
            sequence = 0,
            completedDays = period.completedDays
        )
    }
}
