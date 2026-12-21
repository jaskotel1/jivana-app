package com.uniccomj.jivana.domain.model

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HomeJiveReturnSessionTest {
    @Test
    fun `one visit accepts only a newer committed proof and a new visit skips it`() {
        val old = proof(8L)
        val new = proof(9L)
        val session = HomeJiveReturnSession()
        assertNull(session.accept(snapshot(8L, old)))
        assertEquals(new, session.accept(snapshot(9L, new)))
        assertNull(session.accept(snapshot(9L, new)))
        assertNull(session.accept(snapshot(8L, old)))
        assertNull(HomeJiveReturnSession().accept(snapshot(9L, new)))
    }

    @Test
    fun `a newer baseline without a proof cannot replay an older proof`() {
        val session = HomeJiveReturnSession()
        assertNull(session.accept(snapshot(0L)))
        assertNull(session.accept(snapshot(4L, hidden = true)))
        assertNull(session.accept(snapshot(3L, proof(3L))))
        assertNull(session.accept(snapshot(4L)))
    }

    @Test
    fun `simultaneous sources are resolved by causality independently of iteration order`() {
        val sources = linkedMapOf("a" to listOf("success-a"), "b" to listOf("success-b"))
        assertNull(uniqueJiveReturn(setOf("a", "b"), emptySet(), emptySet(), sources))
        assertNull(uniqueJiveReturn(setOf("b", "a"), emptySet(), emptySet(), sources))
        assertNull(uniqueJiveReturn(setOf("a"), setOf("a"), emptySet(), sources))
        assertNull(uniqueJiveReturn(setOf("a"), emptySet(), setOf("b"), sources))
        assertEquals("success-b", uniqueJiveReturn(setOf("b"), emptySet(), emptySet(), sources))
    }

    private fun proof(sequence: Long) =
        JiveReturnEvidence(sequence, "habit", HabitPeriodId("cycle", date), 0, "restore")

    private fun snapshot(
        sequence: Long,
        proof: JiveReturnEvidence? = null,
        hidden: Boolean = false
    ) = HomeHabitSnapshot(
        date,
        emptyList(),
        HabitCapacity(1, 0, 0, null, null, emptyList(), null),
        JiveCondition(hidden = hidden),
        sequence,
        proof,
        ZoneOffset.UTC,
        emptyMap()
    )

    private companion object {
        val date: LocalDate = LocalDate.of(2026, 1, 5)
    }
}
