package com.me.aliftapp.tests

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.preferences.AppSettings
import com.me.aliftapp.ui.settings.SettingsScreen
import com.me.aliftapp.ui.settings.SettingsViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val folder = TemporaryFolder()
    private lateinit var settings: SettingsFixture
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setup() {
        settings = SettingsFixture(folder.root)
        viewModel = SettingsViewModel(settings.store)
    }

    @After
    fun teardown() {
        viewModel.viewModelScope.cancel()
        settings.close()
    }

    @Test
    fun timerControlsClampBothEndsOfTheSupportedRange() {
        runBlocking { settings.store.setRestTimer(5) }
        showSettings()
        awaitText("Rest Timer: 5s")
        compose.onNodeWithText("-15s").performClick()
        awaitText("Rest Timer: 0s")
        compose.onNodeWithText("-15s").performClick()
        compose.onNodeWithText("Rest Timer: 0s").assertIsDisplayed()

        runBlocking { settings.store.setRestTimer(595) }
        awaitText("Rest Timer: 595s")
        compose.onNodeWithText("+15s").performClick()
        awaitText("Rest Timer: 600s")
        compose.onNodeWithText("+15s").performClick()
        compose.onNodeWithText("Rest Timer: 600s").assertIsDisplayed()
    }

    @Test
    fun switchingUnitsAndResettingUpdatesTheDisplayedValues() {
        runBlocking { settings.store.setRestTimer(135) }
        showSettings()
        awaitText("Rest Timer: 135s")
        compose.onNodeWithText("Switch Unit").performClick()
        awaitText("Weight Unit: LBS")
        compose.onNodeWithText("Reset all settings to default").performClick()
        awaitText("Weight Unit: KG")
        compose.onNodeWithText("Rest Timer: 90s").assertIsDisplayed()
    }

    @Test
    fun switchesUpdateTheirOwnPreferences() {
        showSettings()
        val isSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        val updates: List<Pair<String, (AppSettings) -> AppSettings>> =
            listOf(
                "Dark Mode" to { it.copy(isDarkMode = true) },
                "Keep Screen Awake" to { it.copy(keepScreenAwake = true) },
                "Auto Start Rest Timer" to { it.copy(autoStartRestTimer = false) },
                "Vibrate Once Rest Time Is Over" to { it.copy(vibrateOnceRestIsOver = false) },
                "Week Start On Monday" to { it.copy(weekStartOnMonday = true) },
            )
        var expected = AppSettings()
        for ((label, update) in updates) {
            compose
                .onNode(isSwitch and hasAnySibling(hasText(label)), useUnmergedTree = true)
                .performClick()
            expected = update(expected)
            compose.waitUntil(5_000) { viewModel.settingsState.value == expected }
        }
    }

    private fun showSettings() {
        compose.setContent { MaterialTheme { SettingsScreen(viewModel, onNavigateBack = {}) } }
    }

    private fun awaitText(text: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
