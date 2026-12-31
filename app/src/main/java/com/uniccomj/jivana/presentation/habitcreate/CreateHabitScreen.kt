package com.uniccomj.jivana.presentation.habitcreate

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog

@Composable
fun CreateHabitRoute(
    viewModel: CreateHabitViewModel,
    onCreated: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var discardOpen by rememberSaveable { mutableStateOf(false) }
    val screenState = rememberSaveableStateHolder()
    val focus = LocalFocusManager.current
    LaunchedEffect(state.finished) {
        if (state.finished) {
            state.savedHabitId?.let { onCreated(it, state.savedHabitName.orEmpty()) }
            onBack()
        }
    }
    val leaveStep = {
        focus.clearFocus()
        when {
            state.busy -> Unit
            state.configuring -> viewModel.returnToCatalog()
            state.hasDraft -> discardOpen = true
            else -> viewModel.discard()
        }
    }
    BackHandler(onBack = leaveStep)
    screenState.SaveableStateProvider(if (state.configuring) "form" else "catalog") {
        if (state.configuring) {
            CreateHabitForm(state, viewModel, leaveStep)
        } else {
            HabitCatalogStep(viewModel, leaveStep) { screenState.removeState("form") }
        }
    }
    if (discardOpen) {
        DiscardHabitDraft(
            onConfirm = {
                discardOpen = false
                viewModel.discard()
            },
            onDismiss = { discardOpen = false }
        )
    }
}

@Composable
private fun HabitCatalogStep(
    viewModel: CreateHabitViewModel,
    onBack: () -> Unit,
    resetFormState: () -> Unit
) {
    var expandedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var replacement by rememberSaveable { mutableStateOf<String?>(null) }
    val resources = LocalResources.current
    val open: (HabitTemplate?) -> Unit = { template ->
        if (!viewModel.isCurrentChoice(template)) resetFormState()
        viewModel.openForm(
            template,
            template?.let { resources.getString(it.name) }.orEmpty(),
            template?.description?.let { resources.getString(it) }.orEmpty()
        )
    }
    HabitCatalogScreen(
        expandedCategory = expandedCategory,
        query = query,
        onQueryChange = { query = it },
        onCategoryClick = { expandedCategory = it.takeUnless { it == expandedCategory } },
        onChoice = { template ->
            if (viewModel.requiresReplacement(template)) {
                replacement = template?.id ?: CustomHabitChoice
            } else {
                open(template)
            }
        },
        onBack = onBack
    )
    replacement?.let { choice ->
        ReplaceHabitDraft(
            onConfirm = {
                replacement = null
                open(
                    HabitCatalog.asSequence().flatMap { it.templates.asSequence() }
                        .firstOrNull { it.id == choice }
                )
            },
            onDismiss = { replacement = null }
        )
    }
}

@Composable
private fun DiscardHabitDraft(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmationDialog(
        title = stringResource(R.string.habit_discard_title),
        message = stringResource(R.string.habit_discard_message),
        confirmLabel = stringResource(R.string.habit_discard_confirm),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        destructive = true,
        confirmModifier = Modifier.testTag("habit_discard_confirm"),
        dismissLabel = stringResource(R.string.habit_continue_editing)
    )
}

@Composable
private fun ReplaceHabitDraft(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmationDialog(
        title = stringResource(R.string.habit_replace_title),
        message = stringResource(R.string.habit_replace_message),
        confirmLabel = stringResource(R.string.habit_replace_confirm),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        destructive = true,
        confirmModifier = Modifier.testTag("habit_replace_confirm"),
        dismissLabel = stringResource(R.string.habit_continue_editing)
    )
}
