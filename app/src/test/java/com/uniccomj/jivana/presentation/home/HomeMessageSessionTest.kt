package com.uniccomj.jivana.presentation.home

import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitMotivation
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveReturnEvidence
import com.uniccomj.jivana.domain.model.MotivationContext
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.model.MotivationIntensity
import com.uniccomj.jivana.presentation.message.JiveMessageFamily
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HomeMessageSessionTest {
    private val date = LocalDate.of(2027, 3, 5)
    private val proof = JiveReturnEvidence(1, "b", HabitPeriodId("cycle-b", date), 0, "restore")

    @Test
    fun returnFromAnotherHabitWinsOverCompletedAndStaysForThisVisit() {
        val session = HomeMessageSession()
        val hidden = state(MotivationEvent.PAUSED, hidden = true)
        val returned = state(MotivationEvent.COMPLETED, proof = proof)
        assertEquals(JiveMessageFamily.HIDDEN_PAUSED, session.accept(hidden)?.default?.family)
        assertEquals(JiveMessageFamily.RETURN, session.accept(returned)?.default?.family)
        assertEquals(
            JiveMessageFamily.RETURN,
            session.accept(returned.copy(reading = true))?.default?.family
        )
        assertEquals(
            JiveMessageFamily.COMPLETED,
            HomeMessageSession().accept(returned)?.default?.family
        )
        assertEquals(
            JiveMessageFamily.CALM,
            session.accept(returned.copy(selectedHabitId = "b"))?.default?.family
        )
    }

    @Test
    fun hiddenOverridesSelectionAndUnprovenVisibilityDoesNotReturn() {
        val session = HomeMessageSession()
        val hidden = state(MotivationEvent.READY, hidden = true).copy(selectedHabitId = "b")
        assertEquals(JiveMessageFamily.HIDDEN, session.accept(hidden)?.default?.family)
        assertEquals(
            JiveMessageFamily.PUSHY,
            session.accept(state(MotivationEvent.READY))?.default?.family
        )
    }

    @Test
    fun readFailureResetsEvidenceBaseline() {
        val session = HomeMessageSession()
        val hidden = state(MotivationEvent.READY, hidden = true)
        session.accept(hidden)
        assertNull(session.accept(hidden.copy(readFailed = true)))
        assertEquals(
            JiveMessageFamily.COMPLETED,
            session.accept(state(MotivationEvent.COMPLETED, proof = proof))?.default?.family
        )
    }

    private fun state(
        event: MotivationEvent,
        hidden: Boolean = false,
        proof: JiveReturnEvidence? = null
    ) = HomeUiState(
        snapshot = HomeHabitSnapshot(
            date,
            listOf("a", "b").map {
                HomeHabit(Habit(it, it, null, HabitSchedule.Daily, date), null, true, true)
            },
            HabitCapacity(2, 2, 60, null, null, emptyList(), null),
            JiveCondition(hidden = hidden),
            proof?.sequence ?: 0,
            proof,
            ZoneOffset.UTC,
            mapOf(
                "a" to
                    HabitMotivation(
                        MotivationContext("a", null, null, event, MotivationIntensity.PUSHY)
                    ),
                "b" to HabitMotivation(MotivationContext("b", null, null, MotivationEvent.READY))
            )
        ),
        selectedHabitId = "a"
    )
}
