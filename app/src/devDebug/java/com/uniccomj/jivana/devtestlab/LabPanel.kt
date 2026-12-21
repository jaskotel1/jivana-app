package com.uniccomj.jivana.devtestlab

import android.os.Process
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.DestructiveButton
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitCycleStatus
import com.uniccomj.jivana.domain.model.HabitMotivation
import com.uniccomj.jivana.domain.model.HomeHabit
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.delay

private enum class ConfirmLabChange { SWITCH, RESET, PREPARE, REAL_TIME }

@Composable
@Suppress("LongMethod")
internal fun LabPanel(model: LabViewModel, onClose: () -> Unit) {
    val state by model.state.collectAsState()
    var confirm by rememberSaveable { mutableStateOf<ConfirmLabChange?>(null) }
    var editingTime by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showReadout by rememberSaveable { mutableStateOf(false) }
    var showMessages by rememberSaveable { mutableStateOf(false) }
    val selected = LabScenarios.entries.firstOrNull {
        it.id == (selectedId ?: state.readout?.state?.scenarioId)
    } ?: LabScenarios.entries.first()
    val activity = LocalActivity.current
    val enabled = !state.busy && !state.restartRequired
    val simulated = state.readout?.state?.simulated
    val now by produceState(model.now(), simulated, state.readout) {
        while (true) {
            value = model.now()
            delay(1_000)
        }
    }

    BackHandler(enabled = !enabled) { }
    Surface(
        modifier = Modifier.padding(12.dp).widthIn(max = 540.dp).fillMaxWidth()
            .testTag("test_lab_panel"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.lab_title),
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge
                )
                SecondaryButton(
                    stringResource(R.string.lab_close),
                    onClose,
                    enabled = enabled,
                    textOnly = true
                )
            }
            LabClockStatus(state, simulated ?: now)
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.failed) {
                Text(
                    stringResource(R.string.lab_error),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error
                )
                SecondaryButton(
                    stringResource(R.string.habit_retry),
                    model::retry,
                    enabled = enabled
                )
            }
            if (state.restartRequired) {
                Text(stringResource(R.string.lab_restart_hint))
                PrimaryButton(stringResource(R.string.lab_close_app), {
                    activity?.finishAndRemoveTask()
                    Process.killProcess(Process.myPid())
                })
            } else if (state.isLab) {
                LabClockControls(
                    enabled && state.readout != null,
                    onEdit = { editingTime = true },
                    onAdvance = model::advance,
                    onRealTime = { confirm = ConfirmLabChange.REAL_TIME }
                )
                HorizontalDivider()
                LabScenarioPicker(selected, enabled) { selectedId = it.id }
                PrimaryButton(
                    stringResource(R.string.lab_prepare),
                    { confirm = ConfirmLabChange.PREPARE },
                    enabled = enabled
                )
                SecondaryButton(stringResource(R.string.lab_readout), {
                    showReadout = !showReadout
                }, enabled = enabled)
                if (showReadout) {
                    state.readout?.let {
                        LabResults(it, state.freshReturn?.sequence, model, enabled)
                    }
                }
                SecondaryButton(stringResource(R.string.lab_messages), {
                    showMessages = !showMessages
                }, enabled = enabled)
                if (showMessages) LabMessagePreview(state)
                HorizontalDivider()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DestructiveButton(
                        stringResource(R.string.lab_reset),
                        { confirm = ConfirmLabChange.RESET },
                        enabled = enabled
                    )
                    SecondaryButton(
                        stringResource(R.string.lab_exit),
                        { confirm = ConfirmLabChange.SWITCH },
                        enabled = enabled
                    )
                }
            } else {
                Text(stringResource(R.string.lab_entry_hint))
                PrimaryButton(
                    stringResource(R.string.lab_enter),
                    { confirm = ConfirmLabChange.SWITCH },
                    enabled = enabled
                )
            }
        }
    }

    if (editingTime) {
        LabDateTimePicker(now, onDismiss = { editingTime = false }) {
            editingTime = false
            model.setTime(it)
        }
    }
    confirm?.let { choice ->
        LabConfirmation(choice, state.isLab, selected, onDismiss = { confirm = null }) {
            confirm = null
            when (choice) {
                ConfirmLabChange.SWITCH -> model.switchSession()
                ConfirmLabChange.RESET -> model.reset()
                ConfirmLabChange.PREPARE -> model.prepare(selected)
                ConfirmLabChange.REAL_TIME -> model.restoreDeviceTime()
            }
        }
    }
}

