package com.uniccomj.jivana.presentation.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.theme.HomeVisualTokens
import com.uniccomj.jivana.domain.model.ProgressDay
import com.uniccomj.jivana.domain.model.ProgressDayStatus
import com.uniccomj.jivana.domain.model.ProgressHistory
import com.uniccomj.jivana.domain.usecase.day
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.FormatStyle
import java.time.format.TextStyle

@Composable
internal fun ProgressCalendar(history: ProgressHistory, onDay: (LocalDate) -> Unit) {
    val first = YearMonth.from(history.cycle.startDate)
    val last = YearMonth.from(history.lastMonthDate)
    val initial = YearMonth.from(history.today).coerceIn(first, last)
    var savedMonth by rememberSaveable(history.cycle.id) { mutableStateOf(initial.toString()) }
    var selectedDay by rememberSaveable(history.cycle.id) { mutableLongStateOf(Long.MIN_VALUE) }
    var restoreFocus by rememberSaveable(history.cycle.id) { mutableStateOf(false) }
    val month = YearMonth.parse(savedMonth).coerceIn(first, last)
    val focus = remember { FocusRequester() }
    val select: (LocalDate) -> Unit = {
        selectedDay = it.toEpochDay()
        restoreFocus = true
        onDay(it)
    }
    val days = (1..month.lengthOfMonth()).map { history.day(month.atDay(it)) }
    ProgressCard {
        if (history.isWeekly) {
            ProgressHeading(stringResource(R.string.progress_dates), R.drawable.ic_cozy_calendar)
        }
        MonthControls(month, first, last) { savedMonth = it.toString() }
        BoxWithConstraints {
            val useList = maxWidth < 336.dp || LocalDensity.current.fontScale >= 1.25f
            val selected = days.firstOrNull { it.date.toEpochDay() == selectedDay }
            if (useList) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    days.forEach {
                        DayListRow(
                            it,
                            history.today,
                            selected == it,
                            if (selected == it) Modifier.focusRequester(focus) else Modifier,
                            select
                        )
                    }
                }
            } else {
                MonthGrid(days, history.today, selected, focus, select)
            }
            LaunchedEffect(Unit) {
                if (restoreFocus && selected?.canOpen == true) {
                    focus.requestFocus()
                    restoreFocus = false
                }
            }
        }
        ProgressDivider()
        DayLegend(history.isWeekly)
    }
}

@Composable
internal fun MonthControls(
    month: YearMonth,
    first: YearMonth,
    last: YearMonth,
    onMonth: (YearMonth) -> Unit
) {
    val title = monthLabel(month)
    val style = MaterialTheme.typography.titleLarge
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val titleWidth =
        with(density) { measurer.measure(title, style, softWrap = false).size.width.toDp() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val separateTitle = titleWidth + 104.dp > maxWidth
        Column {
            if (separateTitle) MonthTitle(title, Modifier.fillMaxWidth())
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MonthArrow("‹", R.string.progress_calendar_previous, month > first) {
                    onMonth(month.minusMonths(1))
                }
                if (separateTitle) {
                    Box(Modifier.weight(1f))
                } else {
                    MonthTitle(title, Modifier.weight(1f))
                }
                MonthArrow("›", R.string.progress_calendar_next, month < last) {
                    onMonth(month.plusMonths(1))
                }
            }
        }
    }
}

