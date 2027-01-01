package com.uniccomj.jivana.presentation.achievements

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ErrorState
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementCollection
import com.uniccomj.jivana.domain.model.AchievementFamily
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementProgress
import com.uniccomj.jivana.domain.model.AchievementRecord
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal const val AchievementLargeTextScale = 1.6f

private val ExpandedCategoriesSaver = listSaver<Set<String>, String>(
    save = { it.toList() },
    restore = { it.toSet() }
)

@Composable
internal fun AchievementCollectionScreen(
    state: AchievementUiState,
    onOpen: (AchievementBadge) -> Unit,
    onHome: () -> Unit,
    onRetry: () -> Unit
) {
    AchievementContent(state, onRetry) { collection ->
        val pending = collection.records.filter { it.earnedAt == null }.groupBy { it.key.badge }
        val earned = collection.records.filter { it.earnedAt != null }.groupBy { it.key.badge }
        val locked = AchievementBadge.entries.filterNot {
            it in earned || it in pending
        }.groupBy { it.family }
        var expanded by rememberSaveable(stateSaver = ExpandedCategoriesSaver) {
            mutableStateOf(setOf(AchievementFamily.ACTIVITY.name))
        }
        val columns = if (LocalDensity.current.fontScale >= AchievementLargeTextScale) 1 else 2
        LazyColumn(
            Modifier.fillMaxSize().focusRestorer().testTag("achievement_collection_scroll"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (pending.isNotEmpty()) {
                item("pending") { AchievementHeading(stringResource(R.string.achievement_pending)) }
                items(pending.keys.sorted(), key = { "pending_${it.id}" }) { badge ->
                    PendingBadge(badge, pending.getValue(badge), onOpen)
                }
            }
            earnedSection(earned, columns, onOpen)
            if (collection.records.isEmpty()) {
                item("empty") { EmptyCollection(onHome) }
            }
            if (locked.isNotEmpty()) {
                item("locked") { AchievementHeading(stringResource(R.string.achievement_locked)) }
                AchievementFamily.entries.forEach { family ->
                    val badges = locked[family].orEmpty()
                    if (badges.isNotEmpty()) {
                        val open = family.name in expanded
                        item("category_${family.name}") {
                            CategoryHeading(family, badges.size, open) {
                                expanded =
                                    if (open) expanded - family.name else expanded + family.name
                            }
                        }
                        if (open) {
                            items(badges, key = { "locked_${it.id}" }) { badge ->
                                LockedBadge(badge, collection.bestProgress(badge), onOpen)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.earnedSection(
    earned: Map<AchievementBadge, List<AchievementRecord>>,
    columns: Int,
    onOpen: (AchievementBadge) -> Unit
) {
    val earnedRows = earned.keys.sorted().chunked(columns)
    if (earnedRows.isNotEmpty()) {
        item("earned") { AchievementHeading(stringResource(R.string.achievement_earned)) }
        items(earnedRows, key = { "earned_${it.first().id}" }) { row ->
            val compactWidth = with(LocalDensity.current) { 360.dp.roundToPx() }
            val medalSize = if (LocalWindowInfo.current.containerSize.width <
                compactWidth
            ) {
                88.dp
            } else {
                96.dp
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { badge ->
                    BadgeCell(
                        badge,
                        earned.getValue(badge),
                        medalSize,
                        Modifier.weight(1f)
                    ) {
                        onOpen(badge)
                    }
                }
                if (row.size < columns) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun AchievementDetailScreen(
    badge: AchievementBadge,
    state: AchievementUiState,
    onRetry: () -> Unit
) {
    AchievementContent(state, onRetry) { collection ->
        val (earned, pending) = collection.records.filter { it.key.badge == badge }.partition {
            it.earnedAt !=
                null
        }
        val represented = (earned + pending).map { it.key }.toSet()
        val progress = collection.progress.filter {
            it.key.badge == badge && it.key !in represented
        }
            .sortedByDescending { it.count }
        LazyColumn(
            Modifier.fillMaxSize().testTag("achievement_detail_scroll"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { DetailTitle(badge, subdued = earned.isEmpty() && pending.isEmpty()) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AchievementHeading(stringResource(R.string.achievement_condition))
                    Text(badge.condition(), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (pending.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AchievementStatus(
                            R.drawable.ic_progress_history,
                            stringResource(R.string.achievement_waiting)
                        )
                        Text(stringResource(R.string.achievement_wait_explanation))
                        pending.forEach { record ->
                            AchievementProgressLine(
                                AchievementProgress(record.key, badge.threshold, record.habitName)
                            )
                        }
                    }
                }
            }
            if (earned.isNotEmpty()) {
                item { AchievementHeading(stringResource(R.string.achievement_details_earned)) }
                items(earned, key = { it.key.scope }) { record -> EarnedRecord(record) }
            }
            if (progress.isNotEmpty() || (earned.isEmpty() && pending.isEmpty())) {
                if (earned.isNotEmpty()) {
                    item {
                        AchievementHeading(stringResource(R.string.achievement_details_progress))
                    }
                }
                items(
                    progress.ifEmpty {
                        listOf(collection.bestProgress(badge))
                    }
                ) { AchievementProgressLine(it) }
            }
        }
    }
}

@Composable
private fun DetailTitle(badge: AchievementBadge, subdued: Boolean) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Medal(
            badge,
            120.dp,
            modifier = Modifier.testTag("achievement_detail_medal"),
            subdued = subdued
        )
        Text(
            stringResource(badge.label()),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        if (subdued) {
            AchievementStatus(
                R.drawable.ic_progress_lock,
                stringResource(R.string.achievement_locked)
            )
        }
    }
}

@Composable
private fun AchievementContent(
    state: AchievementUiState,
    onRetry: () -> Unit,
    content: @Composable (AchievementCollection) -> Unit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                if (state.failed) {
                    ErrorState(
                        stringResource(R.string.achievement_error),
                        Modifier.padding(16.dp).fillMaxWidth().testTag("achievement_error")
                    ) {
                        SecondaryButton(stringResource(R.string.habit_retry), onRetry)
                    }
                }
                if (state.collection != null) {
                    Box(Modifier.weight(1f)) { content(state.collection) }
                } else if (!state.failed) {
                    LoadingState(
                        stringResource(R.string.achievement_loading),
                        Modifier.padding(16.dp).fillMaxWidth().testTag("achievement_loading")
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCollection(onHome: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).testTag("achievement_empty"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AchievementHeading(stringResource(R.string.achievement_empty_title))
            Text(stringResource(R.string.achievement_empty_body))
            SecondaryButton(
                stringResource(R.string.achievement_go_home),
                onHome,
                Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PendingBadge(
    badge: AchievementBadge,
    records: List<AchievementRecord>,
    onOpen: (AchievementBadge) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            Modifier.fillMaxWidth().testTag("achievement_pending_${badge.id}")
                .clickable(role = Role.Button) { onOpen(badge) }.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Medal(badge, 56.dp)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                val name = stringResource(badge.label())
                Text(
                    if (records.size >
                        1
                    ) {
                        stringResource(R.string.achievement_grouped, name, records.size)
                    } else {
                        name
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                records.singleOrNull()?.habitName?.let { Text(it) }
                AchievementStatus(
                    R.drawable.ic_progress_history,
                    stringResource(R.string.achievement_waiting)
                )
            }
        }
    }
}

@Composable
private fun CategoryHeading(
    family: AchievementFamily,
    size: Int,
    open: Boolean,
    onToggle: () -> Unit
) {
    val state =
        stringResource(if (open) R.string.achievement_expanded else R.string.achievement_collapsed)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            Modifier.fillMaxWidth().heightIn(
                min = 48.dp
            ).testTag("achievement_category_${family.name}")
                .semantics {
                    stateDescription = state
                }.clickable(role = Role.Button, onClick = onToggle).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val title = stringResource(family.label())
            val remaining = stringResource(R.string.achievement_remaining, size)
            if (LocalDensity.current.fontScale >= AchievementLargeTextScale) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(remaining, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(remaining, style = MaterialTheme.typography.labelMedium)
            }
            Text(if (open) "−" else "+", Modifier.clearAndSetSemantics {})
        }
    }
}

@Composable
private fun LockedBadge(
    badge: AchievementBadge,
    progress: AchievementProgress,
    onOpen: (AchievementBadge) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("achievement_badge_${badge.id}")
            .clickable(role = Role.Button) {
                onOpen(badge)
            }.padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Medal(badge, 56.dp, subdued = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(stringResource(badge.label()), style = MaterialTheme.typography.titleSmall)
            AchievementProgressLine(progress)
        }
    }
}

@Composable
private fun EarnedRecord(record: AchievementRecord) {
    val locale = LocalConfiguration.current.locales[0]
    val date = record.earnedAt?.atZone(ZoneId.systemDefault())?.toLocalDate()
    val formatted = date?.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AchievementStatus(
            R.drawable.ic_cozy_check,
            record.habitName ?: stringResource(R.string.achievement_earned_status)
        )
        formatted?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
    }
}

private fun AchievementCollection.bestProgress(badge: AchievementBadge) =
    progress.filter { it.key.badge == badge }.maxByOrNull { it.count }
        ?: AchievementProgress(AchievementKey(badge), 0)
