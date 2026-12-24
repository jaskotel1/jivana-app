package com.uniccomj.jivana.presentation.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitSlotGrant
import com.uniccomj.jivana.domain.model.HabitSlotGrantId

@Composable
internal fun HomeCapacityGrant(
    capacity: HabitCapacity,
    onPresented: (Set<HabitSlotGrantId>) -> Unit
) {
    var shown by remember { mutableStateOf(emptyList<HabitSlotGrant>()) }
    val pending = capacity.pendingGrants
    val grants = pending.ifEmpty { shown }
    if (grants.isEmpty()) return
    val ids = grants.mapTo(linkedSetOf()) { it.id }
    var detailsVisible by remember(ids) { mutableStateOf(false) }
    val added = grants.sumOf { it.addedSlots }
    CozyCard(
        Modifier.testTag("home_capacity_grant").semantics {
            liveRegion = LiveRegionMode.Polite
        }.onGloballyPositioned { coordinates ->
            val height = coordinates.boundsInWindow().height
            detailsVisible = height > 0 && height >= coordinates.size.height - 1
        },
        homePolish = true
    ) {
        Text(
            pluralStringResource(R.plurals.home_slots_unlocked, added, added),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium
        )
        HabitSubtitle(
            stringResource(R.string.home_grant_details, capacity.grantedSlots, capacity.freeSlots)
        )
    }
    LaunchedEffect(ids, detailsVisible) {
        if (detailsVisible) {
            withFrameNanos { }
            val unseen = ids - shown.map { it.id }.toSet()
            if (unseen.isNotEmpty()) {
                shown = grants
                onPresented(unseen)
            }
        }
    }
}
