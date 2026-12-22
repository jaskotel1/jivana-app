package com.uniccomj.jivana.presentation.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.actionFocus

@Composable
internal fun HomeActionTile(
    title: String,
    @DrawableRes icon: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    detailDescription: String? = detail,
    retainColorWhenDisabled: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val pause = icon == R.drawable.ic_home_pause
    val interactions = remember { MutableInteractionSource() }
    val foreground = when {
        !enabled -> colors.onSurfaceVariant
        pause -> colors.onPrimaryContainer
        else -> colors.onTertiaryContainer
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth >= 200.dp
        val muted = !enabled && !stacked && !retainColorWhenDisabled
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.fillMaxWidth().heightIn(min = 68.dp).actionFocus(interactions)
                .semantics { role = Role.Button },
            interactionSource = interactions,
            shape = MaterialTheme.shapes.medium,
            color = actionTileColor(pause, muted),
            contentColor = foreground
        ) {
            val alignment = if (stacked) Alignment.Start else Alignment.CenterHorizontally
            Column(
                Modifier.padding(horizontal = if (stacked) 12.dp else 8.dp, vertical = 8.dp),
                horizontalAlignment = alignment,
                verticalArrangement = if (stacked) Arrangement.Center else Arrangement.Top
            ) {
                if (!stacked) {
                    Icon(
                        painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
                val textAlign = if (stacked) TextAlign.Start else TextAlign.Center
                Text(title, style = MaterialTheme.typography.labelLarge, textAlign = textAlign)
                if (detail != null) {
                    Text(
                        detail,
                        Modifier.clearAndSetSemantics {
                            contentDescription = detailDescription ?: detail
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = textAlign
                    )
                }
            }
        }
    }
}

@Composable
private fun actionTileColor(pause: Boolean, muted: Boolean) = with(MaterialTheme.colorScheme) {
    when {
        muted -> surfaceContainerHigh
        pause -> primaryContainer
        else -> tertiaryContainer
    }
}
