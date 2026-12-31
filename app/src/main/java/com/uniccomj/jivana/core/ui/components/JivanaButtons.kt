package com.uniccomj.jivana.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    @DrawableRes icon: Int? = null
) = FilledAction(label, onClick, modifier, enabled, busy, destructive = false, icon = icon)

@Composable
internal fun RaisedPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    @DrawableRes icon: Int? = null
) {
    HomeCozyControl(
        tone = HomeCozyTone.Primary,
        enabled = enabled && !busy,
        onClick = onClick,
        modifier = modifier.withBusyAnnouncement(busy)
    ) {
        Box(Modifier.padding(ActionPadding)) {
            FilledActionLabel(label, icon)
        }
    }
}

@Composable
fun DestructiveButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false
) = FilledAction(label, onClick, modifier, enabled, busy, destructive = true)

@Composable
private fun FilledAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    busy: Boolean,
    destructive: Boolean,
    @DrawableRes icon: Int? = null
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.actionFocus(interactions, filled = true).withBusyAnnouncement(busy),
        enabled = enabled && !busy,
        shape = MaterialTheme.shapes.medium,
        contentPadding = ActionPadding,
        interactionSource = interactions,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (destructive) colors.error else colors.primary,
            contentColor = if (destructive) colors.onError else colors.onPrimary,
            disabledContainerColor = colors.surfaceContainerHigh,
            disabledContentColor = colors.onSurfaceVariant
        )
    ) {
        FilledActionLabel(label, icon)
    }
}

@Composable
private fun FilledActionLabel(label: String, @DrawableRes icon: Int?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

private fun Modifier.withBusyAnnouncement(busy: Boolean) = semantics {
    if (busy) liveRegion = LiveRegionMode.Polite
}

@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textOnly: Boolean = false
) {
    val interactions = remember { MutableInteractionSource() }
    val actionModifier = modifier.actionFocus(interactions)
    val colors = ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.primary,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (textOnly) {
        TextButton(
            onClick = onClick,
            modifier = actionModifier,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            colors = colors,
            contentPadding = ActionPadding,
            interactionSource = interactions
        ) { Text(label, style = MaterialTheme.typography.labelLarge) }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = actionModifier,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            colors = colors,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = ActionPadding,
            interactionSource = interactions
        ) { Text(label, style = MaterialTheme.typography.labelLarge) }
    }
}

/** Reserve the ring inside layout bounds so it is never clipped by a scrolling parent. */
@Composable
internal fun Modifier.actionFocus(
    interactions: MutableInteractionSource,
    filled: Boolean = false,
    circular: Boolean = false
): Modifier {
    val focused by interactions.collectIsFocusedAsState()
    val color = MaterialTheme.colorScheme.primary
    return this.defaultMinSize(
        minWidth = JivanaSpacing.TouchTarget,
        minHeight = JivanaSpacing.TouchTarget
    )
        .drawWithContent {
            drawContent()
            if (focused) {
                val inset = 2.dp.toPx()
                val radius = if (circular) size.minDimension / 2 - inset else 14.dp.toPx()
                if (filled) {
                    drawRoundRect(
                        Color.White,
                        Offset(inset, inset),
                        Size(size.width - inset * 2, size.height - inset * 2),
                        CornerRadius(radius),
                        style = Stroke(4.dp.toPx())
                    )
                }
                drawRoundRect(
                    color,
                    Offset(inset, inset),
                    Size(size.width - inset * 2, size.height - inset * 2),
                    CornerRadius(radius),
                    style = Stroke(2.dp.toPx())
                )
            }
        }
}

private val ActionPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
