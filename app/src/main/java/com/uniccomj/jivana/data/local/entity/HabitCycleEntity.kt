package com.uniccomj.jivana.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.uniccomj.jivana.data.local.database.JivanaMigrations

@Entity(
    tableName = "habit_cycles",
    foreignKeys = [
        ForeignKey(entity = HabitEntity::class, parentColumns = ["id"], childColumns = ["habitId"])
    ],
    indices = [Index(value = ["habitId"], unique = true)]
)
data class HabitCycleEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val startEpochDay: Long,
    @ColumnInfo(defaultValue = JivanaMigrations.LegacySkipLimit)
    val skipLimit: Int,
    @ColumnInfo(defaultValue = JivanaMigrations.LegacyPauseStartLimit)
    val pauseStartLimit: Int,
    val archivedEpochDay: Long? = null
)
