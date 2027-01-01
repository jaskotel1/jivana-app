package com.uniccomj.jivana.presentation.achievements

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementProgress
import com.uniccomj.jivana.domain.model.AchievementRecord

@Composable
internal fun AchievementEntry(onOpen: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AchievementHeading(stringResource(R.string.achievement_title))
            SecondaryButton(
                stringResource(R.string.achievement_collection),
                onOpen,
                Modifier.fillMaxWidth().testTag("achievement_open")
            )
        }
    }
}

@Composable
internal fun AchievementHomeNotice(records: List<AchievementRecord>, onOpen: () -> Unit) {
    val badge = records.firstOrNull()?.key?.badge ?: return
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).testTag("achievement_home_notice"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Medal(badge, 48.dp)
                Column {
                    Text(
                        stringResource(badge.label()),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        stringResource(
                            if (records.size ==
                                1
                            ) {
                                R.string.achievement_waiting
                            } else {
                                R.string.achievement_multi_notice
                            }
                        )
                    )
                }
            }
            SecondaryButton(
                stringResource(R.string.achievement_details_action),
                onOpen,
                Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun AchievementHeading(text: String) {
    Text(
        text,
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium
    )
}

@Composable
internal fun Medal(
    badge: AchievementBadge,
    size: Dp,
    modifier: Modifier = Modifier,
    subdued: Boolean = false
) {
    Image(
        painterResource(badge.medal()),
        contentDescription = null,
        modifier = modifier.size(size),
        alpha = if (subdued) 0.82f else 1f
    )
}

@Composable
internal fun AchievementStatus(icon: Int, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), null, Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun AchievementProgressLine(progress: AchievementProgress) {
    val badge = progress.key.badge
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        progress.habitName?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Text(badge.progressLabel(progress.count), style = MaterialTheme.typography.labelMedium)
        LinearProgressIndicator(
            progress = { (progress.count.toFloat() / badge.threshold).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().testTag("achievement_progress_${badge.id}"),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer,
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

@Composable
internal fun BadgeCell(
    badge: AchievementBadge,
    earned: List<AchievementRecord>,
    medalSize: Dp,
    modifier: Modifier,
    onOpen: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val focusBorder = if (focused) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
    } else {
        Modifier
    }
    Column(
        modifier.then(focusBorder).heightIn(min = 48.dp).onFocusChanged { focused = it.isFocused }
            .testTag(
                "achievement_badge_${badge.id}"
            ).clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Medal(
            badge,
            medalSize,
            modifier = Modifier.testTag("achievement_medal_${badge.id}"),
            subdued = earned.isEmpty()
        )
        val name = stringResource(badge.label())
        Text(
            if (earned.size >
                1
            ) {
                stringResource(R.string.achievement_grouped, name, earned.size)
            } else {
                name
            },
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center
        )
        when {
            earned.isEmpty() -> AchievementStatus(
                R.drawable.ic_progress_lock,
                stringResource(R.string.achievement_locked)
            )

            earned.any { it.newGrant } ->
                AchievementStatus(
                    R.drawable.ic_cozy_check,
                    stringResource(R.string.achievement_new)
                )
        }
    }
}
