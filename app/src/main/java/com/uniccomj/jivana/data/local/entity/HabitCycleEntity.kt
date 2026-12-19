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
        ForeignKey(entity = HabitEntity::class, parentColumns = ["id"], childColumns = ["habitId"]),
        ForeignKey(
            entity = HabitCycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["predecessorCycleId"]
        )
    ],
    indices = [
        Index(value = ["habitId", "startEpochDay", "id"]),
        Index(value = ["habitId", "openSlot"], unique = true),
        Index(value = ["predecessorCycleId"], unique = true)
    ]
)
data class HabitCycleEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val startEpochDay: Long,
    @ColumnInfo(defaultValue = JivanaMigrations.LegacySkipLimit)
    val skipLimit: Int,
    @ColumnInfo(defaultValue = JivanaMigrations.LegacyPauseStartLimit)
    val pauseStartLimit: Int,
    val archivedEpochDay: Long? = null,
    @ColumnInfo(defaultValue = "'LEGACY_WEEKDAYS'")
    val scheduleType: HabitScheduleType,
    @ColumnInfo(defaultValue = "127")
    val scheduledDaysMask: Int,
    val weeklyTarget: Int?,
    val scheduledThroughEpochDay: Long?,
    val closedThroughEpochDay: Long? = null,
    val openSlot: Int? = 1,
    val predecessorCycleId: String? = null
)
