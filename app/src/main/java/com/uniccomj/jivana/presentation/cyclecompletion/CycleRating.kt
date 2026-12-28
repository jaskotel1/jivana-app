package com.uniccomj.jivana.presentation.cyclecompletion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.CycleEaseRating
import com.uniccomj.jivana.domain.model.HabitCycleResult
import com.uniccomj.jivana.presentation.home.HabitSubtitle

@Composable
internal fun CycleRatingPanel(
    result: HabitCycleResult,
    state: CycleCompletionUiState,
    model: CycleCompletionViewModel
) {
    result.easeRating?.let {
        CozyCard(
            Modifier.testTag("cycle_rating_saved").semantics {
                liveRegion =
                    LiveRegionMode.Polite
            }
        ) {
            CardHeading(stringResource(R.string.cycle_rating_saved))
            HabitSubtitle(stringResource(it.label()))
        }
        return
    }
    if (!result.canContinue) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CardHeading(stringResource(R.string.cycle_rating_title))
        HabitSubtitle(stringResource(R.string.cycle_rating_optional))
        RatingChoices(state.rating, !state.saving, model::selectRating)
        SecondaryButton(
            stringResource(R.string.cycle_save_rating),
            model::saveRating,
            Modifier.fillMaxWidth().testTag("cycle_save_rating"),
            enabled = state.rating != null && !state.saving
        )
    }
}

@Composable
private fun RatingChoices(
    selected: CycleEaseRating?,
    enabled: Boolean,
    onSelect: (CycleEaseRating) -> Unit
) {
    val choice: @Composable (CycleEaseRating, Modifier) -> Unit = { rating, modifier ->
        CycleChoice(
            label = stringResource(rating.label()),
            selected = rating == selected,
            enabled = enabled,
            onClick = { onSelect(rating) },
            modifier = modifier
        )
    }
    if (compactCycleLayout()) {
        Column(
            Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(JivanaSpacing.Small)
        ) {
            CycleEaseRating.entries.forEach { choice(it, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CycleEaseRating.entries.forEach { rating ->
                val weight = if (rating == CycleEaseRating.MANAGEABLE) 1.35f else 1f
                choice(rating, Modifier.weight(weight))
            }
        }
    }
}

private fun CycleEaseRating.label() = when (this) {
    CycleEaseRating.DIFFICULT -> R.string.cycle_difficult
    CycleEaseRating.MANAGEABLE -> R.string.cycle_manageable
    CycleEaseRating.EASY -> R.string.cycle_easy
}
