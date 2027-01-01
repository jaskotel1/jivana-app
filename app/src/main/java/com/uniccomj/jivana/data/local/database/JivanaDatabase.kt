package com.uniccomj.jivana.data.local.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.uniccomj.jivana.data.local.dao.AchievementDao
import com.uniccomj.jivana.data.local.dao.CyclePointsDao
import com.uniccomj.jivana.data.local.dao.FailureRecoveryDao
import com.uniccomj.jivana.data.local.dao.HabitCapacityDao
import com.uniccomj.jivana.data.local.dao.HabitCycleDao
import com.uniccomj.jivana.data.local.dao.HabitDao
import com.uniccomj.jivana.data.local.dao.HabitHistoryDao
import com.uniccomj.jivana.data.local.dao.HabitPeriodDao
import com.uniccomj.jivana.data.local.dao.JiveReturnDao
import com.uniccomj.jivana.data.local.dao.OnboardingDao
import com.uniccomj.jivana.data.local.entity.AchievementClosureEntity
import com.uniccomj.jivana.data.local.entity.AchievementHomePresentationEntity
import com.uniccomj.jivana.data.local.entity.AchievementRecordEntity
import com.uniccomj.jivana.data.local.entity.AchievementSourceEntity
import com.uniccomj.jivana.data.local.entity.CycleCompletionEntity
import com.uniccomj.jivana.data.local.entity.CycleContinuationRequestEntity
import com.uniccomj.jivana.data.local.entity.CycleEaseRatingEntity
import com.uniccomj.jivana.data.local.entity.CycleFinalizationEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsEpochEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsEventEntity
import com.uniccomj.jivana.data.local.entity.CyclePointsPeriodEntity
import com.uniccomj.jivana.data.local.entity.CycleScheduleEntity
import com.uniccomj.jivana.data.local.entity.FailureEffectEntity
import com.uniccomj.jivana.data.local.entity.FailureReconciliationEntity
import com.uniccomj.jivana.data.local.entity.HabitCapacityEntity
import com.uniccomj.jivana.data.local.entity.HabitCompletionEntity
import com.uniccomj.jivana.data.local.entity.HabitCycleEntity
import com.uniccomj.jivana.data.local.entity.HabitCycleObservationEntity
import com.uniccomj.jivana.data.local.entity.HabitCyclePauseEntity
import com.uniccomj.jivana.data.local.entity.HabitDayInteractionEntity
import com.uniccomj.jivana.data.local.entity.HabitEntity
import com.uniccomj.jivana.data.local.entity.HabitPeriodEntity
import com.uniccomj.jivana.data.local.entity.HabitScheduleEntity
import com.uniccomj.jivana.data.local.entity.HabitSkipChangeEntity
import com.uniccomj.jivana.data.local.entity.HabitSlotGrantEntity
import com.uniccomj.jivana.data.local.entity.JiveReturnEntity
import com.uniccomj.jivana.data.local.entity.OnboardingEntity
import com.uniccomj.jivana.data.local.entity.ProfileActiveDateEntity

@Database(
    entities = [
        HabitScheduleEntity::class,
        HabitCompletionEntity::class,
        HabitDayInteractionEntity::class,
        HabitEntity::class,
        HabitCycleEntity::class,
        HabitCyclePauseEntity::class,
        HabitSkipChangeEntity::class,
        HabitPeriodEntity::class,
        HabitCycleObservationEntity::class,
        CyclePointsEventEntity::class,
        CyclePointsPeriodEntity::class,
        CyclePointsEpochEntity::class,
        FailureEffectEntity::class,
        FailureReconciliationEntity::class,
        CycleCompletionEntity::class,
        CycleScheduleEntity::class,
        CycleFinalizationEntity::class,
        CycleEaseRatingEntity::class,
        CycleContinuationRequestEntity::class,
        HabitCapacityEntity::class,
        ProfileActiveDateEntity::class,
        HabitSlotGrantEntity::class,
        JiveReturnEntity::class,
        OnboardingEntity::class,
        AchievementClosureEntity::class,
        AchievementHomePresentationEntity::class,
        AchievementRecordEntity::class,
        AchievementSourceEntity::class
    ],
    version = 15,
    autoMigrations = [
        AutoMigration(
            from = 12,
            to = 13
        ), AutoMigration(from = 13, to = 14), AutoMigration(from = 14, to = 15)
    ],
    exportSchema = true
)
abstract class JivanaDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitHistoryDao(): HabitHistoryDao
    abstract fun habitCycleDao(): HabitCycleDao
    abstract fun habitPeriodDao(): HabitPeriodDao
    abstract fun cyclePointsDao(): CyclePointsDao
    abstract fun failureRecoveryDao(): FailureRecoveryDao
    abstract fun habitCapacityDao(): HabitCapacityDao
    abstract fun jiveReturnDao(): JiveReturnDao
    abstract fun onboardingDao(): OnboardingDao
    abstract fun achievementDao(): AchievementDao
}
