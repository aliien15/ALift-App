package com.me.aliftapp.tests

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.preferences.AppSettings
import com.me.aliftapp.data.local.preferences.Theme
import com.me.aliftapp.data.local.preferences.WeightUnit
import com.me.aliftapp.ui.settings.SettingsScreen
import com.me.aliftapp.ui.settings.SettingsViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
        awaitText("5s")
        val minus = compose.onNodeWithText("-15s")
        val plus = compose.onNodeWithText("+15s")
        minus.assertIsEnabled().performClick()
        awaitText("0s")
        minus.assertIsNotEnabled()
        plus.assertIsEnabled()

        runBlocking { settings.store.setRestTimer(595) }
        awaitText("595s")
        plus.assertIsEnabled().performClick()
        awaitText("600s")
        plus.assertIsNotEnabled()
        minus.assertIsEnabled()
    }

    @Test
    fun weightUnitDropdownCanKeepOrChangeTheCurrentSelection() {
        showSettings()
        val inMenu = hasAnyAncestor(isPopup())
        compose.onNode(hasText("KG") and hasClickAction()).performClick()
        compose.onNode(hasText("KG") and inMenu).performClick()
        compose.onNode(isPopup()).assertDoesNotExist()
        assertEquals(AppSettings(), viewModel.settingsState.value)

        compose.onNode(hasText("KG") and hasClickAction()).performClick()
        compose.onNode(hasText("LBS") and inMenu).performClick()
        awaitText("LBS used for tracking lifts")
        compose.onNode(hasText("LBS") and hasClickAction()).assertIsDisplayed()

        compose.onNode(hasText("LBS") and hasClickAction()).performClick()
        compose.onNode(hasText("KG") and inMenu).performClick()
        awaitText("KG used for tracking lifts")
    }

    @Test
    fun themeDropdownOffersAndAppliesLightDarkAndSystem() {
        showSettings()
        val inMenu = hasAnyAncestor(isPopup())
        for ((current, next) in
            listOf("Light" to Theme.DARK, "Dark" to Theme.SYSTEM, "System" to Theme.LIGHT)) {
            compose.onNode(hasText(current) and hasClickAction()).performScrollTo().performClick()
            for (label in listOf("Light", "Dark", "System")) {
                compose.onNode(hasText(label) and inMenu).assertIsDisplayed()
            }
            compose.onNode(hasText(next.displayName) and inMenu).performClick()
            compose.waitUntil(5_000) { viewModel.settingsState.value.theme == next }
            compose.onNode(hasText(next.displayName) and hasClickAction()).assertIsDisplayed()
        }
    }

    @Test
    fun resetRequiresConfirmationAndRestoresDefaults() {
        runBlocking {
            settings.store.setRestTimer(135)
            settings.store.setWeightUnit(WeightUnit.LBS)
            settings.store.setTheme(Theme.DARK)
        }
        showSettings()
        awaitText("135s")
        val beforeReset = viewModel.settingsState.value
        val reset = compose.onNodeWithText("Reset All Settings")
        reset.performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("Reset all settings?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Reset all settings?").assertDoesNotExist()
        assertEquals(beforeReset, viewModel.settingsState.value)

        reset.performClick()
        compose.onNode(hasText("Reset") and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(5_000) { viewModel.settingsState.value == AppSettings() }
        compose.onNodeWithText("Reset all settings?").assertDoesNotExist()
        compose.onNodeWithText("90s").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("KG used for tracking lifts").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun switchesUpdateTheirOwnPreferences() {
        showSettings()
        val isSwitch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        val updates: List<(AppSettings) -> AppSettings> =
            listOf(
                { it.copy(autoStartRestTimer = false) },
                { it.copy(vibrateOnceRestIsOver = false) },
                { it.copy(keepScreenAwake = true) },
                { it.copy(weekStartOnMonday = true) },
            )
        val switches = compose.onAllNodes(isSwitch)
        switches.assertCountEquals(updates.size)
        var expected = AppSettings()
        for ((index, update) in updates.withIndex()) {
            switches[index].performScrollTo().performClick()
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
