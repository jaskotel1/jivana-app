package com.uniccomj.jivana.presentation.avatar

import com.uniccomj.jivana.R
import com.uniccomj.jivana.domain.model.JiveEnergy
import com.uniccomj.jivana.domain.model.JiveMood
import com.uniccomj.jivana.domain.model.JiveSleepiness
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class JiveConditionLabelsTest {
    @Test
    fun `approved mood dictionary maps every domain state`() {
        assertEquals(R.string.jive_mood_devastated, JiveMood.DEVASTATED.label())
        assertEquals(R.string.jive_mood_very_sad, JiveMood.VERY_SAD.label())
        assertEquals(R.string.jive_mood_sad, JiveMood.SAD.label())
        assertEquals(R.string.jive_mood_neutral, JiveMood.NEUTRAL.label())
        assertEquals(R.string.jive_mood_happy, JiveMood.HAPPY.label())
        assertEquals(R.string.jive_mood_very_happy, JiveMood.VERY_HAPPY.label())
        assertEquals(R.string.jive_mood_ecstatic, JiveMood.ECSTATIC.label())
    }

    @Test
    fun `approved energy and sleepiness dictionaries map every domain state`() {
        assertEquals(R.string.jive_energy_exhausted, JiveEnergy.EXHAUSTED.label())
        assertEquals(R.string.jive_energy_very_tired, JiveEnergy.VERY_TIRED.label())
        assertEquals(R.string.jive_energy_tired, JiveEnergy.TIRED.label())
        assertEquals(R.string.jive_energy_normal, JiveEnergy.NORMAL.label())
        assertEquals(R.string.jive_sleepiness_awake, JiveSleepiness.AWAKE.label())
        assertEquals(R.string.jive_sleepiness_sleepy, JiveSleepiness.SLEEPY.label())
        assertEquals(R.string.jive_sleepiness_very_sleepy, JiveSleepiness.VERY_SLEEPY.label())
        assertEquals(R.string.jive_sleepiness_sleeping, JiveSleepiness.SLEEPING.label())
    }
}
