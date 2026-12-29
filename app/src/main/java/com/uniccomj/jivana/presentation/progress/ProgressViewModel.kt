package com.uniccomj.jivana.presentation.progress

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.R
import com.uniccomj.jivana.domain.model.HabitProgress
import com.uniccomj.jivana.domain.model.ProgressSelection
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitProgressRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.SetHabitCompletionUseCase
import com.uniccomj.jivana.domain.usecase.correctionRejection
import com.uniccomj.jivana.presentation.habitcorrection.correctionRejectionText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class ProgressUiState(
    val data: HabitProgress? = null,
    val reading: Boolean = true,
    val readFailed: Boolean = false,
    val saving: Boolean = false,
    val pendingSelection: ProgressSelection? = null,
    val actionMessage: Int? = null
) {
    val canWrite get() = !reading && !readFailed && !saving
}

@HiltViewModel
internal class ProgressViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val repository: HabitProgressRepository,
    private val complete: SetHabitCompletionUseCase,
    private val time: BusinessTime
) : ViewModel() {
    private val mutable = MutableStateFlow(ProgressUiState())
    val state = mutable.asStateFlow()
    private var read: Job? = null
    private var current: ProgressSelection? = null
    private var preferred: String? = null

    fun start(preferredHabit: String?, fixed: ProgressSelection?) {
        if (current != null) return
        preferred = preferredHabit
        observe(fixed ?: ProgressSelection(saved[HabitKey], saved[CycleKey]), keepData = false)
    }

    fun select(selection: ProgressSelection) {
        if (current == selection) return
        saved[HabitKey] = selection.habitId
        saved[CycleKey] = selection.cycleId
        observe(selection, keepData = false)
    }

    fun retry() {
        current?.let { observe(it, keepData = true) }
    }

    private fun observe(selection: ProgressSelection, keepData: Boolean) {
        current = selection
        read?.cancel()
        mutable.update {
            it.copy(
                pendingSelection = if (keepData) it.pendingSelection else selection,
                reading = true,
                readFailed = false,
                actionMessage = it.actionMessage.takeIf { keepData }
            )
        }
        read = viewModelScope.launch {
            repository.observe(selection, preferred)
                .catch {
                    if (it !is IOException && it !is SQLiteException) throw it
                    mutable.update { state -> state.copy(reading = false, readFailed = true) }
                }
                .collect { data ->
                    mutable.update {
                        it.copy(
                            data = data,
                            reading = false,
                            readFailed = false,
                            pendingSelection = null
                        )
                    }
                    if (selection.cycleId == null) {
                        data.selected?.entry?.selection?.let {
                            saved[HabitKey] = it.habitId
                            saved[CycleKey] = it.cycleId
                            observe(it, keepData = true)
                        }
                    }
                }
        }
    }

    fun correct(date: LocalDate, completed: Boolean) {
        val state = mutable.value
        val history = state.data?.selected ?: return
        if (!state.canWrite || history.correctionRejection(date) != null) return
        mutable.update { it.copy(saving = true, actionMessage = null) }
        viewModelScope.launch {
            val result = try {
                time.write { complete(history.habit.id, date, completed, history.cycle.id) }
                R.string.progress_saved
            } catch (error: HabitOperationException.CompletionRejected) {
                correctionRejectionText(error.reason)
            } catch (_: IOException) {
                R.string.progress_save_failed
            } catch (_: SQLiteException) {
                R.string.progress_save_failed
            }
            mutable.update { it.copy(saving = false, reading = true, actionMessage = result) }
            retry()
        }
    }

    private companion object {
        const val HabitKey = "progress.habit"
        const val CycleKey = "progress.cycle"
    }
}
