package com.me.aliftapp.tests

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ui.components.CardDivider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CardDividerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun dividerUsesTheThemeColorAndInsetsBothEdgesWhenPaddingIsProvided() {
        val dividerColor = Color.Magenta
        compose.setContent {
            MaterialTheme(colorScheme = lightColorScheme(outlineVariant = dividerColor)) {
                Column {
                    Box(Modifier.width(80.dp).background(Color.White).testTag("Full width")) {
                        CardDivider()
                    }
                    Box(Modifier.width(80.dp).background(Color.White).testTag("Inset")) {
                        CardDivider(horizontalPadding = 16.dp)
                    }
                }
            }
        }

        val full = compose.onNodeWithTag("Full width").captureToImage().toPixelMap()
        val inset = compose.onNodeWithTag("Inset").captureToImage().toPixelMap()
        assertEquals(dividerColor, full[0, 0])
        assertEquals(dividerColor, full[full.width - 1, 0])
        assertEquals(Color.White, inset[0, 0])
        assertEquals(dividerColor, inset[inset.width / 2, 0])
        assertEquals(Color.White, inset[inset.width - 1, 0])
    }
}
