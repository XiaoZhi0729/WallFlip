package com.xz.wallflip.data.preferences

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("wallflip_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SCREEN_OFF_DELAY_SECONDS = "screen_off_delay_seconds"
        private const val KEY_WALLPAPER_MODE = "wallpaper_mode"
        private const val KEY_IS_FIRST_LAUNCH = "is_first_launch"
        private const val KEY_LIVE_WALLPAPER_GUIDE_DISMISSED = "live_wallpaper_guide_dismissed"

        const val DEFAULT_SCREEN_OFF_DELAY_SECONDS = 30
        const val MIN_DELAY_SECONDS = 0
        const val MAX_DELAY_SECONDS = 300
    }

    var screenOffDelaySeconds: Int
        get() = prefs.getInt(KEY_SCREEN_OFF_DELAY_SECONDS, DEFAULT_SCREEN_OFF_DELAY_SECONDS)
        set(value) = prefs.edit().putInt(KEY_SCREEN_OFF_DELAY_SECONDS, value.coerceIn(MIN_DELAY_SECONDS, MAX_DELAY_SECONDS)).apply()

    var wallpaperMode: WallpaperMode
        get() = WallpaperMode.valueOf(
            prefs.getString(KEY_WALLPAPER_MODE, WallpaperMode.LIVE_WALLPAPER.name) ?: WallpaperMode.LIVE_WALLPAPER.name
        )
        set(value) = prefs.edit().putString(KEY_WALLPAPER_MODE, value.name).apply()

    var isFirstLaunch: Boolean
        get() = prefs.getBoolean(KEY_IS_FIRST_LAUNCH, true)
        set(value) = prefs.edit().putBoolean(KEY_IS_FIRST_LAUNCH, value).apply()

    var liveWallpaperGuideDismissed: Boolean
        get() = prefs.getBoolean(KEY_LIVE_WALLPAPER_GUIDE_DISMISSED, false)
        set(value) = prefs.edit().putBoolean(KEY_LIVE_WALLPAPER_GUIDE_DISMISSED, value).apply()
}
