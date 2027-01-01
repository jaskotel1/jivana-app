package com.uniccomj.jivana.presentation.avatar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.ErrorState
import com.uniccomj.jivana.core.ui.components.HomeCozyCta
import com.uniccomj.jivana.core.ui.components.JiveConditionCard
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveEnergy
import com.uniccomj.jivana.domain.model.JiveMood
import com.uniccomj.jivana.domain.model.JiveSleepiness
import com.uniccomj.jivana.presentation.achievements.AchievementEntry
import com.uniccomj.jivana.presentation.components.JiveHomeCharacter
import com.uniccomj.jivana.presentation.home.HomeRoomMessage
import com.uniccomj.jivana.presentation.home.JiveRoomScene
import com.uniccomj.jivana.presentation.jiveplayground.JiveVisualStateResolver
import com.uniccomj.jivana.presentation.message.JiveMessageCatalog
import com.uniccomj.jivana.presentation.message.text

@Composable
internal fun JiveScreen(
    state: JiveScreenState,
    onRetry: () -> Unit,
    onBackToHabit: () -> Unit,
    modifier: Modifier = Modifier,
    onAchievements: (() -> Unit)? = null
) {
    val scroll = rememberScrollState()
    Column(
        modifier.fillMaxSize().testTag("jive_scroll").verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val condition = state.condition
        if (condition == null) {
            JiveUnavailableContent(state.loading, onRetry, onBackToHabit, onAchievements)
        } else {
            JiveConditionContent(condition, state, onRetry, onBackToHabit, onAchievements)
        }
    }
}

