package com.uniccomj.jivana.presentation.habitcreate

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.FrequencySelector
import com.uniccomj.jivana.core.ui.components.JivanaTextField
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.HabitValidationError

@Composable
fun CreateHabitRoute(
    viewModel: CreateHabitViewModel,
    onCreated: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    var expandedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var discardOpen by remember { mutableStateOf(false) }
    val screenState = rememberSaveableStateHolder()
    LaunchedEffect(state.saved, state.discarded) {
        if (state.saved) state.savedHabitName?.let(onCreated)
        if (state.saved || state.discarded) onBack()
    }
    val leaveFlow = {
        if (state.hasDraft) discardOpen = true else viewModel.discard()
    }
    BackHandler {
        when {
            state.saving -> Unit
            state.configuring -> viewModel.returnToCatalog()
            else -> leaveFlow()
        }
    }
    screenState.SaveableStateProvider(if (state.configuring) "form" else "catalog") {
        if (state.configuring) {
            CreateHabitForm(state, viewModel)
        } else {
            HabitCatalogScreen(
                expandedCategory = expandedCategory,
                onCategoryClick = { expandedCategory = it.takeUnless { it == expandedCategory } },
                onTemplateClick = viewModel::openForm,
                onCustomClick = { viewModel.openForm() },
                onBack = leaveFlow
            )
        }
    }
    if (discardOpen) {
        ConfirmationDialog(
            title = stringResource(R.string.navigation_discard_title),
            message = stringResource(R.string.navigation_discard_message),
            confirmLabel = stringResource(R.string.navigation_discard),
            onConfirm = {
                discardOpen = false
                viewModel.discard()
            },
            onDismiss = { discardOpen = false },
            destructive = true,
            confirmModifier = Modifier.testTag("habit_discard_confirm"),
            dismissLabel = stringResource(R.string.navigation_stay)
        )
    }
}

@Composable
private fun CreateHabitForm(state: CreateHabitUiState, viewModel: CreateHabitViewModel) {
    val scroll = rememberScrollState()
    val today by viewModel.dates.collectAsState(initial = viewModel.today())
    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(state.validationError) {
        if (state.validationError != null) {
            scroll.scrollTo(0)
            nameFocus.requestFocus()
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().wrapContentWidth().widthIn(
            max = JivanaSpacing.ContentMaxWidth
        ).imePadding().verticalScroll(
            scroll
        ).padding(JivanaSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.habit_create_title),
            style = MaterialTheme.typography.headlineSmall
        )
        HabitTextFields(state, viewModel::updateName, viewModel::updateDescription, nameFocus)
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
            onDateChange = viewModel::updateStartDate
        )
        state.saveFailure?.let { failure ->
            val message = when (failure) {
                HabitSaveFailure.ACTIVE_HABIT -> R.string.habit_active_limit
                HabitSaveFailure.REQUEST_TOKEN -> R.string.habit_token_conflict
                HabitSaveFailure.STORAGE -> R.string.habit_save_error
            }
            Text(
                stringResource(message),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("habit_save_error")
            )
        }
        HabitSaveButton(state, viewModel)
        SecondaryButton(
            label = stringResource(R.string.habit_catalog_back),
            onClick = viewModel::returnToCatalog,
            enabled = state.canEdit,
            modifier = Modifier.testTag("habit_cancel"),
            textOnly = true
        )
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
        singleLine = true,
        enabled = state.canEdit,
        errorMessage = nameError,
        modifier = Modifier.fillMaxWidth().testTag("habit_name").focusRequester(nameFocus)
    )
    JivanaTextField(
        value = state.description,
        onValueChange = onDescriptionChange,
        label = stringResource(R.string.habit_description),
        minLines = 3,
        enabled = state.canEdit,
        modifier = Modifier.fillMaxWidth().testTag("habit_description")
    )
}

@Composable
private fun HabitSaveButton(state: CreateHabitUiState, viewModel: CreateHabitViewModel) {
    val focus = LocalFocusManager.current
    PrimaryButton(
        label = stringResource(
            if (state.saving) R.string.habit_saving else R.string.habit_save
        ),
        onClick = {
            focus.clearFocus()
            viewModel.save()
        },
        enabled = state.canEdit,
        busy = state.saving,
        modifier = Modifier.fillMaxWidth().testTag("habit_save")
    )
}