@Composable
private fun MonthTitle(title: String, modifier: Modifier) {
    Text(
        title,
        modifier.testTag("progress_month"),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun MonthArrow(glyph: String, description: Int, enabled: Boolean, onClick: () -> Unit) {
    val label = stringResource(description)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .semantics { contentDescription = label },
        shape = RoundedCornerShape(percent = 50),
        color = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                glyph,
                Modifier.clearAndSetSemantics {
                },
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}

@Composable
private fun MonthGrid(
    days: List<ProgressDay>,
    today: LocalDate,
    selected: ProgressDay?,
    focus: FocusRequester,
    onDay: (LocalDate) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val offset = days.first().date.dayOfWeek.value - 1
    val slots = List<ProgressDay?>(offset) { null } + days
    Column {
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach {
                Text(
                    it.getDisplayName(TextStyle.SHORT, locale),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        for (week in slots.chunked(DayOfWeek.entries.size)) {
            Row(Modifier.fillMaxWidth()) {
                repeat(DayOfWeek.entries.size) { index ->
                    val day = week.getOrNull(index)
                    if (day == null) {
                        Box(Modifier.weight(1f))
                    } else {
                        val active = day == selected
                        DayCell(
                            day,
                            today,
                            active,
                            Modifier.weight(
                                1f
                            ).then(if (active) Modifier.focusRequester(focus) else Modifier),
                            onDay
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: ProgressDay,
    today: LocalDate,
    selected: Boolean,
    modifier: Modifier,
    onDay: (LocalDate) -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    val colors = MaterialTheme.colorScheme
    val fill = when (day.status.mark) {
        ProgressMark.CHECK -> listOf(ProgressColors.greenLight, ProgressColors.greenDeep)

        ProgressMark.FAILURE -> listOf(ProgressColors.amberLight, ProgressColors.amberDeep)

        ProgressMark.SKIP, ProgressMark.PAUSE ->
            listOf(HomeVisualTokens.LavenderTop, HomeVisualTokens.LavenderBottom)

        else -> listOf(colors.surfaceContainerLowest, colors.surface)
    }
    Box(
        modifier.heightIn(min = 48.dp).dayAction(day, today, selected, onDay).padding(2.dp)
            .background(Brush.verticalGradient(fill), shape)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected ||
                    day.date == today
                ) {
                    MaterialTheme.colorScheme.primary
                } else {
                    ProgressColors.line
                },
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(vertical = 2.dp).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (day.date == today) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                day.status.mark.glyph,
                color = when (day.status.mark) {
                    ProgressMark.CHECK -> ProgressColors.greenInk
                    ProgressMark.FAILURE -> ProgressColors.amberInk
                    else -> MaterialTheme.colorScheme.primary
                },
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
internal fun DayListRow(
    day: ProgressDay,
    today: LocalDate,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onDay: (LocalDate) -> Unit
) {
    val selectedOutline = if (selected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
    } else {
        Modifier
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).dayAction(day, today, selected, onDay)
            .then(selectedOutline).padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.clearAndSetSemantics {}) { ProgressBadge(day.status.mark) }
        Column(Modifier.weight(1f).clearAndSetSemantics {}) {
            Text(dateLabel(day.date, FormatStyle.FULL), style = MaterialTheme.typography.titleSmall)
            Text(dayLabel(day, today), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Modifier.dayAction(
    day: ProgressDay,
    today: LocalDate,
    selectedDay: Boolean,
    onDay: (LocalDate) -> Unit
): Modifier {
    val description = stringResource(
        R.string.progress_day_status,
        dateLabel(day.date, FormatStyle.FULL),
        dayLabel(day, today)
    )
    val action = stringResource(R.string.progress_calendar_select_day)
    return this.testTag("progress_day_${day.date}")
        .semantics {
            contentDescription = description
            if (day.canOpen) selected = selectedDay
        }
        .then(
            if (day.canOpen) {
                Modifier.clickable(role = Role.Button, onClickLabel = action) { onDay(day.date) }
            } else {
                Modifier
            }
        )
}

private val ProgressDay.canOpen
    get() = status !in
        setOf(
            ProgressDayStatus.OUTSIDE,
            ProgressDayStatus.SCHEDULED,
            ProgressDayStatus.WAITING_TO_RESUME,
            ProgressDayStatus.NO_OBLIGATION
        )

@Composable
private fun dayLabel(day: ProgressDay, today: LocalDate): String = listOfNotNull(
    stringResource(day.status.label),
    stringResource(R.string.progress_day_skipped).takeIf {
        day.skipped &&
            day.status != ProgressDayStatus.SKIPPED
    },
    stringResource(R.string.progress_day_today).takeIf { day.date == today }
).joinToString(" · ")

@Composable
private fun DayLegend(weekly: Boolean) {
    val statuses = if (weekly) {
        listOf(ProgressDayStatus.COMPLETED, ProgressDayStatus.NO_ENTRY, ProgressDayStatus.PAUSED)
    } else {
        listOf(
            ProgressDayStatus.COMPLETED,
            ProgressDayStatus.FAILURE,
            ProgressDayStatus.SKIPPED,
            ProgressDayStatus.PAUSED,
            ProgressDayStatus.PENDING,
            ProgressDayStatus.NO_OBLIGATION,
            ProgressDayStatus.OUTSIDE
        )
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        statuses.forEach { status ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.clearAndSetSemantics {}) { ProgressBadge(status.mark) }
                Text(stringResource(status.label), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
