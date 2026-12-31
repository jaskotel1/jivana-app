package com.uniccomj.jivana.presentation.habitcreate

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.JivanaTextField
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.usecase.HabitValidationError
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun HabitStartDate(
    selectedDate: LocalDate?,
    enabled: Boolean,
    today: LocalDate,
    error: HabitValidationError?,
    onDateChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val focus = LocalFocusManager.current
    val date = selectedDate ?: today
    val formatted = date.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    )
    val label = if (date == today) {
        stringResource(R.string.habit_start_date_today_full, formatted)
    } else {
        formatted
    }
    val errorMessage = when (error) {
        HabitValidationError.START_DATE_IN_PAST -> stringResource(R.string.habit_start_date_past)
        HabitValidationError.CLOSED_START_DATE -> stringResource(R.string.habit_start_date_closed)
        else -> null
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)) {
        CardHeading(stringResource(R.string.habit_start_date))
        StartDateButton(label, errorMessage, enabled, buttonModifier) {
            focus.clearFocus()
            pickerOpen = true
        }
        if (errorMessage != null) {
            Text(
                errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
    if (pickerOpen) {
        key(today) {
            HabitCreationDatePicker(
                selectedDate = selectedDate,
                today = today,
                onDismiss = { pickerOpen = false },
                onConfirm = { chosen ->
                    onDateChange(chosen)
                    pickerOpen = false
                }
            )
        }
    }
}

@Composable
private fun StartDateButton(
    label: String,
    errorMessage: String?,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = JivanaSpacing.TouchTarget)
            .testTag("habit_start_date").semantics {
                if (errorMessage != null) error(errorMessage)
            },
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLowest,
        contentColor = if (enabled) colors.onSurface else colors.onSurfaceVariant,
        border = BorderStroke(1.dp, if (errorMessage == null) colors.outline else colors.error)
    ) {
        Row(
            Modifier.padding(JivanaSpacing.Small),
            horizontalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitIconTile(R.drawable.ic_cozy_calendar, colors.primaryContainer)
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            HabitChevron(ChevronForward)
        }
    }
}

@Composable
private fun HabitCreationDatePicker(
    selectedDate: LocalDate?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate?) -> Unit
) {
    val config = LocalConfiguration.current
    if (
        config.screenWidthDp < CalendarMinWidthDp || config.fontScale > CalendarMaxFontScale ||
        config.screenHeightDp < CalendarMinHeightDp
    ) {
        CompactHabitDatePicker(selectedDate ?: today, today, onDismiss, onConfirm)
    } else {
        CalendarHabitDatePicker(selectedDate ?: today, today, onDismiss, onConfirm)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarHabitDatePicker(
    initial: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate?) -> Unit
) {
    val firstYear = minOf(today.year, initial.year)
    val lastYear = maxOf(today.year, initial.year, DatePickerDefaults.YearRange.last)
    val earliestMillis = today.toPickerMillis()
    val selectableDates = remember(earliestMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= earliestMillis
            override fun isSelectableYear(year: Int) = year >= today.year
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.takeUnless { it < today }?.toPickerMillis(),
        initialDisplayedMonthMillis = maxOf(initial, today).toPickerMillis(),
        yearRange = firstYear..lastYear,
        selectableDates = selectableDates
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            SecondaryButton(
                label = stringResource(R.string.habit_date_picker_ok),
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onConfirm(
                            Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDate()
                        )
                    }
                },
                enabled = state.selectedDateMillis != null,
                modifier = Modifier.testTag("habit_date_confirm"),
                textOnly = true
            )
        },
        dismissButton = {
            SecondaryButton(
                stringResource(R.string.habit_start_date_use_today),
                { onConfirm(null) },
                textOnly = true
            )
            SecondaryButton(stringResource(R.string.habit_cancel), onDismiss, textOnly = true)
        },
        colors = DatePickerDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        DatePicker(
            state,
            title = {
                CardHeading(
                    stringResource(R.string.habit_start_date),
                    Modifier.padding(JivanaSpacing.Large)
                )
            },
            showModeToggle = true
        )
    }
}

