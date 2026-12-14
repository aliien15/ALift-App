package com.me.aliftapp.tests

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ui.components.ConfirmationDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConfirmationDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun defaultConfirmInvokesConfirmationBeforeDismissal() {
        val events = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                ConfirmationDialog(
                    title = "Finish workout?",
                    description = "Save this workout to your history.",
                    onConfirm = { events.add("confirm") },
                    onDismiss = { events.add("dismiss") },
                )
            }
        }

        compose.onNodeWithText("Finish workout?").assertIsDisplayed()
        compose.onNodeWithText("Save this workout to your history.").assertIsDisplayed()
        val cancel = compose.onNodeWithText("Cancel").assertIsDisplayed()
        val confirm = compose.onNodeWithText("Confirm").assertIsDisplayed()
        assertTrue(
            cancel.getUnclippedBoundsInRoot().right <= confirm.getUnclippedBoundsInRoot().left
        )
        confirm.performClick()

        compose.runOnIdle { assertEquals(listOf("confirm", "dismiss"), events) }
    }

    @Test
    fun destructiveDialogUsesCustomLabelsAndOnlyConfirmsWhenRequested() {
        val events = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                ConfirmationDialog(
                    title = "Discard workout?",
                    description = "This workout will be deleted.",
                    onConfirm = { events.add("confirm") },
                    onDismiss = { events.add("dismiss") },
                    confirmText = "Discard",
                    dismissText = "Keep workout",
                    isDestructive = true,
                )
            }
        }

        compose.onNodeWithText("Confirm").assertDoesNotExist()
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        compose.onNodeWithText("Keep workout").performClick()
        compose.runOnIdle { assertEquals(listOf("dismiss"), events) }

        pressBack()
        compose.runOnIdle { assertEquals(listOf("dismiss", "dismiss"), events) }

        compose.onNodeWithText("Discard").performClick()
        compose.runOnIdle {
            assertEquals(listOf("dismiss", "dismiss", "confirm", "dismiss"), events)
        }
    }
}
