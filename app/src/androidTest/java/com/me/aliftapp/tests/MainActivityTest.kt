package com.me.aliftapp.tests

import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ALiftApp
import com.me.aliftapp.MainActivity
import com.me.aliftapp.data.local.preferences.Theme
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
        compose.onNodeWithText("Theme").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to the previous menu").performClick()
        compose.onNodeWithText("| ALift").assertIsDisplayed()
    }

    @Test
    fun systemBarAppearanceFollowsTheAppTheme() {
        val activity = compose.activity
        val settings = (activity.application as ALiftApp).appSettingsStore
        val originalTheme = runBlocking { settings.settingsFlow.first().theme }
        val controller =
            WindowCompat.getInsetsController(activity.window, activity.window.decorView)

        try {
            val systemDark =
                activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                    Configuration.UI_MODE_NIGHT_YES
            val oppositeSystem = if (systemDark) Theme.LIGHT else Theme.DARK
            for ((theme, darkMode) in
                listOf(
                    Theme.LIGHT to false,
                    Theme.DARK to true,
                    oppositeSystem to !systemDark,
                    Theme.SYSTEM to systemDark,
                )) {
                runBlocking { settings.setTheme(theme) }
                compose.waitUntil(5_000) {
                    compose.runOnIdle {
                        controller.isAppearanceLightStatusBars == !darkMode &&
                            controller.isAppearanceLightNavigationBars == !darkMode
                    }
                }
            }
        } finally {
            runBlocking { settings.setTheme(originalTheme) }
        }
    }
}
