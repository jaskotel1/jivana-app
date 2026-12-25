package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.PrimaryButton
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.core.ui.theme.JivanaSpacing
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveReaction
import com.uniccomj.jivana.presentation.components.JiveHomeCharacter
import com.uniccomj.jivana.presentation.jiveplayground.JiveVisualStateResolver
import com.uniccomj.jivana.presentation.message.JiveMessageFamily
import com.uniccomj.jivana.presentation.message.JiveMessageSelection
import com.uniccomj.jivana.presentation.message.text
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun HomeScreen(
    condition: JiveCondition,
    modifier: Modifier = Modifier,
    reactions: Flow<JiveReaction> = emptyFlow(),
    message: JiveMessageSelection? = null,
    onAboutCondition: (() -> Unit)? = null,
    habitControls: @Composable () -> Unit = { AddHabitButton({}) }
) {
    val visualState = remember(condition) { JiveVisualStateResolver.resolve(condition) }
    Column(
        modifier = modifier.fillMaxSize().testTag(
            "home_scroll"
        ).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val room: @Composable () -> Unit = {
            JiveRoomScene(Modifier.fillMaxWidth()) { characterModifier ->
                if (condition.hidden) {
                    Box(characterModifier.testTag("home_jive_hidden"))
                } else {
                    JiveHomeCharacter(
                        visualState = visualState,
                        reactions = reactions,
                        modifier = characterModifier
                    )
                }
            }
        }
        val context = LocalContext.current
        val locale = LocalConfiguration.current.locales[0]
        val text = remember(message, context, locale) { message?.text(context) }
        HomeRoomMessage(
            text,
            condition.hidden,
            message?.family == JiveMessageFamily.RETURN,
            room = room
        )
        if (onAboutCondition != null) {
            Box(
                Modifier.widthIn(max = JivanaSpacing.ContentMaxWidth)
                    .fillMaxWidth().padding(horizontal = 16.dp)
            ) {
                SecondaryButton(
                    stringResource(R.string.home_about_condition),
                    onAboutCondition,
                    Modifier.testTag("home_about_condition"),
                    textOnly = true
                )
            }
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }
        habitControls()
    }
}

@Composable
internal fun AddHabitButton(onClick: () -> Unit, enabled: Boolean = true) {
    PrimaryButton(
        label = stringResource(R.string.habit_create_title),
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.testTag("habit_create_open")
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    JivanaTheme {
        HomeScreen(condition = JiveCondition())
    }
}
