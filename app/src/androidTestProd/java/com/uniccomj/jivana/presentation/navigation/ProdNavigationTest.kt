package com.uniccomj.jivana.presentation.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.uniccomj.jivana.core.ui.theme.JivanaTheme
import com.uniccomj.jivana.domain.model.JiveCondition
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ProdNavigationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun prodHomeDisplaysCanvasWithoutPlaygroundEntry() {
        compose.mainClock.autoAdvance = false
        lateinit var navigation: NavHostController
        compose.setContent {
            navigation = rememberNavController()
            JivanaTheme { AppNavHost(jiveCondition = JiveCondition(), navController = navigation) }
        }
        compose.onNodeWithTag("home_jive").assertIsDisplayed()
        compose.onNodeWithTag("jive_playground_open").assertDoesNotExist()
        compose.onNodeWithTag("test_lab_open").assertDoesNotExist()
        compose.runOnIdle { assertNull(navigation.graph.findNode("dev/test-lab")) }
    }
}
