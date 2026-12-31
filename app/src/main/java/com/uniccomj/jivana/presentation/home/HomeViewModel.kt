package com.uniccomj.jivana.presentation.home

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.R
import com.uniccomj.jivana.data.repository.SelectedHabitKey
import com.uniccomj.jivana.data.repository.homeSelectionPreferences
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.JiveReaction
import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitSkipException
import com.uniccomj.jivana.domain.repository.HabitSkipRejection
import com.uniccomj.jivana.domain.repository.HomeHabitAction
import com.uniccomj.jivana.domain.repository.HomeHabitActionResult
import com.uniccomj.jivana.domain.repository.HomeHabitActions
import com.uniccomj.jivana.domain.repository.HomeHabitContext
import com.uniccomj.jivana.domain.repository.HomeHabitSnapshotRepository
import com.uniccomj.jivana.presentation.habitcorrection.correctionRejectionText
import com.uniccomj.jivana.presentation.localDateChanges
import com.uniccomj.jivana.presentation.message.JiveMessageHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal data class HomeUiState(
    val snapshot: HomeHabitSnapshot? = null,
    val selectedHabitId: String? = null,
    val reading: Boolean = true,
    val readFailed: Boolean = false,
    val pending: HomePendingAction? = null,
    @param:StringRes val actionError: Int? = null
) {
    val selected get() = snapshot?.resolveSelection(selectedHabitId)
    val canWrite get() = !reading && !readFailed && pending == null
    val context: HomeHabitContext?
        get() {
            val habit = selected ?: return null
            val data = checkNotNull(snapshot)
            return HomeHabitContext(habit.habitId, habit.cycleId, data.date, data.zone)
        }
}

