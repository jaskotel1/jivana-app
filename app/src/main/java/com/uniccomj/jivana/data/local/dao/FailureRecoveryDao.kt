package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.uniccomj.jivana.data.local.entity.FailureEffectEntity
import com.uniccomj.jivana.data.local.entity.FailureReconciliationEntity

@Dao
interface FailureRecoveryDao {
    @Query("SELECT * FROM failure_effects WHERE cycleId = :cycleId ORDER BY triggerEpochDay, id")
    suspend fun effects(cycleId: String): List<FailureEffectEntity>

    @Query("SELECT * FROM failure_effects WHERE id = :id")
    suspend fun effect(id: String): FailureEffectEntity?

    @Insert
    suspend fun insertEffect(effect: FailureEffectEntity)

    @Update
    suspend fun updateCoverage(effect: FailureEffectEntity)

    @Query("SELECT * FROM failure_reconciliations WHERE cycleId = :cycleId ORDER BY sequence")
    suspend fun reconciliations(cycleId: String): List<FailureReconciliationEntity>

    @Query(
        "SELECT * FROM failure_reconciliations WHERE cycleId = :cycleId AND signature = :signature"
    )
    suspend fun reconciliation(cycleId: String, signature: String): FailureReconciliationEntity?

    @Insert
    suspend fun insertReconciliation(reconciliation: FailureReconciliationEntity)
}
