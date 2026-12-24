package com.uniccomj.jivana.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitSlotGrant
import com.uniccomj.jivana.domain.model.HabitSlotGrantId
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeStage2PresentationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun largeTextMovesOneCompleteMessageBelowTheRoom() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                JivanaTheme {
                    Column(Modifier.width(320.dp)) {
                        HomeRoomMessage(
                            "Jive’s staying in his hideout for now. You’re on a break too. Take your time.",
                            hidden = true,
                            returning = false
                        ) {
                            Spacer(Modifier.fillMaxWidth().height(246.dp))
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("home_message_in_room").assertDoesNotExist()
        compose.onNodeWithTag("home_message_below_room").assertIsDisplayed()
        assertEquals(
            1,
            compose.onAllNodes(hasTestTag("home_jive_message")).fetchSemanticsNodes().size
        )
    }

    @Test
    fun grantIsAcknowledgedOnlyAfterScrollingItIntoView() {
        val id = HabitSlotGrantId("profile", 1)
        val grant = HabitSlotGrant(id, 1, LocalDate.of(2027, 3, 5))
        val acknowledgements = mutableListOf<Set<HabitSlotGrantId>>()
        compose.setContent {
            JivanaTheme {
                Column(Modifier.height(260.dp).verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(340.dp))
                    HomeCapacityGrant(
                        HabitCapacity(2, 1, 60, null, null, listOf(grant), null),
                        acknowledgements::add
                    )
                }
            }
        }
        compose.runOnIdle { assertEquals(emptyList<Set<HabitSlotGrantId>>(), acknowledgements) }
        compose.onNodeWithTag("home_capacity_grant").performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(setOf(id)), acknowledgements) }
    }
}
