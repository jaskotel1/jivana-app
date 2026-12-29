package com.uniccomj.jivana.presentation.progress

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.domain.model.HabitSchedule

@Composable
internal fun ProgressRatio(value: String, caption: String) {
    if (progressCompact()) {
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            ProgressNumber(value)
            Text(caption, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        Row(
            Modifier.semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                value,
                Modifier.alignByBaseline(),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                caption,
                Modifier.alignByBaseline(),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
internal fun ProgressMetricColumns(first: @Composable () -> Unit, second: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { first() }
        VerticalDivider(Modifier.fillMaxHeight(), color = ProgressColors.line)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { second() }
    }
}

@Composable
internal fun ProgressMetric(value: String, caption: String, symbol: @Composable () -> Unit) {
    if (progressCompact()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            symbol()
            MetricText(value, caption, centered = true)
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            symbol()
            MetricText(value, caption, centered = false)
        }
    }
}

@Composable
private fun MetricText(value: String, caption: String, centered: Boolean) {
    val alignment = if (centered) TextAlign.Center else TextAlign.Start
    Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = alignment
        )
        Text(caption, style = MaterialTheme.typography.bodySmall, textAlign = alignment)
    }
}

@Composable
internal fun ProgressIllustration(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    Box(
        modifier.background(
            Brush.verticalGradient(
                listOf(HomeVisualTokens.LavenderTop, HomeVisualTokens.LavenderBottom)
            ),
            RoundedCornerShape(12.dp)
        ).padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        ProgressPicture(icon, Modifier.fillMaxWidth().aspectRatio(1f))
    }
}

@Composable
internal fun EmptyProgressCalendar() {
    Box(Modifier.widthIn(max = 168.dp).fillMaxWidth().aspectRatio(CalendarAspectRatio)) {
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp)
                .background(HomeVisualTokens.LavenderTop, CalendarShadowShape)
        )
        ProgressPicture(
            R.drawable.ic_cozy_calendar,
            Modifier.align(Alignment.Center).size(116.dp).rotate(CalendarTiltDegrees)
        )
        ProgressPicture(
            R.drawable.ic_progress_sprout,
            Modifier.align(Alignment.BottomEnd).size(48.dp)
        )
    }
}

@Composable
internal fun ProgressInfoCard(label: String, @DrawableRes icon: Int) {
    Surface(
        Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.large,
        shadowElevation = 2.dp
    ) {
        ProgressHeading(label, icon, Modifier.padding(12.dp))
    }
}

@get:DrawableRes
internal val HabitSchedule.progressIllustration: Int
    get() = if (this is HabitSchedule.WeeklyTarget) {
        R.drawable.ic_progress_workout
    } else {
        R.drawable.ic_progress_walk
    }

private const val CalendarAspectRatio = 1.45f
private const val CalendarTiltDegrees = -9f
private val CalendarShadowShape = RoundedCornerShape(percent = 50)
