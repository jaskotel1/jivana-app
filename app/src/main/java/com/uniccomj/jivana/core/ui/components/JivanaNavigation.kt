package com.uniccomj.jivana.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R

@Composable
fun BottomNavigationBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                .selectableGroup().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MainTab.entries.forEach { tab ->
                val active = tab == selected
                Box(
                    Modifier.weight(1f).defaultMinSize(minHeight = 58.dp)
                        .selectable(selected = active, role = Role.Tab, onClick = {
                            onSelect(tab)
                        }),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        Modifier.widthIn(max = 88.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        }
                    ) {
                        Column(
                            Modifier.defaultMinSize(minHeight = 58.dp)
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(
                                3.dp,
                                Alignment.CenterVertically
                            )
                        ) {
                            Icon(
                                painterResource(tab.icon(active)),
                                null,
                                Modifier.size(23.dp),
                                tint = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    NavigationInactive
                                }
                            )
                            Text(
                                stringResource(
                                    when (tab) {
                                        MainTab.Home -> R.string.home_title
                                        MainTab.Progress -> R.string.ds_progress
                                        MainTab.Jive -> R.string.ds_jive
                                    }
                                ),
                                Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun MainTab.icon(active: Boolean): Int = when (this) {
    MainTab.Home -> if (active) R.drawable.ic_nav_home_filled else R.drawable.ic_nav_home

    MainTab.Progress -> if (active) {
        R.drawable.ic_nav_progress_filled
    } else {
        R.drawable.ic_nav_progress
    }

    MainTab.Jive -> if (active) R.drawable.ic_nav_heart_filled else R.drawable.ic_nav_heart
}

@Composable
fun NavigationAction(isDetail: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 2.dp
    ) {
        IconButton(onClick, Modifier.size(48.dp)) {
            Icon(
                painterResource(if (isDetail) R.drawable.ic_nav_back else R.drawable.ic_nav_menu),
                stringResource(if (isDetail) R.string.ds_back else R.string.ds_menu),
                Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun AppTopBar(
    title: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    isDetail: Boolean = false,
    showTitle: Boolean = true,
    actionSlot: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            Modifier.fillMaxWidth().heightIn(
                min = 72.dp
            ).padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            if (showTitle) {
                Text(
                    title,
                    Modifier.align(Alignment.Center).padding(horizontal = 54.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
            }
            Box(Modifier.align(Alignment.CenterStart)) {
                if (actionSlot != null) actionSlot() else NavigationAction(isDetail, onAction)
            }
        }
    }
}

private val NavigationInactive = Color(0xFF51445A)
