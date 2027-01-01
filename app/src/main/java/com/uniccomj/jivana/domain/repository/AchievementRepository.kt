package com.uniccomj.jivana.domain.repository

import com.uniccomj.jivana.domain.model.AchievementCollection
import com.uniccomj.jivana.domain.model.AchievementKey
import kotlinx.coroutines.flow.Flow

interface AchievementRepository {
    fun observe(): Flow<AchievementCollection>
    suspend fun acknowledgeHomeNotice(keys: List<AchievementKey>)
    suspend fun acknowledgeCollection(keys: List<AchievementKey>)
    fun observeCelebrations(): Flow<List<AchievementKey>>
    suspend fun acknowledgeCelebration(key: AchievementKey)
}
