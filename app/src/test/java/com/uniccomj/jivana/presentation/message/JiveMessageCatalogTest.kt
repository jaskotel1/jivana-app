package com.uniccomj.jivana.presentation.message

import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitMotivation
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.HomeJiveReturnSession
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveReturnEvidence
import com.uniccomj.jivana.domain.model.JiveSleepiness
import com.uniccomj.jivana.domain.model.MotivationContext
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.model.MotivationIntensity
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class JiveMessageCatalogTest {
    @Test
    fun `all events map at every intensity`() {
        for (event in MotivationEvent.entries) {
            for (intensity in MotivationIntensity.entries) {
                val value = snapshot(event, intensity)
                val chosen = JiveMessageCatalog.home(value, "habit").default
                assertTrue(chosen.index in chosen.family.resources.indices)
                assertEquals(chosen, JiveMessageCatalog.home(value.copy(), "habit").default)
            }
        }
    }

    @Test
    fun `standing DAILY rotates across dates while same context keeps its variant`() {
        val first = snapshot(MotivationEvent.READY, period = date)
        val next = snapshot(MotivationEvent.READY, period = date.plusDays(1))
        val selected = JiveMessageCatalog.home(first, "habit").default
        assertEquals(selected, JiveMessageCatalog.home(first, null).default)
        assertNotEquals(
            selected.variantId,
            JiveMessageCatalog.home(next, "habit").default.variantId
        )
    }

    @Test
    fun `hidden then proven return outrank status but return does not replay on entry`() {
        val paused = snapshot(MotivationEvent.PAUSED)
        val proof = JiveReturnEvidence(1, "other", HabitPeriodId("other-cycle", date), 0, "effect")
        val hidden = paused.copy(condition = JiveCondition(hidden = true))
        val complete = snapshot(
            MotivationEvent.COMPLETED
        ).copy(returnSequence = 1, returnEvidence = proof)
        val session = HomeJiveReturnSession()
        assertNull(session.accept(hidden))
        assertEquals(
            JiveMessageFamily.HIDDEN_PAUSED,
            JiveMessageCatalog.home(hidden, null, proof).default.family
        )
        assertEquals(
            JiveMessageFamily.RETURN,
            JiveMessageCatalog.home(complete, null, session.accept(complete)).default.family
        )
        assertEquals(
            JiveMessageFamily.COMPLETED,
            JiveMessageCatalog.home(
                complete,
                null,
                HomeJiveReturnSession().accept(complete)
            ).default.family
        )
    }

    @Test
    fun `visible drowsy Jive is distinct from sleeping`() {
        for (state in listOf(
            JiveSleepiness.AWAKE,
            JiveSleepiness.SLEEPY,
            JiveSleepiness.VERY_SLEEPY
        )) {
            assertEquals(
                JiveMessageFamily.JIVE_VISIBLE,
                JiveMessageCatalog.jive(JiveCondition(sleepiness = state)).family
            )
        }
        assertEquals(
            JiveMessageFamily.JIVE_SLEEPING,
            JiveMessageCatalog.jive(JiveCondition(sleepiness = JiveSleepiness.SLEEPING)).family
        )
    }

    @Test
    fun `Jive entry uses first step copy without history and never replays return`() {
        assertEquals(
            JiveMessageFamily.EMPTY,
            JiveMessageCatalog.jive(JiveCondition(), hasHistory = false).family
        )
        assertEquals(
            JiveMessageFamily.JIVE_VISIBLE,
            JiveMessageCatalog.jive(JiveCondition(), hasHistory = true).family
        )
    }

    @Test
    fun `unreachable and skip outcomes use their own safe variants`() {
        val alarm = snapshot(MotivationEvent.THRESHOLD_UNREACHABLE, MotivationIntensity.ALARM)
        val selection = JiveMessageCatalog.home(alarm, null).default
        assertEquals(JiveMessageFamily.UNREACHABLE, selection.family)
        assertNotEquals(0, selection.index)
        val skip = snapshot(MotivationEvent.SKIP_THRESHOLD_REACHED)
        assertEquals(
            JiveMessageFamily.SKIP_THRESHOLD,
            JiveMessageCatalog.home(skip, null).default.family
        )
        assertEquals(
            JiveMessageFamily.RETURN,
            JiveMessageCatalog.fallback(JiveMessageFamily.RETURN).family
        )
    }

    @Test
    fun `duplicate and stale confirmations leave sequence and rotation intact`() {
        val first = occurrence("first", 1)
        val (selected, saved) = checkNotNull(first.accept(MessageHistoryState()))
        assertEquals(selected to saved, first.accept(saved))
        assertNull(occurrence("first", 2).accept(saved))
        assertNull(occurrence("stale", 0).accept(saved))
        val second = occurrence("second", 2)
        val (next, after) = checkNotNull(second.accept(saved))
        assertNotEquals(selected.variantId, next.variantId)
        assertNull(first.accept(after))
        assertEquals(next to after, second.accept(after))
    }

    private fun occurrence(id: String, sequence: Long) = JiveMessageRequest(
        JiveMessageSelection(JiveMessageFamily.RECORDED, 0),
        occurrence = ConfirmedJiveMessage(
            MotivationContext("habit", "cycle", null, MotivationEvent.RECORDED),
            id,
            sequence
        )
    )

    private fun snapshot(
        event: MotivationEvent,
        intensity: MotivationIntensity = MotivationIntensity.CALM,
        period: LocalDate = date
    ): HomeHabitSnapshot {
        val habit =
            HomeHabit(Habit("habit", "Habit", null, HabitSchedule.Daily, date), null, true, true)
        val context =
            MotivationContext("habit", "cycle", HabitPeriodId("cycle", period), event, intensity)
        return HomeHabitSnapshot(
            date,
            listOf(habit),
            HabitCapacity(1, 0, 0, null, null, emptyList(), null),
            JiveCondition(),
            0,
            null,
            ZoneOffset.UTC,
            mapOf("habit" to HabitMotivation(context))
        )
    }

    private companion object {
        val date: LocalDate = LocalDate.of(2026, 1, 5)
    }
}
