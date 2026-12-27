package com.uniccomj.jivana.presentation.cyclecompletion

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.R
import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.domain.repository.CycleContinuationException
import com.uniccomj.jivana.domain.repository.CycleContinuationRejection
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.ManageCompletedCycleUseCase
import com.uniccomj.jivana.presentation.localDateChanges
import com.uniccomj.jivana.presentation.navigation.CycleIdArgument
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class CycleCompletionUiState(
    val result: HabitCycleResult? = null,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: Int? = null,
    val nextDate: LocalDate? = null,
    val rating: CycleEaseRating? = null,
    val showSuccessor: Boolean = false,
    val archiveSaved: Boolean = false
) {
    val showNextStep get() = nextDate != null && result?.canContinue == true
    val historical get() = result?.summary != null && !result.canContinue && !showSuccessor
}

@Suppress("TooManyFunctions") // State and events for one saved navigation entry.
@HiltViewModel
internal class CycleCompletionViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val completion: ManageCompletedCycleUseCase,
    private val time: BusinessTime
) : ViewModel() {
    private val cycleId = checkNotNull(saved.get<String>(CycleIdArgument))
    private val mutable = MutableStateFlow(
        CycleCompletionUiState(
            nextDate = saved.get<Long>(DraftDate)?.let(LocalDate::ofEpochDay),
            rating = saved.get<String>(DraftRating)?.let(CycleEaseRating::valueOf)
        )
    )
    val state = mutable.asStateFlow()
    private var operation: Job? = null

    val today: LocalDate get() = LocalDate.now(time.clock)

    suspend fun refreshWhileResumed() {
        time.localDateChanges().collect { refresh() }
    }

    fun refresh() {
        if (operation?.isActive == true) return
        operation = viewModelScope.launch { load() }
    }

    fun openContinuation() {
        val current = state.value
        val earliest = current.result?.earliestStart ?: return
        if (current.saving || current.nextDate != null) return
        selectDate(saved.get<Long>(RequestDate)?.let(LocalDate::ofEpochDay) ?: earliest)
    }

    fun closeContinuation() {
        saved.remove<Long>(DraftDate)
        mutable.value = state.value.copy(nextDate = null, error = null)
    }

    fun selectDate(date: LocalDate) {
        if (state.value.saving) return
        saved[DraftDate] = date.toEpochDay()
        mutable.value = state.value.copy(nextDate = date, error = null)
    }

    fun selectRating(rating: CycleEaseRating) {
        if (state.value.saving) return
        saved[DraftRating] = rating.name
        mutable.value = state.value.copy(rating = rating)
    }

    fun saveRating() {
        val rating = state.value.rating ?: return
        mutate { completion.saveRating(it, rating) }
    }

    fun archive() = mutate {
        saved[ArchiveRequested] = true
        completion.archive(it)
        mutable.value = state.value.copy(archiveSaved = true)
    }

    fun continueCycle() {
        val date = state.value.nextDate ?: return
        mutate {
            val requestEpoch = date.toEpochDay()
            val requestId = saved.get<String>(RequestId)
                .takeIf { saved.get<Long>(RequestDate) == requestEpoch }
                ?: UUID.randomUUID().toString()
            saved[RequestId] = requestId
            saved[RequestDate] = requestEpoch
            completion.continueCycle(it, date, requestId)
        }
    }

    private fun mutate(action: suspend (HabitCycleResult) -> Unit) {
        val result = state.value.result ?: return
        if (!result.canContinue || operation?.isActive == true) return
        mutable.value = state.value.copy(saving = true, error = null)
        operation = viewModelScope.launch {
            val error = mutationError { action(result) }
            load(error)
        }
    }

    private suspend fun load(actionError: Int? = null) {
        try {
            val result = completion.read(cycleId)
            val archiveSaved = state.value.archiveSaved ||
                (saved.get<Boolean>(ArchiveRequested) == true && result?.habit?.archivedAt != null)
            saved.remove<Boolean>(ArchiveRequested)
            val successorSaved = result?.successor != null && result.habit.archivedAt == null &&
                saved.get<String>(RequestId) != null
            val dateChanged = actionError == R.string.cycle_start_changed
            val nextDate = when {
                result?.canContinue != true -> null
                dateChanged -> result.earliestStart
                else -> state.value.nextDate
            }
            saved[DraftDate] = nextDate?.toEpochDay()
            mutable.value = state.value.copy(
                result = result,
                loading = false,
                saving = false,
                error = actionError,
                nextDate = nextDate,
                showSuccessor = successorSaved,
                archiveSaved = archiveSaved
            )
        } catch (_: IOException) {
            readFailed(actionError)
        } catch (_: SQLiteException) {
            readFailed(actionError)
        }
    }

    private fun readFailed(actionError: Int?) {
        mutable.value = state.value.copy(
            loading = false,
            saving = false,
            error = actionError ?: R.string.cycle_read_failed
        )
    }

    private suspend fun mutationError(action: suspend () -> Unit): Int? = try {
        action()
        null
    } catch (error: CycleContinuationException) {
        when (error.reason) {
            CycleContinuationRejection.START_DATE -> {
                saved.remove<String>(RequestId)
                saved.remove<Long>(RequestDate)
                R.string.cycle_start_changed
            }

            else -> R.string.cycle_context_changed
        }
    } catch (_: HabitOperationException.ActiveHabitsChanged) {
        R.string.cycle_context_changed
    } catch (_: HabitOperationException.ClosedProfileDate) {
        R.string.cycle_context_changed
    } catch (_: IOException) {
        R.string.cycle_write_failed
    } catch (_: SQLiteException) {
        R.string.cycle_write_failed
    }

    private companion object {
        const val DraftDate = "cycle.draftDate"
        const val DraftRating = "cycle.draftRating"
        const val RequestId = "cycle.requestId"
        const val RequestDate = "cycle.requestDate"
        const val ArchiveRequested = "cycle.archiveRequested"
    }
}
