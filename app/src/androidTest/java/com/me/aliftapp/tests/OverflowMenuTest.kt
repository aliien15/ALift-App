package com.me.aliftapp.tests

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ui.components.OverflowMenu
import com.me.aliftapp.ui.components.OverflowMenuItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OverflowMenuTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun selectingAnEnabledItemInvokesOnlyItsActionAndClosesTheMenu() {
        val actions = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                OverflowMenu(
                    items =
                        listOf(
                            OverflowMenuItem(label = "Rename", onClick = { actions.add("rename") }),
                            OverflowMenuItem(
                                label = "Delete",
                                onClick = { actions.add("delete") },
                                icon = Icons.Default.Delete,
                                isDestructive = true,
                            ),
                            OverflowMenuItem(
                                label = "Archive",
                                onClick = { actions.add("archive") },
                                enabled = false,
                            ),
                        )
                )
            }
        }

        val trigger = compose.onNodeWithContentDescription("Show more options")
        val rename = compose.onNodeWithText("Rename")
        val delete = compose.onNodeWithText("Delete")
        val archive = compose.onNodeWithText("Archive")
        rename.assertDoesNotExist()
        trigger.performClick()
        rename.assertIsDisplayed()
        archive.assertIsDisplayed().assertIsNotEnabled()
        delete.assertIsDisplayed().performClick()

        compose.runOnIdle { assertEquals(listOf("delete"), actions) }
        rename.assertDoesNotExist()
        delete.assertDoesNotExist()

        trigger.performClick()
        rename.assertIsDisplayed()
        pressBack()
        rename.assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("delete"), actions) }

        trigger.performClick()
        rename.performClick()
        rename.assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf("delete", "rename"), actions) }
    }
}
