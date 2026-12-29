package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.domain.model.CyclePointsEvent
import com.uniccomj.jivana.domain.model.CyclePointsOperation
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.model.ProgressPointsRow
import com.uniccomj.jivana.domain.usecase.withHistoricalBalances
import java.text.NumberFormat
import java.time.ZoneId

@Composable
internal fun PointsHistory(history: ProgressHistory, zone: ZoneId) {
    ProgressContext(history)
    PointsBalanceCard(history)
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_points_events),
            R.drawable.ic_progress_history
        )
        if (history.points.isEmpty()) Text(stringResource(R.string.progress_points_none))
        history.points.withHistoricalBalances().forEach { row ->
            ProgressDivider()
            PointsRow(history, row, zone)
        }
    }
    ProgressCard {
        ProgressHeading(
            stringResource(R.string.progress_points_reset),
            R.drawable.ic_progress_reset
        )
        Text(stringResource(R.string.progress_points_reset_info))
    }
}

@Composable
private fun PointsBalanceCard(history: ProgressHistory) {
    ProgressCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressPicture(
                R.drawable.ic_progress_star,
                Modifier.size(if (progressCompact()) 48.dp else 80.dp)
            )
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    stringResource(R.string.progress_points),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.End
                )
                Text(
                    stringResource(
                        R.string.progress_points_value,
                        localizedPoints(history.balance)
                    ),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                )
                Text(
                    stringResource(
                        if (history.entry.finalDate ==
                            null
                        ) {
                            R.string.progress_points_balance
                        } else {
                            R.string.progress_points_final
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
internal fun PointsRow(history: ProgressHistory, row: ProgressPointsRow, zone: ZoneId) {
    val event = row.event
    val reset = event.operation == CyclePointsOperation.RESET
    val shape = RoundedCornerShape(12.dp)
    val background = if (reset) {
        Modifier.clip(shape).background(
            Brush.verticalGradient(listOf(HomeVisualTokens.CreamTop, HomeVisualTokens.CreamBottom))
        )
    } else {
        Modifier
    }
    Row(
        Modifier.fillMaxWidth().then(background).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        PointsEventFacts(history, event, zone, Modifier.weight(1f))
        Column(
            Modifier.widthIn(max = 112.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PointsPill(signedPoints(event.delta), event.delta, reset)
            Text(
                stringResource(R.string.progress_points_after, localizedPoints(row.balance)),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun PointsEventFacts(
    history: ProgressHistory,
    event: CyclePointsEvent,
    zone: ZoneId,
    modifier: Modifier
) {
    val label = stringResource(
        when (event.operation) {
            CyclePointsOperation.AWARD -> R.string.progress_points_award
            CyclePointsOperation.ADJUSTMENT -> R.string.progress_points_adjust
            CyclePointsOperation.RESET -> R.string.progress_points_reset
        }
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (progressCompact()) {
            PointsEventIcon(event)
            Text(label, style = MaterialTheme.typography.titleSmall)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PointsEventIcon(event)
                Text(label, style = MaterialTheme.typography.titleSmall)
            }
        }
        Text(
            stringResource(
                R.string.progress_points_entry_date,
                dateLabel(event.createdAt.atZone(zone).toLocalDate())
            ),
            style = MaterialTheme.typography.bodySmall
        )
        PointsSource(history, event)
    }
}

@Composable
private fun PointsEventIcon(event: CyclePointsEvent) {
    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        when {
            event.operation == CyclePointsOperation.RESET ->
                ProgressPicture(R.drawable.ic_progress_reset, Modifier.size(28.dp))

            event.operation == CyclePointsOperation.AWARD && event.delta > 0 ->
                Box(Modifier.clearAndSetSemantics {}) { ProgressBadge(ProgressMark.CHECK) }

            else -> ProgressPicture(R.drawable.ic_progress_star, Modifier.size(28.dp))
        }
    }
}

@Composable
internal fun PointsPill(label: String, delta: Long, reset: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val (fill, ink) = when {
        reset -> ProgressColors.amberDeep to ProgressColors.amberInk
        delta > 0 -> ProgressColors.greenDeep to ProgressColors.greenInk
        else -> colors.primaryContainer to colors.onPrimaryContainer
    }
    Text(
        label,
        Modifier.background(fill, RoundedCornerShape(percent = 50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        color = ink,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.End
    )
}

@Composable
private fun PointsSource(history: ProgressHistory, event: CyclePointsEvent) {
    event.periodId?.startDate?.let { start ->
        val end = history.periods.firstOrNull { it.id == event.periodId }?.endDate ?: start
        Text(
            stringResource(R.string.progress_points_period, rangeLabel(start, end)),
            style = MaterialTheme.typography.bodySmall
        )
    }
    if (event.operation == CyclePointsOperation.ADJUSTMENT) {
        event.sourceRevision?.let {
            Text(
                stringResource(R.string.progress_points_revision, it),
                style = MaterialTheme.typography.bodySmall
            )
        }
        event.sourceOutcome?.let {
            Text(stringResource(it.label), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun localizedPoints(value: Long) =
    NumberFormat.getIntegerInstance(LocalConfiguration.current.locales[0]).format(value)

@Composable
internal fun signedPoints(value: Long): String =
    if (value > 0) "+${localizedPoints(value)}" else localizedPoints(value)
