package com.uniccomj.jivana.presentation.habitcorrection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.repository.HabitCompletionRejection
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Both Home and a dated entry from Progress can supply the same cycle projection. */
internal fun HomeHabit.correctionEntries(today: LocalDate): List<HabitCorrectionEntry> {
    val cycle = currentCycle ?: return emptyList()
    val eligibleEarlierDates = cycle.cycle.calendar.activeDates.asReversed().filter {
        it < today && completionRejection(it) == null
    }
    return (listOf(today) + eligibleEarlierDates).map { date ->
        HabitCorrectionEntry(
            date = date,
            completed = date in cycle.completedDates,
            rejection = completionRejection(date),
            settled = cycle.skips.periods.any {
                it.settledOn != null && date >= it.id.startDate && date <= it.endDate
            }
        )
    }
}

@Composable
internal fun HabitCorrectionDialog(
    habitName: String,
    initialDate: LocalDate,
    entries: List<HabitCorrectionEntry>,
    enabled: Boolean,
    settledMessage: Int = R.string.home_correct_settled,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Boolean) -> Unit
) {
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(initialDate.toEpochDay()) }
    var confirmUndo by rememberSaveable { mutableStateOf(false) }
    val entry = entries.firstOrNull { it.date.toEpochDay() == selectedEpochDay }
    val canSave = enabled && entry != null && entry.rejection == null
    val undo = entry?.completed == true
    val formatter = dateFormatter()
    val dateLabel = LocalDate.ofEpochDay(selectedEpochDay).format(formatter)
    if (confirmUndo) {
        ConfirmationDialog(
            title = stringResource(R.string.home_correct_undo),
            message = stringResource(R.string.home_correct_confirm, habitName, dateLabel),
            confirmLabel = stringResource(R.string.home_correct_undo),
            onDismiss = { confirmUndo = false },
            onConfirm = {
                if (entry?.completed == true) onSave(entry.date, false)
                confirmUndo = false
            },
            enabled = canSave && undo,
            confirmModifier = Modifier.testTag("habit_correct_confirm")
        )
    } else {
        Dialog(onDismissRequest = onDismiss) {
            CozyCard(
                Modifier.heightIn(max = LocalConfiguration.current.screenHeightDp.dp - 64.dp)
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CardHeading(stringResource(R.string.home_correct))
                    Text(habitName)
                    CorrectionDateChoice(dateLabel, entries, formatter) { selectedEpochDay = it }
                    CorrectionEntryStatus(entry, settledMessage)
                    PrimaryButton(
                        stringResource(
                            if (undo) R.string.home_correct_undo else R.string.home_correct_add
                        ),
                        onClick = {
                            if (undo) confirmUndo = true else entry?.let { onSave(it.date, true) }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("habit_correct_save"),
                        enabled = canSave
                    )
                    SecondaryButton(
                        stringResource(R.string.habit_cancel),
                        onDismiss,
                        Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun CorrectionDateChoice(
    dateLabel: String,
    entries: List<HabitCorrectionEntry>,
    formatter: DateTimeFormatter,
    onDate: (Long) -> Unit
) {
    var choosing by remember { mutableStateOf(false) }
    Column {
        SecondaryButton(
            stringResource(R.string.home_correct_date, dateLabel),
            { choosing = true },
            Modifier.fillMaxWidth().testTag("habit_correct_date"),
            enabled = entries.size > 1
        )
        DropdownMenu(
            expanded = choosing,
            onDismissRequest = { choosing = false },
            modifier = Modifier.heightIn(max = 300.dp)
        ) {
            entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.date.format(formatter)) },
                    onClick = {
                        onDate(choice.date.toEpochDay())
                        choosing = false
                    },
                    modifier = Modifier.testTag("habit_correct_date_${choice.date}")
                )
            }
        }
    }
}

@Composable
private fun CorrectionEntryStatus(entry: HabitCorrectionEntry?, settledMessage: Int) {
    val label = when {
        entry == null -> R.string.home_action_stale
        entry.rejection != null -> correctionRejectionText(entry.rejection)
        entry.completed -> R.string.home_correct_recorded
        else -> R.string.home_correct_unrecorded
    }
    Text(stringResource(label))
    if (entry?.settled == true) Text(stringResource(settledMessage))
}

internal fun correctionRejectionText(reason: HabitCompletionRejection): Int = when (reason) {
    HabitCompletionRejection.FUTURE_DATE, HabitCompletionRejection.BEFORE_START,
    HabitCompletionRejection.AFTER_END -> R.string.home_correct_outside_cycle

    HabitCompletionRejection.PAUSED -> R.string.home_correct_paused_date

    HabitCompletionRejection.UNSCHEDULED -> R.string.home_no_obligation

    HabitCompletionRejection.ARCHIVED, HabitCompletionRejection.COMPLETED -> R.string.home_read_only

    HabitCompletionRejection.NOT_FOUND -> R.string.home_action_stale
}

@Composable
internal fun dateFormatter(): DateTimeFormatter =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(LocalConfiguration.current.locales[0])