@Composable
private fun LabClockStatus(state: LabPanelState, time: ZonedDateTime) {
    val locale = LocalConfiguration.current.locales[0]
    val date = time.format(
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale)
    )
    Text(
        stringResource(if (state.isLab) R.string.lab_isolated_data else R.string.lab_normal_data),
        Modifier.testTag("test_lab_data_mode"),
        style = MaterialTheme.typography.titleMedium
    )
    Text(
        stringResource(
            if (state.readout?.state?.simulated ==
                null
            ) {
                R.string.lab_device_clock
            } else {
                R.string.lab_virtual_clock
            },
            date,
            time.zone.id
        ),
        Modifier.testTag("test_lab_clock").semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun LabClockControls(
    enabled: Boolean,
    onEdit: () -> Unit,
    onAdvance: (Long) -> Unit,
    onRealTime: () -> Unit
) {
    SecondaryButton(stringResource(R.string.lab_set_time), onEdit, enabled = enabled)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1, 7, 30, 60).forEach { days ->
            SecondaryButton(
                if (days == 1) {
                    stringResource(R.string.lab_advance_day)
                } else {
                    stringResource(R.string.lab_advance_days, days)
                },
                { onAdvance(days.toLong()) },
                Modifier.testTag("test_lab_plus_$days"),
                enabled = enabled
            )
        }
    }
    SecondaryButton(stringResource(R.string.lab_real_time), onRealTime, enabled = enabled)
}

@Composable
private fun LabScenarioPicker(
    selected: LabScenario,
    enabled: Boolean,
    onSelect: (LabScenario) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(R.string.lab_scenario), style = MaterialTheme.typography.titleMedium)
        SecondaryButton(stringResource(selected.title), { expanded = true }, enabled = enabled)
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            LabScenarios.entries.forEach { scenario ->
                DropdownMenuItem(
                    text = { Text(stringResource(scenario.title)) },
                    onClick = {
                        expanded = false
                        onSelect(scenario)
                    }
                )
            }
        }
    }
}

@Composable
private fun LabResults(
    readout: LabReadout,
    freshReturn: Long?,
    model: LabViewModel,
    enabled: Boolean
) {
    val snapshot = readout.snapshot
    val capacity = snapshot.capacity
    Text(
        stringResource(
            R.string.lab_capacity_state,
            capacity.occupiedSlots,
            capacity.grantedSlots,
            capacity.qualifyingDays
        )
    )
    LabScenarios.entries.firstOrNull { it.id == readout.state.scenarioId }?.let {
        Text(stringResource(R.string.lab_loaded, stringResource(it.title)))
    }
    Text(
        stringResource(if (snapshot.condition.hidden) R.string.lab_hidden else R.string.lab_visible)
    )
    snapshot.returnEvidence?.let {
        Text(
            stringResource(
                R.string.lab_return_evidence,
                it.sequence,
                snapshot.habits.firstOrNull { habit -> habit.habitId == it.habitId }?.habit?.name
                    ?: it.habitId,
                it.periodId.startDate.toString(),
                it.revision
            ),
            Modifier.testTag("test_lab_return")
        )
    }
    if (freshReturn != null) Text(stringResource(R.string.lab_fresh_return, freshReturn))
    if (snapshot.habits.isEmpty()) {
        LabMotivationResult(
            snapshot.selectedMotivation(null),
            snapshot.zone
        )
    }
    snapshot.habits.forEach { habit ->
        Text(habit.habit.name, style = MaterialTheme.typography.titleMedium)
        LabMotivationResult(snapshot.motivationByHabit.getValue(habit.habitId), snapshot.zone)
        LabHabitResult(habit, readout.resetCounts[habit.cycleId] ?: 0, model, enabled)
    }
    if (LabScenarios.entries.any { it.id == readout.state.scenarioId && it.canAddSecondHabit }) {
        SecondaryButton(
            stringResource(R.string.lab_add_weekly),
            model::addWeeklyHabit,
            enabled = enabled && capacity.freeSlots > 0 && snapshot.habits.size == 1
        )
    }
}

