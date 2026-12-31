package com.me.aliftapp.tests

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ui.components.OverflowMenu
import com.me.aliftapp.ui.components.OverflowMenuItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun checkmarkFollowsTheSelectedItemWhenSelectionChanges() {
        var selected by mutableStateOf("KG")
        compose.setContent {
            MaterialTheme {
                OverflowMenu(
                    items =
                        listOf("KG", "LBS").map { label ->
                            OverflowMenuItem(
                                label = label,
                                onClick = { selected = label },
                                isSelected = selected == label,
                            )
                        }
                ) { openMenu ->
                    Button(onClick = openMenu) { Text("Choose unit") }
                }
            }
        }

        val trigger = compose.onNodeWithText("Choose unit")
        val kilograms = compose.onNodeWithText("KG")
        val pounds = compose.onNodeWithText("LBS")
        trigger.performClick()
        val kilogramsSelected = trailingInk(kilograms.captureToImage().toPixelMap())
        val poundsUnselected = trailingInk(pounds.captureToImage().toPixelMap())
        pounds.performClick()
        pounds.assertDoesNotExist()

        trigger.performClick()
        val kilogramsUnselected = trailingInk(kilograms.captureToImage().toPixelMap())
        val poundsSelected = trailingInk(pounds.captureToImage().toPixelMap())
        assertTrue(kilogramsSelected > kilogramsUnselected)
        assertTrue(poundsSelected > poundsUnselected)
    }

    private fun trailingInk(pixels: PixelMap): Int {
        val background = pixels[pixels.width / 2, pixels.height / 2]
        return (pixels.width * 3 / 4 until pixels.width).sumOf { x ->
            (pixels.height / 4 until pixels.height * 3 / 4).count { y ->
                pixels[x, y] != background
            }
        }
    }
}
