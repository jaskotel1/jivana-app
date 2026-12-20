package com.uniccomj.jivana.data.repository

import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.domain.time.BusinessTime

/** Enter Room after any clock change has committed and published its new time. */
internal suspend fun <T> JivanaDatabase.withBusinessTime(
    time: BusinessTime,
    action: suspend () -> T
): T = time.write { withTransaction(action) }
