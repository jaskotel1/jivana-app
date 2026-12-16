package com.uniccomj.jivana.domain.model

/** Limits captured once when a cycle is created. */
data class HabitCyclePolicySnapshot(val skipLimit: Int, val pauseStartLimit: Int) {
    init {
        require(skipLimit >= 0)
        require(pauseStartLimit >= 0)
    }
}

object HabitCyclePolicyDefaults {
    val newCycle = HabitCyclePolicySnapshot(skipLimit = 3, pauseStartLimit = 2)
}

data class HabitAllowance(val limit: Int, val used: Int) {
    val remaining: Int get() = (limit - used).coerceAtLeast(0)
}
