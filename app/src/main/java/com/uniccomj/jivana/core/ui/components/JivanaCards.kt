package com.uniccomj.jivana.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

@Composable
fun CozyCard(
    modifier: Modifier = Modifier,
    homePolish: Boolean = false,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = if (homePolish) 2.dp else 0.dp,
        border = border ?: if (homePolish) BorderStroke(1.dp, HomeVisualTokens.CardBorder) else null
    ) {
        Column(
            Modifier.padding(JivanaSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium),
            content = content
        )
    }
}

/** Presentation-only slots: the feature owns lifecycle, permissions and all actions. */
@Composable
fun HabitCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    CozyCard(modifier) {
        CardHeading(title)
        content()
    }
}

@Composable
fun CycleProgressCard(
    title: String,
    counter: String,
    progress: Float,
    description: String,
    modifier: Modifier = Modifier
) {
    CozyCard(modifier) {
        CardHeading(title)
        Text(counter, style = MaterialTheme.typography.headlineMedium)
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            trackColor = MaterialTheme.colorScheme.primaryContainer
        )
        Text(description, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun WeeklyProgressCard(
    title: String,
    completions: String,
    status: String,
    modifier: Modifier = Modifier,
    details: @Composable ColumnScope.() -> Unit = {}
) {
    CozyCard(modifier) {
        CardHeading(title)
        Text(completions, style = MaterialTheme.typography.titleLarge)
        StatusChip(status)
        details()
    }
}

@Composable
fun JiveConditionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    CozyCard(modifier, homePolish = true) {
        CardHeading(title)
        content()
    }
}

enum class StatusTone { Neutral, Success, Warning, Error }

@Composable
fun StatusChip(
    label: String,
    modifier: Modifier = Modifier,
    tone: StatusTone = StatusTone.Neutral
) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) = when (tone) {
        StatusTone.Neutral -> colors.primaryContainer to colors.onPrimaryContainer
        StatusTone.Success -> colors.secondaryContainer to colors.onSecondaryContainer
        StatusTone.Warning -> colors.tertiaryContainer to colors.onTertiaryContainer
        StatusTone.Error -> colors.errorContainer to colors.onErrorContainer
    }
    // Informational surface: no click or button semantics. Meaning is always in the label.
    Surface(modifier, ChipShape, color = background, contentColor = foreground) {
        Text(
            label,
            Modifier.padding(horizontal = JivanaSpacing.Small, vertical = JivanaSpacing.ExtraSmall),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
internal fun CardHeading(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

private val ChipShape = RoundedCornerShape(percent = 50)
