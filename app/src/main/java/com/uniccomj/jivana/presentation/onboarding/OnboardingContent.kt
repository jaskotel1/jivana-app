package com.uniccomj.jivana.presentation.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.domain.model.HabitCapacityPolicy
import com.uniccomj.jivana.domain.model.HabitCycleLengthDays
import com.uniccomj.jivana.domain.model.HabitCyclePolicyDefaults
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.presentation.components.JiveHomeCharacter
import com.uniccomj.jivana.presentation.home.JiveRoomScene
import com.uniccomj.jivana.presentation.jiveplayground.JiveVisualStateResolver

@Composable
internal fun WelcomeRoom() {
    val neutral = remember { JiveVisualStateResolver.resolve(JiveCondition()) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        JiveRoomScene(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))) {
            JiveHomeCharacter(neutral, it, testTag = "onboarding_jive")
        }
    }
}

@Composable
internal fun WelcomeContent() {
    Text(
        stringResource(R.string.onboarding_welcome_body),
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center
    )
    Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
        SeedlingNote(stringResource(R.string.onboarding_small_steps))
    }
}

@Composable
internal fun RhythmContent(compact: Boolean) {
    CalendarHero()
    LessonCard(
        title = stringResource(R.string.onboarding_daily_title),
        body = stringResource(R.string.onboarding_daily_body),
        compact = compact,
        peach = true,
        illustration = {
            Box(Modifier.width(RhythmIconWidth), contentAlignment = Alignment.Center) {
                DailyIcon()
            }
        }
    )
    LessonCard(
        title = stringResource(R.string.onboarding_weekly_title),
        body = stringResource(R.string.onboarding_weekly_body),
        compact = compact,
        illustration = {
            Artwork(R.drawable.ic_onboarding_weekly_target, Modifier.size(RhythmIconWidth, 48.dp))
        }
    )
    Information(stringResource(R.string.onboarding_rhythm_info))
}

@Composable
internal fun SupportContent(compact: Boolean) {
    val limits = HabitCyclePolicyDefaults.newCycle
    val pauseLimit = limits.pauseStartLimit
    val skipLimit = limits.skipLimit
    Artwork(R.drawable.onboarding_pause_support, Modifier.fillMaxWidth().aspectRatio(WideHeroRatio))
    LessonCard(
        title = stringResource(R.string.onboarding_pause_title),
        body = stringResource(R.string.onboarding_pause_body),
        compact = compact,
        badge = if (pauseLimit == 0) {
            stringResource(R.string.onboarding_pause_zero)
        } else {
            pluralStringResource(R.plurals.onboarding_pause_limit, pauseLimit, pauseLimit)
        },
        illustration = { Artwork(R.drawable.ic_cozy_pause, Modifier.size(48.dp)) }
    )
    LessonCard(
        title = stringResource(R.string.onboarding_skip_title),
        body = stringResource(R.string.onboarding_skip_body),
        compact = compact,
        peach = true,
        badge = if (skipLimit == 0) {
            stringResource(R.string.onboarding_skip_zero)
        } else {
            pluralStringResource(R.plurals.onboarding_skip_limit, skipLimit, skipLimit)
        },
        illustration = { Artwork(R.drawable.ic_cozy_skip, Modifier.size(48.dp)) }
    )
    Information(stringResource(R.string.onboarding_support_info), highlighted = true)
}

@Composable
internal fun FirstHabitContent(compact: Boolean, reviewing: Boolean) {
    val policy = remember { HabitCapacityPolicy() }
    Artwork(R.drawable.onboarding_habit_slots, Modifier.fillMaxWidth().aspectRatio(WideHeroRatio))
    LessonCard(
        title = stringResource(R.string.onboarding_slots_title, policy.initialSlots),
        body = stringResource(
            R.string.onboarding_slots_body,
            policy.daysPerThreshold,
            policy.maxSlots
        ),
        compact = compact,
        illustration = {
            Artwork(R.drawable.ic_onboarding_habit_slots, Modifier.size(100.dp, 44.dp))
        }
    )
    Information(stringResource(R.string.onboarding_slots_info))
    SeedlingNote(
        stringResource(
            if (reviewing) R.string.onboarding_revisit_note else R.string.onboarding_choose_note
        ),
        Modifier.fillMaxWidth()
    )
}

@Composable
private fun CalendarHero() {
    val number = stringResource(R.string.onboarding_calendar_number, HabitCycleLengthDays)
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val frame = maxWidth
        val height = frame / CalendarRatio
        val fieldWidth = frame * CalendarPaperNumberWidth
        val fieldHeight = height * CalendarPaperNumberHeight
        val fontSize = (frame.value * CalendarNumberScale).sp
        val style = MaterialTheme.typography.displaySmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize
        )
        val size = rememberTextMeasurer().measure(number, style, maxLines = 1).size
        val fits = with(LocalDensity.current) {
            size.width <= fieldWidth.roundToPx() && size.height <= fieldHeight.roundToPx()
        }
        val decorative = Modifier.clearAndSetSemantics { hideFromAccessibility() }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Artwork(
                    R.drawable.onboarding_cycle_calendar,
                    Modifier.fillMaxWidth().aspectRatio(CalendarRatio)
                )
                if (fits) {
                    Box(
                        Modifier.offset(
                            x = frame * CalendarPaperCenterX - fieldWidth / 2,
                            y = height * CalendarPaperCenterY - fieldHeight / 2
                        ).size(fieldWidth, fieldHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(number, decorative, color = color, style = style)
                    }
                }
            }
            if (!fits) {
                Text(
                    number,
                    decorative,
                    color = color,
                    style = MaterialTheme.typography.displaySmall
                )
            }
        }
    }
}

@Composable
private fun DailyIcon() {
    Box(Modifier.size(56.dp)) {
        Artwork(R.drawable.ic_cozy_calendar, Modifier.size(50.dp).align(Alignment.Center))
        Icon(
            painterResource(R.drawable.ic_cozy_check),
            null,
            Modifier.size(22.dp).align(Alignment.BottomEnd).offset(x = (-2).dp, y = (-3).dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                .padding(3.dp),
            tint = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

private val RhythmIconWidth = 72.dp

// Center and inset rectangle of the visible paper in the 360 × 192 illustration.
private const val CalendarPaperCenterX = 169f / 360f
private const val CalendarPaperCenterY = 111.3f / 192f
private const val CalendarPaperNumberWidth = 112f / 360f
private const val CalendarPaperNumberHeight = 80f / 192f
private const val CalendarNumberScale = .145f
private const val CalendarRatio = 15f / 8f
private const val WideHeroRatio = 15f / 7f
