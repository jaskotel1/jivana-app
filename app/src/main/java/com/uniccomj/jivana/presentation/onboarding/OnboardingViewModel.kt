package com.uniccomj.jivana.presentation.onboarding

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.domain.model.OnboardingProgress
import com.uniccomj.jivana.domain.model.OnboardingProgress.Finished
import com.uniccomj.jivana.domain.model.OnboardingProgress.Reading
import com.uniccomj.jivana.domain.model.OnboardingStep
import com.uniccomj.jivana.domain.usecase.OnboardingJourney
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface OnboardingUiState {
    data object Loading : OnboardingUiState
    data object ReadError : OnboardingUiState
    data class Guide(
        val step: OnboardingStep,
        val saving: Boolean = false,
        val failedTarget: OnboardingProgress? = null
    ) : OnboardingUiState

    data object CheckingCapacity : OnboardingUiState
    data object CapacityError : OnboardingUiState
    data class Home(val handoff: OnboardingHandoff? = null) : OnboardingUiState
}

internal enum class OnboardingHandoff { OPEN_CATALOG, NO_FREE_SLOT }

@HiltViewModel
internal class OnboardingViewModel @Inject constructor(private val journey: OnboardingJourney) :
    ViewModel() {
    private val mutableState = MutableStateFlow<OnboardingUiState>(OnboardingUiState.Loading)
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun next(step: OnboardingStep) {
        save(step, step.next()?.let { Reading(it) } ?: Finished.VIEWED)
    }

    fun back(step: OnboardingStep) {
        step.previous()?.let { save(step, Reading(it)) }
    }

    fun skip(step: OnboardingStep) {
        save(step, Finished.SKIPPED)
    }

    fun retry() {
        when (val current = state.value) {
            OnboardingUiState.ReadError -> load()

            OnboardingUiState.CapacityError -> {
                mutableState.value = OnboardingUiState.CheckingCapacity
                viewModelScope.launch { checkCapacity() }
            }

            is OnboardingUiState.Guide -> current.failedTarget?.let { save(current.step, it) }

            else -> Unit
        }
    }

    fun goHome() {
        if (state.value == OnboardingUiState.CapacityError) {
            mutableState.value = OnboardingUiState.Home()
        }
    }

    fun consumeHandoff() {
        if (state.value is OnboardingUiState.Home) mutableState.value = OnboardingUiState.Home()
    }

    private fun load() {
        mutableState.value = OnboardingUiState.Loading
        viewModelScope.launch {
            mutableState.value = readLocalState(OnboardingUiState.ReadError) {
                when (val progress = journey.start()) {
                    is Reading -> OnboardingUiState.Guide(progress.step)
                    is Finished -> OnboardingUiState.Home()
                }
            }
        }
    }

    private fun save(step: OnboardingStep, target: OnboardingProgress) {
        val current = state.value as? OnboardingUiState.Guide ?: return
        if (current.step != step || current.saving) return
        mutableState.value = current.copy(saving = true, failedTarget = null)
        viewModelScope.launch {
            val result = readLocalState(current.copy(saving = false, failedTarget = target)) {
                when (val saved = journey.advance(Reading(step), target)) {
                    is Reading -> OnboardingUiState.Guide(saved.step)

                    is Finished -> if (saved == Finished.VIEWED && target == saved) {
                        OnboardingUiState.CheckingCapacity
                    } else {
                        OnboardingUiState.Home()
                    }
                }
            }
            mutableState.value = result
            if (result == OnboardingUiState.CheckingCapacity) checkCapacity()
        }
    }

    private suspend fun checkCapacity() {
        mutableState.value = readLocalState(OnboardingUiState.CapacityError) {
            val handoff = if (journey.canOpenCatalog()) {
                OnboardingHandoff.OPEN_CATALOG
            } else {
                OnboardingHandoff.NO_FREE_SLOT
            }
            OnboardingUiState.Home(handoff)
        }
    }

    private inline fun readLocalState(
        failure: OnboardingUiState,
        read: () -> OnboardingUiState
    ): OnboardingUiState = try {
        read()
    } catch (_: IOException) {
        failure
    } catch (_: SQLiteException) {
        failure
    }
}
