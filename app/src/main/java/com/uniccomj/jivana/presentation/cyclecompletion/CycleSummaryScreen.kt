package com.uniccomj.jivana.presentation.cyclecompletion

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.AppTopBar
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCreationBlock
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.domain.model.HabitCycleResultStatus
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.presentation.components.JiveHomeCharacter
import com.uniccomj.jivana.presentation.home.HabitSubtitle
import com.uniccomj.jivana.presentation.home.HomeCapacityGrant
import com.uniccomj.jivana.presentation.home.HomeRoomMessage
import com.uniccomj.jivana.presentation.home.JiveRoomScene
import com.uniccomj.jivana.presentation.home.homeDate
import com.uniccomj.jivana.presentation.jiveplayground.JiveVisualStateResolver

@Composable
internal fun CycleSummaryRoute(
    model: CycleCompletionViewModel,
    home: HomeHabitSnapshot?,
    addedHabitName: String?,
    fromProgress: Boolean,
    onBack: () -> Unit,
    onArchived: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onAddHabit: () -> Unit,
    onGrantsPresented: (Set<HabitSlotGrantId>) -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(model, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { model.refreshWhileResumed() }
    }
    LaunchedEffect(state.archiveSaved) {
        if (state.archiveSaved) onArchived()
    }
    val result = state.result
    val nextStep = state.showNextStep
    val up = if (nextStep) model::closeContinuation else onBack
    BackHandler(enabled = nextStep, onBack = up)
    val title = when {
        nextStep || state.showSuccessor -> R.string.cycle_continuation_title
        state.historical -> R.string.cycle_history_title
        else -> R.string.cycle_summary_title
    }
    val summaryScroll = rememberScrollState()
    Scaffold(topBar = { CycleTopBar(title, up) }) { insets ->
        Box(
            Modifier.fillMaxSize().padding(insets),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                nextStep && result != null -> NextCycleStep(result, state, model)

                state.showSuccessor && result?.successor != null -> NextCycleSaved(
                    result,
                    home?.capacity,
                    addedHabitName,
                    onAddHabit,
                    onGrantsPresented,
                    onOpenHabit
                )

                else -> Column(
                    Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxSize()
                        .testTag("cycle_summary_scroll").verticalScroll(summaryScroll),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (result?.summary != null) {
                        CycleSummaryContent(
                            result, state, model, home, addedHabitName, fromProgress,
                            onBack, onAddHabit, onGrantsPresented
                        )
                    } else {
                        CycleSummaryUnavailable(state, model::refresh, onBack)
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleTopBar(title: Int, onBack: () -> Unit) {
    val compact = compactCycleLayout()
    val typography = MaterialTheme.typography
    val style = if (compact && title == R.string.cycle_summary_title) {
        typography.titleMedium
    } else {
        typography.titleLarge
    }
    AppTopBar(
        stringResource(title),
        onBack,
        isDetail = true,
        startAlignedTitle = compact,
        titleStyle = style
    )
}

@Composable
private fun CycleSummaryUnavailable(
    state: CycleCompletionUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.loading) {
            LoadingState(stringResource(R.string.habit_loading))
        } else {
            val finalizing = state.result?.status == HabitCycleResultStatus.FINALIZING
            Text(
                stringResource(
                    state.error
                        ?: if (finalizing) R.string.home_finalizing else R.string.cycle_unavailable
                ),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            if (state.error != null || finalizing) {
                PrimaryButton(
                    stringResource(R.string.habit_retry),
                    onRetry,
                    Modifier.fillMaxWidth()
                )
            }
            SecondaryButton(stringResource(R.string.ds_back), onBack, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun CycleSummaryContent(
    result: HabitCycleResult,
    state: CycleCompletionUiState,
    model: CycleCompletionViewModel,
    home: HomeHabitSnapshot?,
    addedHabitName: String?,
    fromProgress: Boolean,
    onBack: () -> Unit,
    onAddHabit: () -> Unit,
    onGrantsPresented: (Set<HabitSlotGrantId>) -> Unit
) {
    val summary = checkNotNull(result.summary)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            stringResource(R.string.cycle_summary_completed),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge
        )
        CycleHabitHeading(result.habit.name)
        HabitSubtitle(
            stringResource(
                R.string.cycle_date_range,
                homeDate(result.cycle.startDate),
                homeDate(summary.lastActiveDate),
                pluralStringResource(
                    R.plurals.cycle_active_days,
                    HabitCycleLengthDays,
                    HabitCycleLengthDays
                )
            )
        )
    }
    CycleRoom(
        home?.condition?.takeIf { result.canContinue },
        summary.completionDates.isEmpty() || summary.consecutiveFailures > 0
    )
    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!result.canContinue) {
            CycleInfoCard(stringResource(R.string.cycle_read_only)) {
                HabitSubtitle(stringResource(R.string.cycle_read_only_details))
            }
        }
        CycleSummaryMetrics(summary, result.cycle.schedule)
        if (result.canContinue) {
            CycleCapacity(home?.capacity, onGrantsPresented)
            AddedHabitNotice(addedHabitName)
        }
        CycleRatingPanel(result, state, model)
        CycleActionError(state.error, model::refresh)
        if (result.canContinue) {
            CycleSummaryActions(result, state, model, home?.capacity, onBack, onAddHabit)
        } else {
            PrimaryButton(
                stringResource(
                    if (fromProgress) R.string.cycle_back_to_progress else R.string.ds_back
                ),
                onBack,
                Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun CycleHabitHeading(name: String) {
    Text(name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun CycleRoom(condition: JiveCondition?, difficult: Boolean) {
    val copy = condition?.let {
        stringResource(
            when {
                it.hidden -> R.string.cycle_jive_hidden
                difficult -> R.string.cycle_jive_difficult
                else -> R.string.cycle_jive_positive
            }
        )
    }
    HomeRoomMessage(copy, condition?.hidden == true, returning = false, tagPrefix = "cycle") {
        JiveRoomScene(Modifier.fillMaxWidth()) { characterModifier ->
            if (condition != null && !condition.hidden) {
                val visual = remember(condition) { JiveVisualStateResolver.resolve(condition) }
                JiveHomeCharacter(visualState = visual, modifier = characterModifier)
            }
        }
    }
}

@Composable
internal fun CycleCapacity(
    capacity: HabitCapacity?,
    onGrantsPresented: (Set<HabitSlotGrantId>) -> Unit
) {
    if (capacity == null) return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val active by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    if (active == Lifecycle.State.RESUMED) {
        HomeCapacityGrant(capacity, onGrantsPresented)
    }
    val blocked = when (capacity.creationBlock) {
        HabitCreationBlock.FULL -> R.string.home_capacity_full
        HabitCreationBlock.OVER_CAPACITY -> R.string.home_capacity_over
        HabitCreationBlock.MULTIPLE_HABITS_UNAVAILABLE -> R.string.home_capacity_unavailable
        null -> null
    }
    CycleInfoCard(
        stringResource(R.string.home_capacity_title),
        if (blocked == null) CycleInfoTone.Neutral else CycleInfoTone.Warning
    ) {
        HabitSubtitle(
            stringResource(
                R.string.home_capacity_counts,
                capacity.grantedSlots,
                capacity.occupiedSlots,
                capacity.freeSlots
            )
        )
        capacity.nextThreshold?.let {
            HabitSubtitle(
                stringResource(R.string.home_capacity_progress, it.completedDays, it.requiredDays)
            )
        }
        blocked?.let { HabitSubtitle(stringResource(it)) }
    }
}

@Composable
internal fun AddedHabitNotice(name: String?) {
    if (name != null) {
        Text(
            stringResource(R.string.cycle_habit_added, name),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
internal fun CycleActionError(error: Int?, onRetry: () -> Unit) {
    if (error == null) return
    Text(
        stringResource(error),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.error
    )
    if (error == R.string.cycle_read_failed || error == R.string.cycle_write_failed) {
        SecondaryButton(stringResource(R.string.habit_retry), onRetry, Modifier.fillMaxWidth())
    }
}

@Composable
private fun CycleSummaryActions(
    result: HabitCycleResult,
    state: CycleCompletionUiState,
    model: CycleCompletionViewModel,
    capacity: HabitCapacity?,
    onBack: () -> Unit,
    onAddHabit: () -> Unit
) {
    var confirmArchive by remember { mutableStateOf(false) }
    PrimaryButton(
        stringResource(R.string.cycle_continue),
        model::openContinuation,
        Modifier.fillMaxWidth().testTag("cycle_continue"),
        enabled = !state.saving
    )
    if (capacity?.canCreate == true) {
        SecondaryButton(
            stringResource(R.string.home_add_habit),
            onAddHabit,
            Modifier.fillMaxWidth().testTag("cycle_add_habit"),
            enabled = !state.saving
        )
    }
    SecondaryButton(stringResource(R.string.cycle_later), onBack, Modifier.fillMaxWidth())
    if (result.canArchive) {
        SecondaryButton(
            stringResource(R.string.cycle_manage),
            { confirmArchive = true },
            Modifier.fillMaxWidth(),
            enabled = !state.saving
        )
    }
    if (confirmArchive) {
        ConfirmationDialog(
            title = stringResource(R.string.cycle_archive_title),
            message = stringResource(R.string.cycle_archive_message, result.habit.name),
            confirmLabel = stringResource(R.string.habit_archive),
            onConfirm = {
                confirmArchive = false
                model.archive()
            },
            onDismiss = { confirmArchive = false },
            destructive = true,
            confirmModifier = Modifier.testTag("cycle_archive_confirm")
        )
    }
}
