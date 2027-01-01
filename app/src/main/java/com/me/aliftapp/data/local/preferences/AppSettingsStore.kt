package com.me.aliftapp.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class AppSettingsStore internal constructor(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.dataStore)

    private object PreferencesKeys {
        val THEME = stringPreferencesKey("is_dark_mode")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val REST_TIMER = intPreferencesKey("rest_timer")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val AUTO_START_REST_TIMER = booleanPreferencesKey("auto_start_rest_timer")
        val VIBRATE_ONCE_REST_TIME_IS_OVER = booleanPreferencesKey("vibrate_once_rest_time_is_over")
        val WEEK_START_ON_MONDAY = booleanPreferencesKey("week_start_on_monday")
    }

    val settingsFlow: Flow<AppSettings> =
        dataStore.data.map { preferences ->
            // Earlier versions stored a Boolean under the same preference key.
            val theme =
                when (val storedTheme = preferences.asMap()[PreferencesKeys.THEME]) {
                    true -> Theme.DARK
                    false -> Theme.LIGHT
                    is String ->
                        Theme.entries.firstOrNull { it.name == storedTheme }
                            ?: AppSettings.DEFAULT_THEME
                    else -> AppSettings.DEFAULT_THEME
                }
            val weightUnitString =
                preferences[PreferencesKeys.WEIGHT_UNIT] ?: AppSettings.DEFAULT_WEIGHT_UNIT.name
            val weightUnit =
                try {
                    WeightUnit.valueOf(weightUnitString)
                } catch (_: IllegalArgumentException) {
                    AppSettings.DEFAULT_WEIGHT_UNIT
                }
            val restTimer =
                preferences[PreferencesKeys.REST_TIMER] ?: AppSettings.DEFAULT_REST_TIMER_SECONDS
            val keepScreenAwake =
                preferences[PreferencesKeys.KEEP_SCREEN_AWAKE]
                    ?: AppSettings.DEFAULT_KEEP_SCREEN_AWAKE
            val autoStartRestTimer =
                preferences[PreferencesKeys.AUTO_START_REST_TIMER]
                    ?: AppSettings.DEFAULT_AUTO_START_REST_TIMER
            val vibrateOnceRestTimeIsOver =
                preferences[PreferencesKeys.VIBRATE_ONCE_REST_TIME_IS_OVER]
                    ?: AppSettings.DEFAULT_VIBRATE_ONCE_REST_IS_OVER
            val weekStartOnMonday =
                preferences[PreferencesKeys.WEEK_START_ON_MONDAY]
                    ?: AppSettings.DEFAULT_WEEK_START_ON_MONDAY

            AppSettings(
                theme,
                weightUnit,
                restTimer,
                keepScreenAwake,
                autoStartRestTimer,
                vibrateOnceRestTimeIsOver,
                weekStartOnMonday,
            )
        }

    suspend fun setAllSettingsToDefault() {
        dataStore.edit { preferences -> preferences.clear() }
    }

    suspend fun setTheme(theme: Theme) {
        dataStore.edit { preferences -> preferences[PreferencesKeys.THEME] = theme.name }
    }

    suspend fun setWeightUnit(weightUnit: WeightUnit) {
        dataStore.edit { preferences -> preferences[PreferencesKeys.WEIGHT_UNIT] = weightUnit.name }
    }

    suspend fun setRestTimer(restTimer: Int) {
        dataStore.edit { preferences -> preferences[PreferencesKeys.REST_TIMER] = restTimer }
    }

    suspend fun setKeepScreenAwake(keepAwake: Boolean) {
        dataStore.edit { preferences -> preferences[PreferencesKeys.KEEP_SCREEN_AWAKE] = keepAwake }
    }

    suspend fun setAutoStartRestTimer(autoStart: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTO_START_REST_TIMER] = autoStart
        }
    }

    suspend fun setVibrateOnceRestIsOver(vibrate: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.VIBRATE_ONCE_REST_TIME_IS_OVER] = vibrate
        }
    }

    suspend fun setWeekStartDay(weekStartOnMonday: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.WEEK_START_ON_MONDAY] = weekStartOnMonday
        }
    }
}
