package com.me.aliftapp.data.local.preferences

data class AppSettings(
    val theme: Theme = DEFAULT_THEME,
    val weightUnit: WeightUnit = DEFAULT_WEIGHT_UNIT,
    val restTimerSeconds: Int = DEFAULT_REST_TIMER_SECONDS,
    val keepScreenAwake: Boolean = DEFAULT_KEEP_SCREEN_AWAKE,
    val autoStartRestTimer: Boolean = DEFAULT_AUTO_START_REST_TIMER,
    val vibrateOnceRestIsOver: Boolean = DEFAULT_VIBRATE_ONCE_REST_IS_OVER,
    val weekStartOnMonday: Boolean = DEFAULT_WEEK_START_ON_MONDAY,
) {
    companion object {
        val DEFAULT_THEME = Theme.LIGHT
        val DEFAULT_WEIGHT_UNIT = WeightUnit.KG
        const val DEFAULT_REST_TIMER_SECONDS = 90
        const val DEFAULT_KEEP_SCREEN_AWAKE = false
        const val DEFAULT_AUTO_START_REST_TIMER = true
        const val DEFAULT_VIBRATE_ONCE_REST_IS_OVER = true
        const val DEFAULT_WEEK_START_ON_MONDAY = false
    }
}
