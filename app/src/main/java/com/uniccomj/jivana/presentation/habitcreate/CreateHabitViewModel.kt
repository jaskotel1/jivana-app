package com.uniccomj.jivana.presentation.habitcreate

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.time.DeviceClock
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.HabitValidationError
import com.uniccomj.jivana.domain.usecase.HabitValidationException
import com.uniccomj.jivana.presentation.localDateChanges
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Suppress("TooManyFunctions") // Draft edits and recovery belong to the same creation flow.
@HiltViewModel
class CreateHabitViewModel @Inject constructor(
    private val createHabit: CreateHabitUseCase,
    private val savedState: SavedStateHandle,
    private val capacity: HabitCapacityRepository,
    private val time: BusinessTime = BusinessTime(DeviceClock())
) : ViewModel() {
    private val requestToken =
        savedState.get<String>(RequestKey) ?: UUID.randomUUID().toString().also {
            savedState[RequestKey] = it
        }
    private val mutableState = MutableStateFlow(
        CreateHabitUiState(
            configuring = savedState[ConfiguringKey] ?: false,
            name = savedState[NameKey] ?: "",
            description = savedState[DescriptionKey] ?: "",
            weekly = savedState[WeeklyKey] ?: false,
            weeklyTarget = savedState.get<Int>(WeeklyTargetKey)
                ?.takeIf { it in HabitSchedule.WeeklyTarget.AllowedTargets } ?: DefaultWeeklyTarget,
            startDate = savedState.get<Long>(StartDateKey)?.let(LocalDate::ofEpochDay),
            saved = savedState[SavedKey] ?: false,
            savedHabitId = savedState[SavedHabitIdKey],
            savedHabitName = savedState[SavedHabitNameKey],
            discarded = savedState[DiscardedKey] ?: false,
            hasDraft = savedState.get<String>(ChoiceKey) != null,
            saveFailure = if (savedState.get<Boolean>(CapacityBlockedKey) ==
                true
            ) {
                HabitSaveFailure.ACTIVE_HABIT
            } else {
                null
            }
        )
    )
    val state = mutableState.asStateFlow()
    internal val today = createHabit::today
    internal val dates = time.localDateChanges().map { today() }

    init {
        val draft = state.value
        if (!draft.finished && savedState.get<Boolean>(SaveAttemptedKey) == true) {
            mutableState.value = draft.copy(saving = true)
            viewModelScope.launch {
                mutableState.value = try {
                    createHabit.findSaved(requestToken)?.let { finishSave(it) } ?: draft
                } catch (_: IOException) {
                    draft.withStorageFailure()
                } catch (_: SQLiteException) {
                    draft.withStorageFailure()
                }
            }
        }
    }

    internal fun isCurrentChoice(template: HabitTemplate?) =
        savedState.get<String>(ChoiceKey) == (template?.id ?: CustomHabitChoice)

    internal fun requiresReplacement(template: HabitTemplate?): Boolean {
        val choice = savedState.get<String>(ChoiceKey)
        if (choice == null || isCurrentChoice(template)) return false
        val draft = state.value
        val initialTarget = HabitCatalog.asSequence().flatMap { it.templates.asSequence() }
            .firstOrNull { it.id == choice }?.suggestedWeeklyTarget
        return draft.name != savedState.get<String>(InitialNameKey).orEmpty() ||
            draft.description != savedState.get<String>(InitialDescriptionKey).orEmpty() ||
            draft.weekly != (initialTarget != null) ||
            draft.weeklyTarget != (initialTarget ?: DefaultWeeklyTarget) ||
            draft.startDate != null
    }

    internal fun openForm(
        template: HabitTemplate? = null,
        name: String = "",
        description: String = ""
    ) {
        val current = state.value
        if (current.configuring || current.busy || current.finished) return
        val id = template?.id ?: CustomHabitChoice
        val weeklyTarget = template?.suggestedWeeklyTarget
        val next = if (savedState.get<String>(ChoiceKey) == id) {
            current.copy(configuring = true)
        } else {
            savedState[ChoiceKey] = id
            savedState[InitialNameKey] = name
            savedState[InitialDescriptionKey] = description
            CreateHabitUiState(
                configuring = true,
                name = name,
                description = description,
                weekly = weeklyTarget != null,
                weeklyTarget = weeklyTarget ?: DefaultWeeklyTarget,
                saveFailure = current.saveFailure.takeIf { it == HabitSaveFailure.ACTIVE_HABIT }
            )
        }
        persistDraft(next.copy(hasDraft = true))
    }

    fun returnToCatalog() {
        if (!state.value.canEdit) return
        persistDraft(state.value.copy(configuring = false))
    }

    /** Terminal for this navigation entry; a fresh flow gets a new entry and request token. */
    fun discard() {
        if (state.value.busy || state.value.finished) return
        savedState.clearHabitDraft()
        savedState[DiscardedKey] = true
        mutableState.value = CreateHabitUiState(discarded = true)
    }

    fun updateName(value: String) = edit {
        copy(name = value, validationError = validationError.takeIf { it.isDateError() })
    }

    fun updateDescription(value: String) = edit { copy(description = value) }

    fun selectWeekly(weekly: Boolean) = edit { copy(weekly = weekly) }

    fun selectWeeklyTarget(target: Int) {
        if (target in HabitSchedule.WeeklyTarget.AllowedTargets) {
            edit { copy(weeklyTarget = target) }
        }
    }

    fun updateStartDate(date: LocalDate?) = edit {
        copy(startDate = date, validationError = validationError.takeUnless { it.isDateError() })
    }

    private inline fun edit(update: CreateHabitUiState.() -> CreateHabitUiState) {
        val current = state.value
        if (current.canEdit) {
            persistDraft(
                current.update().copy(
                    saveFailure = current.saveFailure.takeIf {
                        it == HabitSaveFailure.ACTIVE_HABIT
                    }
                )
            )
        }
    }

    private fun persistDraft(draft: CreateHabitUiState) {
        savedState[ConfiguringKey] = draft.configuring
        savedState[NameKey] = draft.name
        savedState[DescriptionKey] = draft.description
        savedState[WeeklyKey] = draft.weekly
        savedState[WeeklyTargetKey] = draft.weeklyTarget
        savedState[StartDateKey] = draft.startDate?.toEpochDay()
        mutableState.value = draft
    }

    fun save() {
        val input = state.value
        if (!input.canEdit || input.saveFailure == HabitSaveFailure.ACTIVE_HABIT) return
        val draft = input.copy(validationError = null, saveFailure = null)
        mutableState.value = draft.copy(saving = true)
        savedState[SaveAttemptedKey] = true
        viewModelScope.launch {
            mutableState.value = try {
                val schedule = if (input.weekly) {
                    HabitSchedule.WeeklyTarget(input.weeklyTarget)
                } else {
                    HabitSchedule.Daily
                }
                val habit = time.write {
                    createHabit.createWithSchedule(
                        name = input.name,
                        description = input.description,
                        schedule = schedule,
                        requestToken = requestToken,
                        startDate = input.startDate
                    )
                }
                finishSave(habit)
            } catch (error: HabitValidationException) {
                draft.copy(validationError = error.error)
            } catch (_: HabitOperationException.ActiveHabitLimitReached) {
                savedState[CapacityBlockedKey] = true
                draft.copy(saveFailure = HabitSaveFailure.ACTIVE_HABIT)
            } catch (_: HabitOperationException.RequestTokenConflict) {
                draft.copy(saveFailure = HabitSaveFailure.REQUEST_TOKEN)
            } catch (_: HabitOperationException.ClosedProfileDate) {
                draft.copy(validationError = HabitValidationError.CLOSED_START_DATE)
            } catch (_: IOException) {
                draft.withStorageFailure()
            } catch (_: SQLiteException) {
                draft.withStorageFailure()
            }
        }
    }

    fun checkAvailability() {
        val draft = state.value
        if (!draft.canEdit || draft.saveFailure != HabitSaveFailure.ACTIVE_HABIT) return
        mutableState.value =
            draft.copy(checkingAvailability = true, availabilityCheckFailed = false)
        viewModelScope.launch {
            mutableState.value = try {
                if (time.write { capacity.refresh() }.canCreate) {
                    savedState[CapacityBlockedKey] = false
                    draft.copy(saveFailure = null, availabilityCheckFailed = false)
                } else {
                    draft.copy(availabilityCheckFailed = false)
                }
            } catch (_: IOException) {
                draft.copy(availabilityCheckFailed = true)
            } catch (_: SQLiteException) {
                draft.copy(availabilityCheckFailed = true)
            }
        }
    }

    private fun finishSave(habit: Habit): CreateHabitUiState {
        savedState.clearHabitDraft()
        savedState[SavedKey] = true
        savedState[SavedHabitIdKey] = habit.id
        savedState[SavedHabitNameKey] = habit.name
        return CreateHabitUiState(
            saved = true,
            savedHabitId = habit.id,
            savedHabitName = habit.name
        )
    }

    private companion object {
        const val RequestKey = "habit.request"
        const val ChoiceKey = "habit.choice"
        const val InitialNameKey = "habit.initialName"
        const val InitialDescriptionKey = "habit.initialDescription"
        const val CapacityBlockedKey = "habit.capacityBlocked"
        const val ConfiguringKey = "habit.configuring"
        const val NameKey = "habit.name"
        const val DescriptionKey = "habit.description"
        const val WeeklyKey = "habit.weekly"
        const val WeeklyTargetKey = "habit.weeklyTarget"
        const val StartDateKey = "habit.startDate"
        const val SavedKey = "habit.saved"
        const val SavedHabitIdKey = "habit.savedId"
        const val SavedHabitNameKey = "habit.savedName"
        const val SaveAttemptedKey = "habit.saveAttempted"
        const val DiscardedKey = "habit.discarded"
    }
}

private fun SavedStateHandle.clearHabitDraft() {
    keys().filter { it != "habit.request" && it != "habit.saved" && it != "habit.discarded" }
        .forEach { remove<Any>(it) }
}

private fun CreateHabitUiState.withStorageFailure() =
    if (saveFailure == HabitSaveFailure.ACTIVE_HABIT) {
        copy(availabilityCheckFailed = true)
    } else {
        copy(saveFailure = HabitSaveFailure.STORAGE)
    }

internal fun HabitValidationError?.isDateError() =
    this == HabitValidationError.START_DATE_IN_PAST ||
        this == HabitValidationError.CLOSED_START_DATE
