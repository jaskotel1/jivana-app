package com.uniccomj.jivana.devtestlab

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.data.repository.awaitHomeSnapshotRefresh
import com.uniccomj.jivana.di.AppEnvironment
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeJiveReturnSession
import com.uniccomj.jivana.domain.model.JiveReturnEvidence
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class LabPanelState(
    val isLab: Boolean,
    val busy: Boolean = false,
    val readout: LabReadout? = null,
    val freshReturn: JiveReturnEvidence? = null,
    val failed: Boolean = false,
    val restartRequired: Boolean = false
)

@HiltViewModel
@Suppress("TooManyFunctions")
internal class LabViewModel @Inject constructor(
    private val environment: AppEnvironment,
    private val store: Lazy<LabStore>,
    private val actions: Lazy<LabScenarioActions>
) : ViewModel() {
    private val mutable = MutableStateFlow(LabPanelState(environment.isLab))
    val state = mutable.asStateFlow()
    private var returnSession = HomeJiveReturnSession()
    private var retryAction: (suspend () -> Unit)? = null

    init {
        if (environment.isLab) {
            inspect()
            refreshOnDeviceTime()
        }
    }

    fun now(): ZonedDateTime =
        if (environment.isLab) environment.labClock.reading() else ZonedDateTime.now()

    fun inspect() = run { present(store.get().inspect()) }

    fun switchSession() = run {
        withContext(Dispatchers.IO) {
            environment.businessTime.write { environment.selectForNextStart(!environment.isLab) }
        }
        mutable.update { it.copy(restartRequired = true) }
    }

    fun setTime(local: LocalDateTime) {
        val desired = labTime(local, now().zone)
        changeTime { desired }
    }

    fun advance(days: Long) = changeTime { now().plusDays(days) }

    fun restoreDeviceTime() = changeTime { null }

    fun prepare(scenario: LabScenario) = run {
        val readout = store.get().update(replace = true) {
            LabState(scenario.prepare(actions.get()), scenario.id)
        }
        present(readout, resetSession = true)
    }

    fun reset() = run {
        val readout = store.get().update(replace = true) { LabState() }
        present(readout, resetSession = true)
    }

    fun addWeeklyHabit() = run {
        present(
            store.get().update { before ->
                val scenario = LabScenarios.entries.first { it.id == before.scenarioId }
                check(scenario.canAddSecondHabit)
                actions.get().create(
                    "B · WEEKLY_TARGET",
                    HabitSchedule.WeeklyTarget(3),
                    scenario.key("second")
                )
                before
            }
        )
    }

    fun actOnCycle(habitId: String, cycleId: String, action: LabAction) {
        val key = "lab/manual/${UUID.randomUUID()}"
        run {
            present(
                store.get().update { before ->
                    val habit = actions.get().settle().habits.firstOrNull {
                        it.habitId == habitId && it.cycleId == cycleId
                    }
                    actions.get().apply(checkNotNull(habit), action, key)
                    before
                }
            )
        }
    }

    fun retry() {
        retryAction?.let { run(it) }
    }

    private fun changeTime(target: () -> ZonedDateTime?) = run {
        present(store.get().update { state -> state.copy(simulated = target()) })
    }

    private fun refreshOnDeviceTime() {
        viewModelScope.launch {
            state.map { panel ->
                panel.readout?.takeIf {
                    !panel.busy && !panel.restartRequired && it.state.simulated == null
                }?.snapshot
            }.distinctUntilChanged().collectLatest { snapshot ->
                if (snapshot != null) {
                    environment.labClock.awaitHomeSnapshotRefresh(
                        snapshot.date,
                        snapshot.zone,
                        snapshot.nextMotivationRefreshAt
                    )
                    inspect()
                }
            }
        }
    }

    private fun present(readout: LabReadout, resetSession: Boolean = false) {
        if (resetSession) returnSession = HomeJiveReturnSession()
        val fresh = returnSession.accept(readout.snapshot)
        mutable.update {
            it.copy(
                readout = readout,
                freshReturn = fresh ?: it.freshReturn?.takeIf { old ->
                    !resetSession && readout.snapshot.returnEvidence == old
                }
            )
        }
    }

    private fun run(action: suspend () -> Unit) {
        if (state.value.busy || state.value.restartRequired) return
        retryAction = action
        mutable.update { it.copy(busy = true, failed = false) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: IOException) {
                fail(error)
            } catch (error: SQLiteException) {
                fail(error)
            } catch (error: IllegalArgumentException) {
                fail(error)
            } catch (error: IllegalStateException) {
                fail(error)
            } finally {
                mutable.update { it.copy(busy = false) }
            }
        }
    }

    private fun fail(error: Throwable) {
        Log.w("DevTestLab", "LAB operation failed", error)
        mutable.update { it.copy(failed = true) }
    }
}
