package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.HabitCycle
import com.uniccomj.jivana.domain.model.HabitCyclePause
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveCycleCondition
import com.uniccomj.jivana.domain.model.JiveEnergy
import com.uniccomj.jivana.domain.model.JiveMood
import com.uniccomj.jivana.domain.model.JiveSleepiness
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource

class JivePeriodConditionAdapterTest {
    private val start = LocalDate.of(2026, 1, 5)
    private val date = start.plusDays(20)
    private val scorer = JiveConditionScorer()
    private val adapter = JivePeriodConditionAdapter(scorer)
    private val baseline = JiveCondition(
        mood = JiveMood.HAPPY,
        energy = JiveEnergy.VERY_TIRED,
        sleepiness = JiveSleepiness.SLEEPY
    )

    @ParameterizedTest
    @CsvSource(
        "1,SAD,false",
        "2,VERY_SAD,false",
        "3,DEVASTATED,false",
        "4,DEVASTATED,true",
        "5,DEVASTATED,true"
    )
    fun `failure directives cap existing mood without touching independent dimensions`(
        failures: Int,
        expected: JiveMood,
        hidden: Boolean
    ) {
        val source = source(List(5) { true } + List(failures) { false })
        val result = apply(source)
        assertEquals(expected, result.mood)
        assertEquals(hidden, result.hidden)
        assertEquals(baseline.energy, result.energy)
        assertEquals(baseline.sleepiness, result.sleepiness)
    }

    @ParameterizedTest
    @CsvSource("1,VERY_SAD", "2,SAD", "3,NEUTRAL", "4,HAPPY", "5,VERY_HAPPY", "6,ECSTATIC")
    fun `each closed full success raises the ceiling by exactly one existing level`(
        successes: Int,
        expected: JiveMood
    ) {
        val source = source(List(4) { false } + List(successes) { true })
        val result = apply(source)
        assertEquals(expected, result.mood)
        assertFalse(result.hidden)
        assertEquals(result, apply(source))
    }

    @Test
    fun `a ceiling never improves the existing scoring result`() {
        assertEquals(JiveMood.DEVASTATED, apply(source(listOf(false))).mood)
        val recovering = source(listOf(false, true))
        // The rolling score and the recovering ceiling both permit NEUTRAL.
        assertEquals(JiveMood.NEUTRAL, apply(recovering).mood)
    }

    @Test
    fun `neutral conditional and pending periods leave the ceiling and visibility alone`() {
        val original = List(4) { period("cycle", it, false) }
        val neutral = period("cycle", 4, false).copy(skipCount = 1)
        val noObligation = period("cycle", 5, false).copy(activeDays = 0)
        val pending = period("cycle", 6, true).copy(settledOn = null)
        assertEquals(
            apply(source(original)),
            apply(source(original + neutral + noObligation + pending))
        )
        assertTrue(apply(source(original + neutral)).hidden)
    }

    @Test
    fun `another cycles success cannot restore a hidden cycle or add its penalties`() {
        val bad = source(List(4) { false }, "bad")
        val other = source(List(4) { false } + true, "other")
        val result = adapter.apply(baseline, listOf(bad, other), date)
        assertTrue(result.hidden)
        assertEquals(JiveMood.DEVASTATED, result.mood)
        assertEquals(result, adapter.apply(baseline, listOf(other, bad), date))
        val restored = source(List(4) { false } + true, "bad")
        assertFalse(adapter.apply(baseline, listOf(restored, other), date).hidden)
    }

    @ParameterizedTest
    @CsvSource("archived", "completed", "future")
    fun `archived completed and future cycles are excluded from current aggregation`(
        state: String
    ) {
        val bad = source(List(4) { false })
        val cycle = when (state) {
            "archived" -> bad.cycle.copy(archivedOn = date)
            "completed" -> bad.cycle.copy(startDate = date.minusDays(60))
            else -> bad.cycle.copy(startDate = date.plusDays(1))
        }
        val excluded = bad.copy(cycle = cycle)
        val healthy = source(List(5) { true }, "healthy")
        val result = adapter.apply(baseline, listOf(excluded, healthy), date)
        assertEquals(JiveMood.ECSTATIC, result.mood)
        assertFalse(result.hidden)
        assertEquals(baseline, apply(excluded))
    }

    @Test
    fun `a paused cycle retains the old deterioration and visibility through a long pause`() {
        val bad = source(List(4) { false })
        val paused = bad.copy(
            cycle = bad.cycle.copy(pauses = listOf(HabitCyclePause(start.plusDays(4))))
        )
        assertEquals(apply(bad), adapter.apply(baseline, listOf(paused), date.plusYears(20)))
    }

    @Test
    fun `correction and stale revision deterministically recompute mood and visibility`() {
        val original = List(4) { period("cycle", it, false) }
        val correction = original[1].copy(completedDays = 1, revision = 2)
        val corrected = source(original + correction + original[1].copy(revision = 1))
        assertFalse(apply(corrected).hidden)
        assertEquals(
            apply(
                source(
                    original.filter {
                        it.id != correction.id
                    } + correction
                )
            ),
            apply(corrected)
        )
        assertEquals(apply(corrected), apply(source((original + correction).reversed())))
    }

    @ParameterizedTest
    @EnumSource(JiveEnergy::class)
    fun `no eligible cycle leaves every existing energy and sleepiness state unchanged`(
        energy: JiveEnergy
    ) {
        for (sleepiness in JiveSleepiness.entries) {
            val existing = baseline.copy(energy = energy, sleepiness = sleepiness)
            assertEquals(existing, adapter.apply(existing, emptyList(), date))
            val failing = source(List(4) { false })
            val recovering = source(List(4) { false } + true)
            for (cycle in listOf(failing, recovering)) {
                val adapted = adapter.apply(existing, listOf(cycle), date)
                assertEquals(existing.energy, adapted.energy)
                assertEquals(existing.sleepiness, adapted.sleepiness)
            }
        }
    }

    private fun apply(source: JiveCycleCondition) = adapter.apply(baseline, listOf(source), date)

    private fun source(values: List<Boolean>, id: String = "cycle"): JiveCycleCondition =
        source(values.mapIndexed { index, success -> period(id, index, success) }, id)

    @JvmName("sourcePeriods")
    private fun source(periods: List<HabitPeriod>, id: String = "cycle") = JiveCycleCondition(
        HabitCycle(id, id, start, HabitCyclePolicyDefaults.newCycle),
        CalculateFailureRecoveryUseCase()(periods)
    )

    private fun period(id: String, offset: Int, success: Boolean): HabitPeriod {
        val date = start.plusDays(offset.toLong())
        return HabitPeriod(
            HabitPeriodId(id, date),
            date,
            1,
            if (success) 1 else 0,
            1,
            settledOn = date.plusDays(1)
        )
    }
}
