package com.me.aliftapp.tests

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.me.aliftapp.data.local.preferences.AppSettings
import com.me.aliftapp.data.local.preferences.Theme
import com.me.aliftapp.data.local.preferences.WeightUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsTest {
    @get:Rule val folder = TemporaryFolder()
    private lateinit var fixture: SettingsFixture

    @Before
    fun setup() {
        fixture = SettingsFixture(folder.root)
    }

    @After
    fun teardown() {
        fixture.close()
    }

    @Test
    fun emptyStoreUsesDocumentedDefaults() = runTest {
        assertEquals(
            AppSettings(
                theme = Theme.LIGHT,
                weightUnit = WeightUnit.KG,
                restTimerSeconds = 90,
                keepScreenAwake = false,
                autoStartRestTimer = true,
                vibrateOnceRestIsOver = true,
                weekStartOnMonday = false,
            ),
            fixture.store.settingsFlow.first(),
        )
    }

    @Test
    fun settingsSurviveReopeningAndCanBeResetTogether() = runTest {
        val settings = fixture.store
        settings.setTheme(Theme.DARK)
        settings.setWeightUnit(WeightUnit.LBS)
        settings.setRestTimer(180)
        settings.setKeepScreenAwake(true)
        settings.setAutoStartRestTimer(false)
        settings.setVibrateOnceRestIsOver(false)
        settings.setWeekStartDay(true)

        fixture.close()
        fixture = SettingsFixture(folder.root)
        val reopened = fixture.store

        assertEquals(
            AppSettings(
                theme = Theme.DARK,
                weightUnit = WeightUnit.LBS,
                restTimerSeconds = 180,
                keepScreenAwake = true,
                autoStartRestTimer = false,
                vibrateOnceRestIsOver = false,
                weekStartOnMonday = true,
            ),
            reopened.settingsFlow.first(),
        )

        reopened.setAllSettingsToDefault()
        assertEquals(AppSettings(), reopened.settingsFlow.first())
    }

    @Test
    fun legacyDarkModePreferencesAreReadAndCanBeReplaced() = runTest {
        val legacyKey = booleanPreferencesKey("is_dark_mode")
        for ((dark, theme) in listOf(false to Theme.LIGHT, true to Theme.DARK)) {
            fixture.preferences.edit { it[legacyKey] = dark }
            assertEquals(theme, fixture.store.settingsFlow.first().theme)
        }

        fixture.store.setTheme(Theme.SYSTEM)
        assertEquals(Theme.SYSTEM, fixture.store.settingsFlow.first().theme)
        assertEquals(
            "SYSTEM",
            fixture.preferences.data.first()[stringPreferencesKey("is_dark_mode")],
        )
    }

    @Test
    fun unknownStoredThemeFallsBackWithoutLosingOtherSettings() = runTest {
        fixture.preferences.edit { it[stringPreferencesKey("is_dark_mode")] = "UNKNOWN" }
        fixture.store.setRestTimer(45)

        assertEquals(
            AppSettings(theme = Theme.LIGHT, restTimerSeconds = 45),
            fixture.store.settingsFlow.first(),
        )
    }

    @Test
    fun unknownStoredWeightUnitFallsBackWithoutLosingOtherSettings() = runTest {
        fixture.preferences.edit { it[stringPreferencesKey("weight_unit")] = "STONE" }
        fixture.store.setRestTimer(45)

        assertEquals(AppSettings(restTimerSeconds = 45), fixture.store.settingsFlow.first())
    }
}
