package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface HomeHabitSnapshotRepository {
    /** Refresh on entry, Room commits, motivation boundaries and caller signals such as resume. */
    fun observe(refreshes: Flow<Unit> = emptyFlow()): Flow<HomeHabitSnapshot>
}