internal data class HomePendingAction(val context: HomeHabitContext, val action: HomeHabitAction)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class HomeViewModel @Inject constructor(
    repository: HomeHabitSnapshotRepository,
    private val actions: HomeHabitActions,
    private val capacity: HabitCapacityRepository,
    messageHistory: JiveMessageHistory,
    @ApplicationContext context: Context,
    private val environment: AppEnvironment
) : ViewModel() {
    private val selection = homeSelectionPreferences(context, environment.isLab)
    private val mutableState = MutableStateFlow(
        HomeUiState(selectedHabitId = selection.getString(SelectedHabitKey, null))
    )
    val state = mutableState.asStateFlow()
    private val mutableReactions = MutableSharedFlow<JiveReaction>(extraBufferCapacity = 1)
    val reactions = mutableReactions.asSharedFlow()
    private val messages = HomeMessagePresenter(viewModelScope, messageHistory, environment.isLab)
    val message = messages.selection
    private val observation = MutableStateFlow(0L)
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var selectionVersion = 0L
    private var confirmed: HomeConfirmedAction? = null
    private var homeVisible = false
    private var visitVersion = 0L

    fun setHomeVisible(visible: Boolean) {
        if (homeVisible != visible) {
            homeVisible = visible
            visitVersion++
            messages.visit(visible, state.value)
        }
    }

    fun acknowledgeGrants(ids: Set<HabitSlotGrantId>) {
        viewModelScope.launch {
            try {
                capacity.acknowledgePresented(ids)
            } catch (_: IOException) {
                // Room still exposes the unacknowledged grant on the next visit.
            } catch (_: SQLiteException) {
                // Room still exposes the unacknowledged grant on the next visit.
            }
        }
    }

    init {
        viewModelScope.launch {
            observation.flatMapLatest { revision ->
                repository.observe(refreshes)
                    .map<HomeHabitSnapshot, Pair<Long, HomeHabitSnapshot?>> { revision to it }
                    .catch { error ->
                        if (error !is SQLiteException && error !is IOException) throw error
                        emit(revision to null)
                    }
            }.collect { (revision, snapshot) ->
                if (revision == observation.value) acceptSnapshot(snapshot)
            }
        }
    }

    suspend fun refreshWhileResumed() {
        environment.businessTime.localDateChanges().collect { refreshes.emit(Unit) }
    }

    fun select(habitId: String) {
        val current = state.value
        if (habitId == current.selectedHabitId ||
            current.snapshot?.habits?.any { it.habitId == habitId } != true
        ) {
            return
        }
        selectionVersion++
        saveSelection(habitId)
        mutableState.value = current.copy(selectedHabitId = habitId, actionError = null)
        messages.update(state.value)
    }

    internal fun showCreatedHabit(habitId: String) {
        selectionVersion++
        saveSelection(habitId)
        mutableState.value = state.value.copy(selectedHabitId = habitId, actionError = null)
        reload()
    }

    fun retry() {
        if (state.value.pending == null) reload()
    }

    fun execute(context: HomeHabitContext, action: HomeHabitAction) {
        val current = state.value
        if (!current.canWrite) return
        if (context != current.context) {
            mutableState.value = current.copy(actionError = R.string.home_action_stale)
            return
        }
        val version = selectionVersion
        val visit = visitVersion
        mutableState.value = current.copy(
            pending = HomePendingAction(context, action),
            actionError = null
        )
        viewModelScope.launch {
            val error = perform(context, action, version, visit)
            val afterWrite = state.value
            mutableState.value = afterWrite.copy(
                actionError = error.takeIf {
                    version == selectionVersion &&
                        afterWrite.context == context
                }
            )
            reload(clearPending = false)
        }
    }

    private suspend fun perform(
        context: HomeHabitContext,
        action: HomeHabitAction,
        version: Long,
        visit: Long
    ): Int? = try {
        val result = actions.execute(context, action)
        confirmed = HomeConfirmedAction(context, action, result, version, visit)
        null
    } catch (error: HabitOperationException.CompletionRejected) {
        correctionRejectionText(error.reason)
    } catch (error: HabitOperationException.PauseChangeRejected) {
        pauseRejectionText(error.reason)
    } catch (error: HabitSkipException) {
        when (error.reason) {
            HabitSkipRejection.LIMIT_REACHED -> R.string.habit_skip_limit_changed
            HabitSkipRejection.REQUEST_CONFLICT -> R.string.home_action_stale
            HabitSkipRejection.INACTIVE_CYCLE -> R.string.habit_skip_inactive
            HabitSkipRejection.INELIGIBLE_PERIOD -> R.string.habit_skip_ineligible
        }
    } catch (_: HabitOperationException.ActiveHabitsChanged) {
        R.string.home_action_stale
    } catch (_: HabitOperationException.ClosedProfileDate) {
        R.string.home_action_stale
    } catch (_: IOException) {
        R.string.habit_management_error
    } catch (_: SQLiteException) {
        R.string.habit_management_error
    }

    private fun reload(clearPending: Boolean = true) {
        val current = state.value
        mutableState.value = current.copy(
            reading = true,
            readFailed = false,
            pending = current.pending.takeUnless { clearPending }
        )
        observation.value++
    }

    private fun acceptSnapshot(snapshot: HomeHabitSnapshot?) {
        val current = state.value
        if (snapshot == null) {
            confirmed = null
            // A failed observation can arrive while a Room write is still in flight.
            mutableState.value = current.copy(
                reading = false,
                readFailed = true,
                pending = current.pending.takeUnless { current.reading }
            )
            messages.update(state.value)
            return
        }
        val selected = snapshot.resolveSelection(current.selectedHabitId)
        if (selected?.habitId != current.selectedHabitId) saveSelection(selected?.habitId)
        val ready = current.copy(
            snapshot = snapshot,
            selectedHabitId = selected?.habitId,
            reading = false,
            readFailed = false,
            pending = current.pending.takeUnless { current.reading }
        )
        mutableState.value = ready
        val action = confirmed?.takeIf {
            ready.context == it.context && selectionVersion == it.selectionVersion
        }
        confirmed = null
        val completion = action?.action as? HomeHabitAction.Completion
        if (action?.result == HomeHabitActionResult.RECORDED && completion != null &&
            selected?.currentCycle?.completedDates?.contains(completion.date) == true
        ) {
            mutableReactions.tryEmit(JiveReaction.CELEBRATING)
        }
        messages.update(ready, action?.takeIf { visitVersion == it.visitVersion }?.message(ready))
    }

    private fun saveSelection(habitId: String?) {
        selection.edit().putString(SelectedHabitKey, habitId).apply()
    }
}
