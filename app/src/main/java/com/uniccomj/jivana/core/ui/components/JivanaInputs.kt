package com.uniccomj.jivana.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
fun JivanaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorMessage: String? = null,
    supportingMessage: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth().semantics {
            if (errorMessage != null) error(errorMessage)
        },
        shape = MaterialTheme.shapes.small,
        enabled = enabled,
        colors = OutlinedTextFieldDefaults.colors(
            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledBorderColor = MaterialTheme.colorScheme.outline,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledSupportingTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        isError = errorMessage != null,
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = (errorMessage ?: supportingMessage)?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = keyboardOptions
    )
}

@Composable
fun FrequencySelector(
    weekly: Boolean,
    weeklyTarget: Int,
    onFrequencyChange: (Boolean) -> Unit,
    onTargetChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)) {
        CardHeading(stringResource(R.string.habit_frequency))
        CozyCard(border = BorderStroke(1.dp, HomeVisualTokens.LavenderBorder)) {
            Column(
                Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)
            ) {
                FrequencyOption(false, !weekly, enabled) { onFrequencyChange(false) }
                FrequencyOption(true, weekly, enabled) { onFrequencyChange(true) }
            }
            if (weekly) WeeklyGoal(weeklyTarget, enabled, onTargetChange)
        }
        if (weekly) {
            Text(
                stringResource(R.string.habit_weekly_goal_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun FrequencyOption(
    weeklyOption: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier.fillMaxWidth()
            .testTag(if (weeklyOption) "habit_weekly" else "habit_daily")
            .actionFocus(interactions)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interactions,
                indication = ripple(),
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLowest,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface
    ) {
        Row(
            Modifier.padding(JivanaSpacing.Small),
            horizontalArrangement = Arrangement.spacedBy(JivanaSpacing.Small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
            Text(
                stringResource(
                    if (weeklyOption) R.string.habit_weekly_target else R.string.habit_every_day
                ),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun WeeklyGoal(weeklyTarget: Int, enabled: Boolean, onTargetChange: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = WeeklyGoalHeaderArrangement,
        verticalArrangement = Arrangement.spacedBy(JivanaSpacing.ExtraSmall)
    ) {
        CardHeading(stringResource(R.string.habit_weekly_goal))
        Text(
            pluralStringResource(R.plurals.habit_weekly_goal_times, weeklyTarget, weeklyTarget),
            color = colors.primary,
            style = MaterialTheme.typography.labelLarge
        )
    }
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        for (target in WeeklyTargetOptions) {
            val label = pluralStringResource(R.plurals.habit_weekly_goal_times, target, target)
            val selected = weeklyTarget == target
            FilterChip(
                selected = selected,
                onClick = { onTargetChange(target) },
                label = { Text(stringResource(R.string.habit_weekly_goal_number, target)) },
                enabled = enabled,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary,
                    selectedLabelColor = colors.onPrimary,
                    disabledContainerColor = colors.surfaceContainerHigh,
                    disabledSelectedContainerColor = colors.surfaceContainerHigh,
                    disabledLabelColor = colors.onSurfaceVariant
                ),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.defaultMinSize(
                    minWidth = JivanaSpacing.TouchTarget,
                    minHeight = JivanaSpacing.TouchTarget
                ).testTag("habit_target_$target").semantics { contentDescription = label }
            )
        }
    }
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    enabled: Boolean = true,
    confirmModifier: Modifier = Modifier,
    dismissLabel: String? = null
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = modifier.widthIn(max = 480.dp)
                .heightIn(max = LocalConfiguration.current.screenHeightDp.dp - 64.dp)
                .semantics { paneTitle = title },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            shadowElevation = 3.dp
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(JivanaSpacing.ExtraLarge),
                verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium)
            ) {
                ConfirmationHeading(title)
                Text(message)
                SecondaryButton(
                    dismissLabel ?: stringResource(R.string.habit_cancel),
                    onDismiss,
                    Modifier.fillMaxWidth()
                )
                if (destructive) {
                    DestructiveButton(
                        confirmLabel,
                        onConfirm,
                        confirmModifier.fillMaxWidth(),
                        enabled
                    )
                } else {
                    PrimaryButton(confirmLabel, onConfirm, confirmModifier.fillMaxWidth(), enabled)
                }
            }
        }
    }
}

/** Use in either a grid or a list when seven 48dp cells do not fit. */
@Composable
fun HabitCalendarDay(
    dateLabel: String,
    statusLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    Surface(
        modifier.actionFocus(interactions).selectable(
            selected = selected,
            enabled = enabled,
            role = Role.RadioButton,
            interactionSource = interactions,
            indication = ripple(),
            onClick = onClick
        ),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(if (selected) 2.dp else 1.dp, colors.outline),
        color = if (selected) colors.primaryContainer else colors.surface,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface
    ) {
        Column(Modifier.padding(JivanaSpacing.Small)) {
            Text(dateLabel, style = MaterialTheme.typography.bodyMedium)
            Text(statusLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

// FlowRow uses spacing to decide whether both labels fit before SpaceBetween positions them.
private val WeeklyGoalHeaderArrangement =
    object : Arrangement.Horizontal by Arrangement.SpaceBetween {
        override val spacing = JivanaSpacing.Small
    }

private val WeeklyTargetOptions = 1..7

@Composable
private fun ConfirmationHeading(title: String) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    CardHeading(title, Modifier.focusRequester(focus).focusable())
}
