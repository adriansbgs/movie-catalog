package com.moviecatalog.ui.navigation

import android.app.Application
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class NavGuardTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun rapidTapsOnTheSameEntryNavigateOnlyOnce() {
        lateinit var nav: NavHostController
        rule.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = HomeDestination) {
                composable<HomeDestination> { entry ->
                    Button(onClick = { entry.ifResumed { nav.navigate(DetailDestination(1)) } }) { Text("Poster") }
                }
                composable<DetailDestination> { Text("Detail") }
            }
        }
        rule.waitForIdle()
        // Freeze frames so the Home button is still in the tree for the second and third tap.
        rule.mainClock.autoAdvance = false
        repeat(3) { rule.onNodeWithText("Poster").performClick() }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        val details = rule.runOnIdle { nav.currentBackStack.value.count { it.destination.route?.contains("DetailDestination") == true } }
        assertEquals(1, details)
    }
}
