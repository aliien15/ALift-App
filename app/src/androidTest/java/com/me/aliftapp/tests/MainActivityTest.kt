package com.me.aliftapp.tests

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ALiftApp
import com.me.aliftapp.MainActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun settingsBackButtonReturnsToTheHomeScreen() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Dark Mode").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to the previous menu").performClick()
        compose.onNodeWithText("| ALift").assertIsDisplayed()
    }

    @Test
    fun systemBarAppearanceFollowsTheAppTheme() {
        val activity = compose.activity
        val settings = (activity.application as ALiftApp).appSettingsStore
        val originalDarkMode = runBlocking { settings.settingsFlow.first().isDarkMode }
        val controller =
            WindowCompat.getInsetsController(activity.window, activity.window.decorView)

        try {
            for (darkMode in listOf(false, true, false)) {
                runBlocking { settings.setDarkMode(darkMode) }
                compose.waitUntil(5_000) {
                    compose.runOnIdle {
                        controller.isAppearanceLightStatusBars == !darkMode &&
                            controller.isAppearanceLightNavigationBars == !darkMode
                    }
                }
            }
        } finally {
            runBlocking { settings.setDarkMode(originalDarkMode) }
        }
    }
}
