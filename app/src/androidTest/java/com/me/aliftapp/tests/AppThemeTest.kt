package com.me.aliftapp.tests

import android.content.Context
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.ui.theme.ALiftAppTheme
import com.me.aliftapp.ui.theme.BackgroundDark
import com.me.aliftapp.ui.theme.BackgroundLight
import com.me.aliftapp.ui.theme.CompletedGreenDark
import com.me.aliftapp.ui.theme.CompletedGreenLight
import com.me.aliftapp.ui.theme.TextDark
import com.me.aliftapp.ui.theme.TextLight
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppThemeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun appThemeUsesCompletedGreenForPrimaryAndSecondaryContainers() {
        val dark = mutableStateOf(false)
        var containers = Color.Unspecified to Color.Unspecified
        compose.setContent {
            ALiftAppTheme(darkTheme = dark.value, dynamicColor = false) {
                val scheme = MaterialTheme.colorScheme
                SideEffect { containers = scheme.primaryContainer to scheme.secondaryContainer }
            }
        }

        compose.runOnIdle {
            assertEquals(CompletedGreenLight to CompletedGreenLight, containers)
            dark.value = true
        }
        compose.runOnIdle { assertEquals(CompletedGreenDark to CompletedGreenDark, containers) }
    }

    @Test
    fun themeUsesAppColorsByDefaultAndPlatformColorsWhenSupportedAndEnabled() {
        val dark = mutableStateOf(false)
        val dynamic = mutableStateOf(false)
        var colors = Color.Unspecified to Color.Unspecified
        compose.setContent {
            ALiftAppTheme(darkTheme = dark.value, dynamicColor = dynamic.value) {
                val scheme = MaterialTheme.colorScheme
                SideEffect { colors = scheme.background to scheme.onBackground }
            }
        }

        compose.runOnIdle {
            assertEquals(BackgroundLight to TextLight, colors)
            dark.value = true
        }
        compose.runOnIdle {
            assertEquals(BackgroundDark to TextDark, colors)
            dynamic.value = true
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val darkScheme = dynamicDarkColorScheme(context)
            val lightScheme = dynamicLightColorScheme(context)
            compose.runOnIdle {
                assertEquals(darkScheme.background to darkScheme.onBackground, colors)
                dark.value = false
            }
            compose.runOnIdle {
                assertEquals(lightScheme.background to lightScheme.onBackground, colors)
            }
        } else {
            compose.runOnIdle { assertEquals(BackgroundDark to TextDark, colors) }
        }
    }
}
