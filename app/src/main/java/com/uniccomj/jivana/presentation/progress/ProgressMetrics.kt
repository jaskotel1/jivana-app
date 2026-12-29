package com.uniccomj.jivana.presentation.progress

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens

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

private val MetricChipShape = RoundedCornerShape(percent = 50)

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
        modifier.clip(MetricChipShape).background(Brush.verticalGradient(listOf(top, bottom)))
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

/** The approved artwork stays unchanged; only its paper receives a decorative grid. */
@Composable
internal fun EmptyCalendarPicture() {
    val cellColor = MaterialTheme.colorScheme.primaryContainer
    Box(Modifier.widthIn(max = 252.dp).fillMaxWidth().aspectRatio(CalendarArtworkAspect)) {
        ProgressPicture(R.drawable.onboarding_cycle_calendar, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val cellWidth = size.width * CalendarCellWidth
            val radius = cellWidth * CalendarCellRoundness
            repeat(CalendarRows) { row ->
                // Follow the slight slant of the visible paper.
                val rowLeft = CalendarGridLeft - row * CalendarRowShift
                repeat(CalendarColumns) { column ->
                    val left = rowLeft + column * CalendarColumnStep
                    drawRoundRect(
                        color = cellColor,
                        topLeft = Offset(
                            size.width * left,
                            size.height * (CalendarGridTop + row * CalendarRowStep)
                        ),
                        size = Size(cellWidth, cellWidth),
                        cornerRadius = CornerRadius(radius)
                    )
                }
            }
        }
    }
}

private const val CalendarArtworkAspect = 1080f / 576f
private const val CalendarRows = 3
private const val CalendarColumns = 4
private const val CalendarGridLeft = 0.352f
private const val CalendarGridTop = 0.435f
private const val CalendarColumnStep = 0.064f
private const val CalendarRowStep = 0.105f
private const val CalendarRowShift = 0.009f
private const val CalendarCellWidth = 0.045f
private const val CalendarCellRoundness = 0.18f
