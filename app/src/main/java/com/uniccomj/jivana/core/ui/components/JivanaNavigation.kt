package com.uniccomj.jivana.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

/** Visual contract only. Routes, Settings menu contents and back stacks belong to JIV-130. */

@Composable
fun BottomNavigationBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
                .selectableGroup().padding(JivanaSpacing.ExtraSmall),
            horizontalArrangement = Arrangement.spacedBy(JivanaSpacing.ExtraSmall)
        ) {
            MainTab.entries.forEach { tab ->
                val interactions = remember { MutableInteractionSource() }
                val active = tab == selected
                val colors = MaterialTheme.colorScheme
                Surface(
                    Modifier.weight(1f).actionFocus(interactions).selectable(
                        selected = active,
                        role = Role.Tab,
                        interactionSource = interactions,
                        indication = ripple(),
                        onClick = { onSelect(tab) }
                    ),
                    shape = MaterialTheme.shapes.medium,
                    color = if (active) colors.primaryContainer else colors.surfaceContainer,
                    contentColor = if (active) {
                        colors.onPrimaryContainer
                    } else {
                        colors.onSurfaceVariant
                    },
                    border = if (active) BorderStroke(1.dp, colors.primary) else null
                ) {
                    Column(
                        Modifier.defaultMinSize(minHeight = 80.dp).padding(
                            horizontal = JivanaSpacing.ExtraSmall,
                            vertical = JivanaSpacing.Small
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(
                            JivanaSpacing.ExtraSmall,
                            Alignment.CenterVertically
                        )
                    ) {
                        TabSymbol(tab)
                        Text(
                            stringResource(
                                when (tab) {
                                    MainTab.Home -> R.string.home_title
                                    MainTab.Progress -> R.string.ds_progress
                                    MainTab.Jive -> R.string.ds_jive
                                }
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/** Small decorative symbols; accessible names are supplied once by the visible labels. */
@Suppress("MagicNumber") // Decorative icon geometry in a fixed 24dp box.
@Composable
private fun TabSymbol(tab: MainTab) {
    val color = androidx.compose.material3.LocalContentColor.current
    androidx.compose.foundation.layout.Box(
        Modifier.size(24.dp).drawBehind {
            val stroke = 2.dp.toPx()
            when (tab) {
                MainTab.Home -> {
                    drawLine(color, Offset(size.width / 2, 0f), Offset(0f, size.height / 2), stroke)
                    drawLine(
                        color,
                        Offset(size.width / 2, 0f),
                        Offset(size.width, size.height / 2),
                        stroke
                    )
                    drawRect(
                        color,
                        Offset(size.width / 4, size.height / 2),
                        androidx.compose.ui.geometry.Size(size.width / 2, size.height / 2),
                        style = Stroke(stroke)
                    )
                }

                MainTab.Progress -> {
                    for (bar in 1..3) {
                        val x = size.width * bar / 4
                        drawLine(
                            color,
                            Offset(x, size.height),
                            Offset(
                                x,
                                size.height * (1f - bar / 4f)
                            ),
                            stroke
                        )
                    }
                }

                MainTab.Jive -> {
                    drawCircle(color, size.minDimension / 3, style = Stroke(stroke))
                    drawLine(
                        color,
                        Offset(size.width / 2, 0f),
                        Offset(size.width / 2, size.height),
                        stroke
                    )
                }
            }
        }
    )
}

@Composable
fun AppTopBar(
    title: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    isDetail: Boolean = false
) {
    Surface(
        modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.defaultMinSize(minHeight = 56.dp).padding(horizontal = JivanaSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(JivanaSpacing.ExtraSmall)
        ) {
            SecondaryButton(
                stringResource(if (isDetail) R.string.ds_back else R.string.ds_menu),
                onAction,
                textOnly = true
            )
            Text(
                title,
                Modifier.semantics {
                    heading()
                },
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}
