package com.uniccomj.jivana.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.AppTopBar
import com.uniccomj.jivana.core.ui.components.ConfirmationDialog
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
internal fun NavigationTopBar(
    title: String,
    isSettings: Boolean,
    onSettings: () -> Unit,
    onBack: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    AppTopBar(title, onAction = {
        if (isSettings) onBack() else menuOpen = true
    }, isDetail = isSettings)
    if (menuOpen) {
        ConfirmationDialog(
            title = stringResource(R.string.ds_menu),
            message = stringResource(R.string.navigation_menu_description),
            confirmLabel = stringResource(R.string.settings_title),
            onConfirm = {
                menuOpen = false
                onSettings()
            },
            onDismiss = { menuOpen = false }
        )
    }
}

/** Honest entry content until the owning feature supplies its approved implementation. */
@Composable
internal fun SectionEntryScreen(@StringRes message: Int) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(JivanaSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium)
    ) {
        CozyCard { Text(stringResource(message)) }
    }
}
