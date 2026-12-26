package com.uniccomj.jivana.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "onboarding")
data class OnboardingEntity(val step: Int?, val outcome: String?, @PrimaryKey val id: Int = 0)
