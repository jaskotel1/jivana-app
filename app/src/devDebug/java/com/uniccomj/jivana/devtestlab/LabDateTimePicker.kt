package com.uniccomj.jivana.devtestlab

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LabDateTimePicker(
    now: ZonedDateTime,
    onDismiss: () -> Unit,
    onSet: (LocalDateTime) -> Unit
) {
    var day by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectedDay = day
    if (selectedDay == null) {
        val date = rememberDatePickerState(
            initialSelectedDateMillis = now.toLocalDate().atStartOfDay(
                ZoneOffset.UTC
            ).toInstant().toEpochMilli(),
            yearRange = minOf(now.year, 1900)..maxOf(now.year + 1, 2100)
        )
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                PrimaryButton(
                    stringResource(R.string.lab_next),
                    {
                        day = date.selectedDateMillis?.let {
                            Instant.ofEpochMilli(
                                it
                            ).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        }
                    },
                    enabled = date.selectedDateMillis != null
                )
            },
            dismissButton = {
                SecondaryButton(stringResource(R.string.lab_cancel), onDismiss, textOnly = true)
            }
        ) {
            DatePicker(date)
        }
    } else {
        val time = rememberTimePickerState(now.hour, now.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.lab_set_time)) },
            text = { TimeInput(time) },
            confirmButton = {
                PrimaryButton(
                    stringResource(R.string.lab_apply),
                    { onSet(LocalDate.ofEpochDay(selectedDay).atTime(time.hour, time.minute)) }
                )
            },
            dismissButton = {
                SecondaryButton(stringResource(R.string.lab_cancel), onDismiss, textOnly = true)
            }
        )
    }
}
