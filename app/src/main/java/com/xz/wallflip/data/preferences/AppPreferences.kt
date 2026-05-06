package com.xz.wallflip.data.preferences

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("wallflip_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SCREEN_OFF_DELAY_SECONDS = "screen_off_delay_seconds"
        const val DEFAULT_SCREEN_OFF_DELAY_SECONDS = 30
        const val MIN_DELAY_SECONDS = 0
        const val MAX_DELAY_SECONDS = 300
    }

    var screenOffDelaySeconds: Int
        get() = prefs.getInt(KEY_SCREEN_OFF_DELAY_SECONDS, DEFAULT_SCREEN_OFF_DELAY_SECONDS)
        set(value) = prefs.edit().putInt(KEY_SCREEN_OFF_DELAY_SECONDS, value.coerceIn(MIN_DELAY_SECONDS, MAX_DELAY_SECONDS)).apply()
}
