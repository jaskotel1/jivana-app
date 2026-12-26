package com.uniccomj.jivana.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.AppTopBar
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.NavigationAction
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
internal fun NavigationTopBar(
    title: String,
    isSettings: Boolean,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    showTitle: Boolean = true
) {
    AppTopBar(
        title,
        onAction = onBack,
        isDetail = isSettings,
        showTitle = showTitle,
        actionSlot = {
            if (isSettings) NavigationAction(true, onBack) else NavigationMenuAction(onSettings)
        }
    )
}

@Composable
internal fun NavigationMenuAction(onSettings: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        NavigationAction(false) { menuOpen = true }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp,
            shadowElevation = 3.dp
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_title)) },
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_nav_settings),
                        null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                onClick = {
                    menuOpen = false
                    onSettings()
                }
            )
        }
    }
}

/** Honest entry content until the owning feature supplies its approved implementation. */
@Composable
internal fun SectionEntryScreen(
    @StringRes message: Int,
    action: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(JivanaSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium)
    ) {
        CozyCard { Text(stringResource(message)) }
        action()
    }
}