@Composable
private fun LabMotivationResult(motivation: HabitMotivation, zone: ZoneId) {
    val context = motivation.context
    val missing = stringResource(R.string.lab_motivation_missing)
    Text(
        stringResource(
            R.string.lab_motivation_state,
            context.intensity.name,
            context.event.name,
            motivation.reason?.name ?: missing
        ),
        Modifier.testTag("test_lab_motivation")
    )
    Text(
        stringResource(
            R.string.lab_motivation_source,
            context.habitId ?: missing,
            context.cycleId ?: missing,
            context.periodId?.startDate?.toString() ?: missing
        )
    )
    val progress = motivation.progress ?: return
    val period = progress.period
    Text(
        stringResource(
            R.string.lab_motivation_inputs,
            period.effectiveTarget,
            period.completedDays,
            period.skipCount,
            period.requiredAfterSkip,
            progress.remainingOpportunities,
            progress.consecutiveFailures
        )
    )
    Text(
        stringResource(
            R.string.lab_motivation_feasibility,
            labYesNo(progress.fullTargetReachable),
            labYesNo(progress.thresholdReachable),
            labYesNo(motivation.canPromptForGoalToday)
        )
    )
    Text(
        stringResource(
            R.string.lab_motivation_deadline,
            motivation.validUntil?.atZone(zone)?.toString() ?: missing,
            motivation.nextChangeAt?.atZone(zone)?.toString() ?: missing
        )
    )
}

@Composable
private fun labYesNo(value: Boolean) =
    stringResource(if (value) R.string.lab_motivation_yes else R.string.lab_motivation_no)

@Composable
private fun LabHabitResult(
    habit: HomeHabit,
    resetCount: Int,
    model: LabViewModel,
    enabled: Boolean
) {
    val cycle = habit.currentCycle ?: return
    val progress = cycle.state.progress
    val activeDays = if (cycle.finalBalance != null) {
        cycle.cycle.calendar.activeDates.size
    } else {
        progress.activeDays
    }
    val period = cycle.skips.periods.lastOrNull { it.settledOn != null }
    Text(
        stringResource(
            R.string.lab_habit_result,
            activeDays,
            progress.status.name,
            cycle.finalBalance ?: cycle.balance,
            cycle.consecutiveFailures,
            resetCount
        )
    )
    if (period != null) {
        Text(
            stringResource(
                R.string.lab_last_period,
                period.id.startDate.toString(),
                period.outcome.name
            )
        )
    }
    Text(
        stringResource(
            R.string.lab_allowances,
            cycle.state.pauseAllowance.remaining,
            cycle.skips.remaining
        )
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val actions = listOf(
            Triple(
                R.string.lab_complete,
                LabAction.COMPLETE,
                habit.completionRejection(cycle.skips.onDate) == null
            ),
            Triple(
                R.string.lab_pause,
                LabAction.PAUSE,
                progress.status == HabitCycleStatus.ACTIVE && cycle.state.canStartPause
            ),
            Triple(R.string.lab_resume, LabAction.RESUME, cycle.state.canResume),
            Triple(R.string.lab_skip, LabAction.SKIP, cycle.skips.nextSkip != null),
            Triple(
                R.string.lab_undo_skip,
                LabAction.UNDO_SKIP,
                cycle.skips.activeSkips.any(cycle.skips::canUndo)
            ),
            Triple(R.string.lab_reset_points, LabAction.RESET_POINTS, cycle.finalBalance == null),
            Triple(
                R.string.lab_continue,
                LabAction.CONTINUE,
                cycle.resultStatus == HabitCycleResultStatus.FINALIZED
            )
        )
        actions.filter { it.third }.forEach { (label, action) ->
            SecondaryButton(
                stringResource(label),
                { model.actOnCycle(habit.habitId, cycle.cycle.id, action) },
                enabled = enabled
            )
        }
    }
}

@Composable
private fun LabConfirmation(
    change: ConfirmLabChange,
    isLab: Boolean,
    scenario: LabScenario,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val title = when (change) {
        ConfirmLabChange.SWITCH -> if (isLab) R.string.lab_exit else R.string.lab_enter
        ConfirmLabChange.RESET -> R.string.lab_reset
        ConfirmLabChange.PREPARE -> R.string.lab_prepare
        ConfirmLabChange.REAL_TIME -> R.string.lab_real_time
    }
    val message = when (change) {
        ConfirmLabChange.SWITCH -> stringResource(R.string.lab_switch_confirm)

        ConfirmLabChange.RESET -> stringResource(R.string.lab_reset_confirm)

        ConfirmLabChange.PREPARE -> stringResource(
            R.string.lab_prepare_confirm,
            stringResource(scenario.title)
        )

        ConfirmLabChange.REAL_TIME -> stringResource(R.string.lab_real_time_confirm)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(message) },
        confirmButton = { PrimaryButton(stringResource(title), onConfirm) },
        dismissButton = {
            SecondaryButton(stringResource(R.string.lab_cancel), onDismiss, textOnly = true)
        }
    )
}
