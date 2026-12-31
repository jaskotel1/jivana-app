package com.uniccomj.jivana.presentation.habitcreate

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.FrequencySelector
import com.uniccomj.jivana.core.ui.components.JivanaTextField
import com.uniccomj.jivana.core.ui.components.RaisedPrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.HabitValidationError

@Composable
internal fun CreateHabitForm(
    state: CreateHabitUiState,
    viewModel: CreateHabitViewModel,
    onBack: () -> Unit
) {
    val today by viewModel.dates.collectAsStateWithLifecycle(initialValue = viewModel.today())
    val scroll = rememberScrollState()
    val nameFocus = remember { FocusRequester() }
    val dateFocus = remember { FocusRequester() }
    val dateSection = remember { BringIntoViewRequester() }
    val saveError = remember { BringIntoViewRequester() }
    LaunchedEffect(state.validationError, state.saveFailure, state.availabilityCheckFailed) {
        when {
            state.validationError.isDateError() -> {
                dateFocus.requestFocus()
                dateSection.bringIntoView()
            }

            state.validationError != null -> nameFocus.requestFocus()

            state.saveFailure != null -> saveError.bringIntoView()
        }
    }
    HabitCreationLayout(
        scroll = scroll,
        onBack = onBack,
        backEnabled = state.canEdit,
        backModifier = Modifier.testTag("habit_cancel"),
        action = { HabitFormAction(state, viewModel) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)) {
            CardHeading(stringResource(R.string.habit_form_details))
            CozyCard(border = BorderStroke(1.dp, HomeVisualTokens.LavenderBorder)) {
                HabitTextFields(
                    state,
                    viewModel::updateName,
                    viewModel::updateDescription,
                    nameFocus
                )
            }
        }
        FrequencySelector(
            weekly = state.weekly,
            weeklyTarget = state.weeklyTarget,
            onFrequencyChange = viewModel::selectWeekly,
            onTargetChange = viewModel::selectWeeklyTarget,
            enabled = state.canEdit
        )
        HabitStartDate(
            selectedDate = state.startDate,
            enabled = state.canEdit,
            today = today,
            error = state.validationError,
            onDateChange = viewModel::updateStartDate,
            modifier = Modifier.bringIntoViewRequester(dateSection),
            buttonModifier = Modifier.focusRequester(dateFocus)
        )
        state.saveFailure?.let {
            HabitSaveError(
                it,
                state.availabilityCheckFailed,
                Modifier.bringIntoViewRequester(saveError)
            )
        }
    }
}

@Composable
private fun HabitTextFields(
    state: CreateHabitUiState,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    nameFocus: FocusRequester
) {
    val nameError = when (state.validationError) {
        HabitValidationError.NAME_REQUIRED -> stringResource(R.string.habit_name_required)

        HabitValidationError.NAME_TOO_LONG -> stringResource(
            R.string.habit_name_too_long,
            CreateHabitUseCase.MaxNameLength
        )

        else -> null
    }
    JivanaTextField(
        value = state.name,
        onValueChange = onNameChange,
        label = stringResource(R.string.habit_name),
        placeholder = stringResource(R.string.habit_name_example),
        enabled = state.canEdit,
        errorMessage = nameError,
        modifier = Modifier.testTag("habit_name").focusRequester(nameFocus)
    )
    JivanaTextField(
        value = state.description,
        onValueChange = onDescriptionChange,
        label = stringResource(R.string.habit_description),
        placeholder = stringResource(R.string.habit_description_placeholder),
        minLines = 2,
        enabled = state.canEdit,
        modifier = Modifier.testTag("habit_description")
    )
}

@Composable
private fun HabitSaveError(
    failure: HabitSaveFailure,
    availabilityCheckFailed: Boolean,
    modifier: Modifier
) {
    val message = modifier.testTag("habit_save_error").semantics {
        liveRegion =
            LiveRegionMode.Polite
    }
    val colors = MaterialTheme.colorScheme
    if (failure == HabitSaveFailure.ACTIVE_HABIT) {
        Surface(message.fillMaxWidth(), MaterialTheme.shapes.medium, colors.tertiaryContainer) {
            Column(
                Modifier.padding(JivanaSpacing.Medium),
                verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(JivanaSpacing.Small),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(painterResource(R.drawable.ic_progress_lock), null, Modifier.size(24.dp))
                    Text(
                        stringResource(R.string.habit_capacity_title),
                        color = colors.onTertiaryContainer,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    stringResource(R.string.habit_capacity_draft_preserved),
                    color = colors.onTertiaryContainer,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (availabilityCheckFailed) {
                    Text(stringResource(R.string.habit_capacity_check_error), color = colors.error)
                }
            }
        }
    } else {
        Text(
            stringResource(
                if (failure == HabitSaveFailure.REQUEST_TOKEN) {
                    R.string.habit_token_conflict
                } else {
                    R.string.habit_save_error
                }
            ),
            color = colors.error,
            modifier = message
        )
    }
}

@Composable
private fun HabitFormAction(state: CreateHabitUiState, viewModel: CreateHabitViewModel) {
    val focus = LocalFocusManager.current
    if (state.saveFailure == HabitSaveFailure.ACTIVE_HABIT) {
        SecondaryButton(
            label = stringResource(
                if (state.checkingAvailability) {
                    R.string.habit_capacity_checking
                } else {
                    R.string.habit_capacity_check
                }
            ),
            onClick = {
                focus.clearFocus()
                viewModel.checkAvailability()
            },
            enabled = state.canEdit,
            modifier = Modifier.fillMaxWidth().testTag("habit_check_availability")
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
    } else {
        RaisedPrimaryButton(
            label = stringResource(
                if (state.saving) R.string.habit_saving else R.string.habit_save
            ),
            onClick = {
                focus.clearFocus()
                viewModel.save()
            },
            enabled = state.canEdit,
            busy = state.saving,
            modifier = Modifier.fillMaxWidth().testTag("habit_save"),
            icon = if (state.saving) null else R.drawable.ic_cozy_check
        )
    }
}
