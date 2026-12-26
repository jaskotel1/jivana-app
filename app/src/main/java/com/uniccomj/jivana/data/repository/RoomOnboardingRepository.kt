package com.uniccomj.jivana.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.OnboardingEntity
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.OnboardingProgress
import com.uniccomj.jivana.domain.model.OnboardingProgress.Finished
import com.uniccomj.jivana.domain.model.OnboardingProgress.Reading
import com.uniccomj.jivana.domain.model.OnboardingStep
import com.uniccomj.jivana.domain.repository.OnboardingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal class RoomOnboardingRepository(
    private val database: JivanaDatabase,
    private val hasPriorSelection: () -> Boolean
) : OnboardingRepository {
    @Inject
    constructor(
        database: JivanaDatabase,
        @ApplicationContext context: Context,
        environment: AppEnvironment
    ) : this(database, { hasPreviouslySelectedHabit(context, environment.isLab) })

    private val dao = database.onboardingDao()

    override suspend fun initialize(): OnboardingProgress = database.withTransaction {
        readOrInitialize()
    }

    override suspend fun save(from: Reading, to: OnboardingProgress): OnboardingProgress =
        database.withTransaction {
            val current = readOrInitialize()
            if (current == from) persist(to) else current
        }

    private suspend fun readOrInitialize(): OnboardingProgress {
        dao.read()?.toProgress()?.let { return it }
        val hasPriorActivity = dao.hasPriorActivity() || hasPriorSelection()
        val initial = if (hasPriorActivity) {
            Finished.SKIPPED_ON_UPGRADE
        } else {
            Reading(OnboardingStep.WELCOME)
        }
        return persist(initial)
    }

    private suspend fun persist(progress: OnboardingProgress): OnboardingProgress {
        val record = when (progress) {
            is Reading -> OnboardingEntity(step = progress.step.number, outcome = null)
            is Finished -> OnboardingEntity(step = null, outcome = progress.storedValue)
        }
        dao.write(record)
        return progress
    }
}

private fun OnboardingEntity.toProgress(): OnboardingProgress? =
    Finished.entries.find { it.storedValue == outcome }
        ?: OnboardingStep.entries.find { it.number == step }?.let { Reading(it) }

private fun hasPreviouslySelectedHabit(context: Context, isLab: Boolean): Boolean {
    val preferences = homeSelectionPreferences(context, isLab)
    return (preferences.all[SelectedHabitKey] as? String)?.isNotBlank() == true
}

internal fun homeSelectionPreferences(context: Context, isLab: Boolean) =
    context.getSharedPreferences(
        if (isLab) "home_selection_lab" else "home_selection",
        Context.MODE_PRIVATE
    )

internal const val SelectedHabitKey = "habit_id"
