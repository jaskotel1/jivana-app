package com.uniccomj.jivana.presentation.progress

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing

private val pill = RoundedCornerShape(percent = 50)
private val tile = RoundedCornerShape(16.dp)

internal object ProgressColors {
    val line = Color(0xFFD8C5E6)
    val greenLight = Color(0xFFE6F7D8)
    val greenDeep = Color(0xFFCCEABB)
    val greenInk = Color(0xFF216320)
    val greenTop = Color(0xFF50BB5A)
    val greenBottom = Color(0xFF248449)
    val amberLight = Color(0xFFFFF0D8)
    val amberDeep = Color(0xFFF9E0C1)
    val amberInk = Color(0xFF874707)
}

@Composable
internal fun ProgressPage(content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxWidth().testTag("progress_content"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxWidth()
                .verticalScroll(
                    rememberScrollState()
                ).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun ProgressCard(content: @Composable ColumnScope.() -> Unit) {
    CozyCard(homePolish = true, content = content)
}

@Composable
internal fun ProgressHeading(label: String, @DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProgressPicture(icon, Modifier.size(30.dp))
        CardHeading(label)
    }
}

@Composable
internal fun ProgressPicture(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Image(painterResource(icon), null, modifier)
}

@Composable
internal fun ProgressNumber(label: String) {
    Text(label, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
}

@Composable
internal fun ProgressEmphasizedValue(label: String, prefix: String, stacked: Boolean = false) {
    val suffix = label.removePrefix(prefix)
    if (suffix == label) {
        Text(label, style = MaterialTheme.typography.titleLarge)
    } else if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(prefix, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(suffix.trimStart(), style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        val unitSize = MaterialTheme.typography.bodyLarge.fontSize
        val formatted = buildAnnotatedString {
            append(prefix)
            withStyle(SpanStyle(fontSize = unitSize, fontWeight = FontWeight.Normal)) {
                append(suffix)
            }
        }
        Text(
            formatted,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun ProgressMetric(label: String, prefix: String, decoration: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) { decoration() }
        ProgressEmphasizedValue(label, prefix, stacked = true)
    }
}

@Composable
internal fun ProgressMetricPicture(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        ProgressPicture(icon, Modifier.size(28.dp))
    }
}

internal enum class ProgressChipTone { SUCCESS, WARNING, NEUTRAL }

@Composable
internal fun ProgressValueChip(
    label: String,
    tone: ProgressChipTone,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val (top, bottom, ink) = when (tone) {
        ProgressChipTone.SUCCESS ->
            Triple(ProgressColors.greenLight, ProgressColors.greenDeep, ProgressColors.greenInk)

        ProgressChipTone.WARNING ->
            Triple(ProgressColors.amberLight, ProgressColors.amberDeep, ProgressColors.amberInk)

        ProgressChipTone.NEUTRAL ->
            Triple(HomeVisualTokens.LavenderTop, HomeVisualTokens.LavenderBottom, colors.primary)
    }
    Box(
        modifier.clip(pill).background(Brush.verticalGradient(listOf(top, bottom)))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = ink
        )
    }
}

@Composable
internal fun ProgressDivider() = HorizontalDivider(color = ProgressColors.line)

@Composable
internal fun ProgressAnnouncement(label: String) {
    Text(label, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
internal fun ProgressMeter(fraction: Float) {
    val value = fraction.coerceIn(0f, 1f)
    Box(
        Modifier.fillMaxWidth().height(14.dp).clip(pill)
            .background(
                Brush.verticalGradient(
                    listOf(HomeVisualTokens.TrackTop, HomeVisualTokens.TrackBottom)
                )
            )
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f) }
    ) {
        Box(
            Modifier.fillMaxWidth(value).height(14.dp).clip(pill)
                .background(
                    Brush.verticalGradient(
                        listOf(ProgressColors.greenTop, ProgressColors.greenBottom)
                    )
                )
        )
    }
}

@Composable
internal fun ProgressLink(label: String, @DrawableRes icon: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 2.dp,
        shape = tile
    ) {
        Row(
            Modifier.fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(HomeVisualTokens.LavenderTop, HomeVisualTokens.LavenderBottom)
                    )
                )
                .border(1.dp, HomeVisualTokens.LavenderBorder, tile)
                .heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressPicture(icon, Modifier.size(30.dp))
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                "›",
                Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

internal data class ProgressChoice<T>(val value: T, val label: String, val detail: String? = null)

@Composable
internal fun <T> ProgressSelector(
    label: String,
    value: T,
    choices: List<ProgressChoice<T>>,
    onSelect: (T) -> Unit,
    @DrawableRes icon: Int? = null,
    caption: String? = null
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            enabled = choices.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().semantics { stateDescription = label },
            shape = tile,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 2.dp
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .border(1.dp, HomeVisualTokens.LavenderBorder, tile)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                icon?.let { ProgressPicture(it, Modifier.size(38.dp)) }
                Column(Modifier.weight(1f)) {
                    caption?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                    Text(label, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "⌄",
                    Modifier.clearAndSetSemantics {
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        DropdownMenu(
            expanded = expanded && choices.isNotEmpty(),
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(max = 340.dp).heightIn(max = 420.dp)
        ) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(choice.label)
                            choice.detail?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(choice.value)
                    },
                    modifier = Modifier.semantics { selected = choice.value == value }
                )
            }
        }
    }
}
