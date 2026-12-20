package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.uniccomj.jivana.data.local.entity.JiveReturnEntity

@Dao
interface JiveReturnDao {
    @Query("SELECT * FROM jive_returns ORDER BY id DESC LIMIT 1")
    suspend fun latest(): JiveReturnEntity?

    @Insert
    suspend fun insert(evidence: JiveReturnEntity): Long

    @Query("DELETE FROM jive_returns WHERE id < :id")
    suspend fun keepLatest(id: Long)

    @Query("UPDATE jive_returns SET valid = 0 WHERE valid = 1")
    suspend fun invalidate()
}
