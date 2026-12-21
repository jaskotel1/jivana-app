package com.uniccomj.jivana.devtestlab

import android.content.res.Configuration
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.presentation.message.JiveMessageCatalog
import com.uniccomj.jivana.presentation.message.JiveMessageFamily
import com.uniccomj.jivana.presentation.message.JiveMessageSelection
import com.uniccomj.jivana.presentation.message.text
import java.util.Locale

@Composable
internal fun LabMessagePreview(state: LabPanelState) {
    val snapshot = state.readout?.snapshot
    var demonstration by rememberSaveable { mutableStateOf<JiveMessageFamily?>(null) }
    var variant by rememberSaveable { mutableStateOf(0) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selectedHabit by rememberSaveable { mutableStateOf<String?>(null) }
    var polish by rememberSaveable { mutableStateOf(true) }
    var showFallback by rememberSaveable { mutableStateOf(false) }
    SecondaryButton(stringResource(R.string.lab_message_choose), { selecting = true })
    DropdownMenu(expanded = selecting, onDismissRequest = { selecting = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.lab_message_snapshot)) },
            onClick = {
                demonstration = null
                selecting = false
            }
        )
        JiveMessageFamily.entries.forEach { family ->
            DropdownMenuItem(text = { Text(family.name) }, onClick = {
                demonstration = family
                variant = 0
                selecting = false
            })
        }
    }

    val family = demonstration
    val selected = if (family != null) {
        val date = snapshot?.date ?: java.time.LocalDate.of(2027, 1, 4)
        JiveMessageSelection(
            family,
            variant,
            date.takeIf {
                family ==
                    JiveMessageFamily.SCHEDULED_DATE
            }
        )
    } else {
        snapshot?.let { JiveMessageCatalog.home(it, selectedHabit, state.freshReturn).default }
    }
    if (family != null) {
        Text(stringResource(R.string.lab_message_demo))
        SecondaryButton(stringResource(R.string.lab_message_next), {
            variant = (variant + 1) % family.resources.size
        })
        SecondaryButton(stringResource(R.string.lab_message_fallback), {
            showFallback = !showFallback
        })
    } else {
        snapshot?.habits?.forEach { habit ->
            SecondaryButton(habit.habit.name, { selectedHabit = habit.habitId })
        }
    }
    SecondaryButton(stringResource(R.string.lab_message_language, if (polish) "PL" else "EN"), {
        polish = !polish
    })
    val selection = if (family != null &&
        showFallback
    ) {
        JiveMessageCatalog.fallback(family)
    } else {
        selected
    }
    if (selection != null) {
        val context = LocalContext.current
        val config = Configuration(LocalConfiguration.current)
        config.setLocale(if (polish) Locale.forLanguageTag("pl") else Locale.ENGLISH)
        Text(selection.variantId)
        Text(selection.text(context.createConfigurationContext(config)))
    }
}
