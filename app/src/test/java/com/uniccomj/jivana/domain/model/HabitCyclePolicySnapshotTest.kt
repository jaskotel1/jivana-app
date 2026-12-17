package com.uniccomj.jivana.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class HabitCyclePolicySnapshotTest {
    @Test
    fun `zero is valid and negative limits are rejected independently`() {
        val policy = HabitCyclePolicySnapshot(skipLimit = 0, pauseStartLimit = 0)
        assertEquals(0, policy.skipLimit)
        assertEquals(0, policy.pauseStartLimit)
        assertThrows(IllegalArgumentException::class.java) {
            HabitCyclePolicySnapshot(skipLimit = -1, pauseStartLimit = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HabitCyclePolicySnapshot(skipLimit = 0, pauseStartLimit = -1)
        }
    }
}
