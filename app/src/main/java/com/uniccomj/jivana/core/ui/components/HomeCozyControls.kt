package com.uniccomj.jivana.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.core.ui.theme.JivanaColorScheme

internal enum class HomeCozyTone {
    Primary,
    Lavender,
    Cream,
    Ready,
    Completed,
    Disabled,
    DisabledLavender,
    DisabledCream
}

internal data class HomeCozyPalette(
    val top: Color,
    val bottom: Color,
    val foreground: Color,
    val border: Color
)

internal fun homeCozyPalette(tone: HomeCozyTone): HomeCozyPalette = with(HomeVisualTokens) {
    val colors = JivanaColorScheme
    when (tone) {
        HomeCozyTone.Primary ->
            HomeCozyPalette(PurpleTop, PurpleBottom, colors.onPrimary, PurpleBorder)

        HomeCozyTone.Lavender ->
            HomeCozyPalette(LavenderTop, LavenderBottom, colors.onPrimaryContainer, LavenderBorder)

        HomeCozyTone.Cream ->
            HomeCozyPalette(CreamTop, CreamBottom, colors.onTertiaryContainer, CreamBorder)

        HomeCozyTone.Ready ->
            HomeCozyPalette(ReadyTop, ReadyBottom, colors.primary, colors.primary)

        HomeCozyTone.Completed ->
            HomeCozyPalette(GreenTop, GreenBottom, colors.onSecondary, GreenBorder)

        HomeCozyTone.Disabled ->
            HomeCozyPalette(DisabledTop, DisabledBottom, colors.onSurfaceVariant, DisabledBorder)

        HomeCozyTone.DisabledLavender ->
            HomeCozyPalette(DisabledTop, DisabledLavender, colors.onSurfaceVariant, DisabledBorder)

        HomeCozyTone.DisabledCream ->
            HomeCozyPalette(CreamTop, DisabledCream, colors.onSurfaceVariant, CreamBorder)
    }
}

/** One interactive Surface; visual layers never add a second click target or semantics. */
@Composable
internal fun HomeCozyControl(
    tone: HomeCozyTone,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    circular: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val effectiveTone = if (enabled) tone else disabledHomeTone(tone)
    val palette = homeCozyPalette(effectiveTone)
    val top = if (pressed) lerp(palette.top, palette.bottom, PressedBlend) else palette.top
    val highlight = if ((enabled && !pressed) || tone == HomeCozyTone.Completed) {
        lerp(top, Color.White, HighlightBlend)
    } else {
        top
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.actionFocus(
            interactions,
            filled = tone == HomeCozyTone.Primary || tone == HomeCozyTone.Completed,
            circular = circular
        ).semantics { role = Role.Button },
        shape = shape,
        color = palette.bottom,
        contentColor = palette.foreground,
        border = BorderStroke(
            if (effectiveTone == HomeCozyTone.Ready) 2.dp else 1.dp,
            palette.border
        ),
        shadowElevation = if (pressed || (!enabled && tone != HomeCozyTone.Completed)) {
            0.dp
        } else {
            3.dp
        },
        interactionSource = interactions
    ) {
        Box(
            Modifier.background(
                Brush.verticalGradient(0f to highlight, HighlightStop to top, 1f to palette.bottom)
            ),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

@Composable
internal fun HomeCozyCta(
    label: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: HomeCozyTone = HomeCozyTone.Primary
) {
    HomeCozyControl(
        tone = tone,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = if (tone == HomeCozyTone.Primary) CtaShape else MaterialTheme.shapes.medium,
        circular = tone == HomeCozyTone.Primary
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
                    tone == HomeCozyTone.Primary -> MaterialTheme.colorScheme.onPrimary
                    else -> Color.Unspecified
                }
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun disabledHomeTone(tone: HomeCozyTone): HomeCozyTone = when (tone) {
    HomeCozyTone.Completed -> HomeCozyTone.Completed
    HomeCozyTone.Lavender -> HomeCozyTone.DisabledLavender
    HomeCozyTone.Cream -> HomeCozyTone.DisabledCream
    else -> HomeCozyTone.Disabled
}

private const val PressedBlend = 0.30f
private const val HighlightBlend = 0.20f
private const val HighlightStop = 0.08f
private val CtaShape = RoundedCornerShape(percent = 50)