@Composable
private fun JiveUnavailableContent(
    loading: Boolean,
    onRetry: () -> Unit,
    onBackToHabit: () -> Unit,
    onAchievements: (() -> Unit)?
) {
    Column(
        Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxWidth()
            .padding(JivanaSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(JivanaSpacing.ExtraLarge)
    ) {
        onAchievements?.let { AchievementEntry(it) }
        if (loading) {
            LoadingState(
                stringResource(R.string.jive_message_condition_loading_1),
                Modifier.fillMaxWidth().testTag("jive_loading")
            )
        } else {
            ErrorState(
                stringResource(R.string.jive_message_condition_read_error_1),
                Modifier.fillMaxWidth().testTag("jive_read_error")
            ) {
                SecondaryButton(
                    stringResource(R.string.habit_retry),
                    onRetry,
                    Modifier.testTag("jive_retry")
                )
            }
        }
        BackToHabitButton(onBackToHabit)
    }
}

@Composable
private fun JiveConditionContent(
    condition: JiveCondition,
    state: JiveScreenState,
    onRetry: () -> Unit,
    onBackToHabit: () -> Unit,
    onAchievements: (() -> Unit)?
) {
    val visualState = remember(condition) { JiveVisualStateResolver.resolve(condition) }
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val selection = remember(condition, state.hasHistory) {
        JiveMessageCatalog.jive(
            condition = condition,
            explainHidden = condition.hidden,
            hasHistory = state.hasHistory
        )
    }
    val message = remember(selection, context, locale) { selection.text(context) }
    val room: @Composable () -> Unit = {
        JiveRoomScene(Modifier.fillMaxWidth()) { characterModifier ->
            if (condition.hidden) {
                Box(characterModifier.testTag("jive_hidden"))
            } else {
                JiveHomeCharacter(
                    visualState = visualState,
                    modifier = characterModifier,
                    testTag = "jive_character"
                )
            }
        }
    }
    HomeRoomMessage(
        message = message,
        hidden = condition.hidden,
        returning = false,
        room = room,
        tagPrefix = "jive"
    )
    Column(
        Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth).fillMaxWidth()
            .padding(JivanaSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(JivanaSpacing.ExtraLarge)
    ) {
        if (state.loading) {
            LoadingState(
                stringResource(R.string.jive_message_condition_loading_1),
                Modifier.fillMaxWidth().testTag("jive_refreshing")
            )
        }
        onAchievements?.let { AchievementEntry(it) }
        JiveConditionDetails(condition)
        if (state.refreshFailed) {
            ErrorState(
                stringResource(R.string.jive_condition_refresh_error),
                Modifier.fillMaxWidth().testTag("jive_refresh_error")
            ) {
                SecondaryButton(
                    stringResource(R.string.habit_retry),
                    onRetry,
                    Modifier.testTag("jive_retry")
                )
            }
        }
        BackToHabitButton(onBackToHabit)
    }
}

@Composable
private fun JiveConditionDetails(condition: JiveCondition) {
    JiveConditionCard(
        title = stringResource(R.string.jive_condition_title),
        modifier = Modifier.testTag("jive_condition_card")
    ) {
        ConditionRow(
            icon = R.drawable.ic_cozy_jive_mood,
            iconBackground = MaterialTheme.colorScheme.primaryContainer,
            label = R.string.jive_condition_mood,
            value = condition.mood.label(),
            explanation = R.string.jive_condition_mood_explanation,
            tag = "jive_mood"
        )
        ConditionRow(
            icon = R.drawable.ic_cozy_jive_energy,
            iconBackground = MaterialTheme.colorScheme.tertiaryContainer,
            label = R.string.jive_condition_energy,
            value = condition.energy.label(),
            explanation = R.string.jive_condition_energy_explanation,
            tag = "jive_energy"
        )
        ConditionRow(
            icon = R.drawable.ic_cozy_jive_sleepiness,
            iconBackground = MaterialTheme.colorScheme.primaryContainer,
            label = R.string.jive_condition_sleepiness,
            value = condition.sleepiness.label(),
            explanation = R.string.jive_condition_sleepiness_explanation,
            tag = "jive_sleepiness"
        )
    }
}

@Composable
private fun ConditionRow(
    @DrawableRes icon: Int,
    iconBackground: Color,
    @StringRes label: Int,
    @StringRes value: Int,
    @StringRes explanation: Int,
    tag: String
) {
    val compactLargeText = LocalConfiguration.current.screenWidthDp <= 360 &&
        LocalDensity.current.fontScale >= 1.75f
    Row(
        Modifier.fillMaxWidth().testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(JivanaSpacing.Medium),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            modifier = Modifier.size(48.dp).testTag("${tag}_illustration"),
            shape = RoundedCornerShape(16.dp),
            color = iconBackground
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, Modifier.size(32.dp), tint = Color.Unspecified)
            }
        }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(JivanaSpacing.ExtraSmall)
        ) {
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(value),
                style = if (compactLargeText) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.titleLarge
                }
            )
            Text(
                stringResource(explanation),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BackToHabitButton(onBackToHabit: () -> Unit) {
    HomeCozyCta(
        label = stringResource(R.string.jive_back_to_habit),
        icon = null,
        onClick = onBackToHabit,
        modifier = Modifier.fillMaxWidth().testTag("jive_back_to_habit")
    )
    Spacer(Modifier.height(JivanaSpacing.ExtraSmall))
}

@StringRes
internal fun JiveMood.label(): Int = when (this) {
    JiveMood.DEVASTATED -> R.string.jive_mood_devastated
    JiveMood.VERY_SAD -> R.string.jive_mood_very_sad
    JiveMood.SAD -> R.string.jive_mood_sad
    JiveMood.NEUTRAL -> R.string.jive_mood_neutral
    JiveMood.HAPPY -> R.string.jive_mood_happy
    JiveMood.VERY_HAPPY -> R.string.jive_mood_very_happy
    JiveMood.ECSTATIC -> R.string.jive_mood_ecstatic
}

@StringRes
internal fun JiveEnergy.label(): Int = when (this) {
    JiveEnergy.EXHAUSTED -> R.string.jive_energy_exhausted
    JiveEnergy.VERY_TIRED -> R.string.jive_energy_very_tired
    JiveEnergy.TIRED -> R.string.jive_energy_tired
    JiveEnergy.NORMAL -> R.string.jive_energy_normal
}

@StringRes
internal fun JiveSleepiness.label(): Int = when (this) {
    JiveSleepiness.AWAKE -> R.string.jive_sleepiness_awake
    JiveSleepiness.SLEEPY -> R.string.jive_sleepiness_sleepy
    JiveSleepiness.VERY_SLEEPY -> R.string.jive_sleepiness_very_sleepy
    JiveSleepiness.SLEEPING -> R.string.jive_sleepiness_sleeping
}
