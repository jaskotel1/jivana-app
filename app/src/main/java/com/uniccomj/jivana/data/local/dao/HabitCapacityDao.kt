package com.uniccomj.jivana.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.uniccomj.jivana.data.local.entity.HabitCapacityEntity
import com.uniccomj.jivana.data.local.entity.HabitSlotGrantEntity
import com.uniccomj.jivana.data.local.entity.ProfileActiveDateEntity

@Dao
interface HabitCapacityDao {
    @Query("SELECT * FROM profile_habit_capacity WHERE profileId = :profileId")
    suspend fun profile(profileId: String): HabitCapacityEntity?

    @Insert
    suspend fun insertProfile(profile: HabitCapacityEntity)

    @Update
    suspend fun updateProfile(profile: HabitCapacityEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDates(dates: List<ProfileActiveDateEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM profile_active_dates WHERE profileId = :profileId")
    suspend fun countDates(profileId: String): Long

    @Insert
    suspend fun insertGrants(grants: List<HabitSlotGrantEntity>)

    @Query(
        "SELECT * FROM profile_habit_slot_grants WHERE profileId = :profileId ORDER BY thresholdNumber"
    )
    suspend fun grants(profileId: String): List<HabitSlotGrantEntity>

    @Query(
        """
        UPDATE profile_habit_slot_grants SET presentedAtEpochMillis = :presentedAt
        WHERE profileId = :profileId AND thresholdNumber = :number AND presentedAtEpochMillis IS NULL
        """
    )
    suspend fun acknowledge(profileId: String, number: Long, presentedAt: Long)
}
