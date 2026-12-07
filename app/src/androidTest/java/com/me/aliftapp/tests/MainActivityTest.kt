package com.me.aliftapp.tests

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.MainActivity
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
}