@Composable
private fun CompactHabitDatePicker(
    initial: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate?) -> Unit
) {
    var day by rememberSaveable { mutableStateOf(initial.dayOfMonth.toString()) }
    var month by rememberSaveable { mutableStateOf(initial.monthValue.toString()) }
    var year by rememberSaveable { mutableStateOf(initial.year.toString()) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val parsed = parseDate(year, month, day)
    val endYear = maxOf(initial.year, today.year, LastCalendarYear)
    val date = parsed?.takeIf { it >= today && it.year <= endYear }
    val title = stringResource(R.string.habit_start_date)
    Dialog(onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.imePadding().padding(JivanaSpacing.Large).widthIn(max = 420.dp)
                .semantics { paneTitle = title },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(JivanaSpacing.Large),
                verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)
            ) {
                CardHeading(title)
                DateNumberField(day, { day = it }, R.string.habit_date_day, "habit_date_day")
                DateNumberField(month, {
                    month = it
                }, R.string.habit_date_month, "habit_date_month")
                DateNumberField(year, { year = it }, R.string.habit_date_year, "habit_date_year")
                if (submitted && date == null) {
                    CompactDateError(parsed != null && parsed < today)
                }
                SecondaryButton(
                    stringResource(R.string.habit_start_date_use_today),
                    { onConfirm(null) },
                    Modifier.fillMaxWidth()
                )
                SecondaryButton(
                    stringResource(R.string.habit_cancel),
                    onDismiss,
                    Modifier.fillMaxWidth()
                )
                PrimaryButton(
                    stringResource(R.string.habit_date_confirm),
                    onClick = { if (date == null) submitted = true else onConfirm(date) },
                    modifier = Modifier.fillMaxWidth().testTag("habit_date_confirm")
                )
            }
        }
    }
}

@Composable
private fun CompactDateError(past: Boolean) {
    val message = stringResource(
        if (past) R.string.habit_start_date_past else R.string.habit_date_invalid
    )
    Text(
        message,
        Modifier.semantics { error(message) },
        color = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun DateNumberField(
    value: String,
    onChange: (String) -> Unit,
    @StringRes label: Int,
    tag: String
) {
    JivanaTextField(
        value,
        onChange,
        stringResource(label),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.testTag(tag)
    )
}

private fun parseDate(year: String, month: String, day: String): LocalDate? = try {
    LocalDate.of(year.toInt(), month.toInt(), day.toInt())
} catch (_: DateTimeException) {
    null
} catch (_: NumberFormatException) {
    null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HabitDatePicker(
    selectedDate: LocalDate?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val initial = selectedDate ?: today
    val earliestMillis = today.toPickerMillis()
    val selectedMillis = selectedDate?.toPickerMillis()
    val firstYear = minOf(today.year, initial.year)
    val lastYear = maxOf(today.year, initial.year, DatePickerDefaults.YearRange.last)
    val selectableDates = remember(earliestMillis, selectedMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis >= earliestMillis || utcTimeMillis == selectedMillis
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toPickerMillis(),
        yearRange = firstYear..lastYear,
        selectableDates = selectableDates
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val instant = Instant.ofEpochMilli(millis)
                        onConfirm(instant.atOffset(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = state.selectedDateMillis != null,
                modifier = Modifier.testTag("habit_date_confirm")
            ) {
                Text(stringResource(R.string.habit_date_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.habit_cancel)) }
        }
    ) {
        DatePicker(state)
    }
}

private fun LocalDate.toPickerMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private const val LastCalendarYear = 2100
private const val CalendarMinWidthDp = 380
private const val CalendarMaxFontScale = 1.3f
private const val CalendarMinHeightDp = 620
