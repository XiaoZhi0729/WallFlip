package com.xz.wallflip.data.preferences

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("wallflip_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_FIRST_LAUNCH = "is_first_launch"
        private const val KEY_LIVE_WALLPAPER_GUIDE_DISMISSED = "live_wallpaper_guide_dismissed"
        private const val KEY_BACKGROUND_SERVICE_ENABLED = "background_service_enabled"
        private const val KEY_AUTO_START_GUIDE_ENABLED = "auto_start_guide_enabled"
        private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
        private const val KEY_HAS_UPDATE_AVAILABLE = "has_update_available"
        private const val KEY_DEVELOPER_MODE_ENABLED = "developer_mode_enabled"
        private const val KEY_CHECK_UPDATE_ON_STARTUP = "check_update_on_startup"
    }

    var isFirstLaunch: Boolean
        get() = prefs.getBoolean(KEY_IS_FIRST_LAUNCH, true)
        set(value) = prefs.edit().putBoolean(KEY_IS_FIRST_LAUNCH, value).apply()

    var liveWallpaperGuideDismissed: Boolean
        get() = prefs.getBoolean(KEY_LIVE_WALLPAPER_GUIDE_DISMISSED, false)
        set(value) = prefs.edit().putBoolean(KEY_LIVE_WALLPAPER_GUIDE_DISMISSED, value).apply()

    var backgroundServiceEnabled: Boolean
        get() = prefs.getBoolean(KEY_BACKGROUND_SERVICE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_BACKGROUND_SERVICE_ENABLED, value).apply()

    var autoStartGuideEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_START_GUIDE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_START_GUIDE_ENABLED, value).apply()

    var lastSeenVersionCode: Int
        get() = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
        set(value) = prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, value).apply()

    var hasUpdateAvailable: Boolean
        get() = prefs.getBoolean(KEY_HAS_UPDATE_AVAILABLE, false)
        set(value) = prefs.edit().putBoolean(KEY_HAS_UPDATE_AVAILABLE, value).apply()

    var developerModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_DEVELOPER_MODE_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_DEVELOPER_MODE_ENABLED, value).apply()

    var checkUpdateOnStartup: Boolean
        get() = prefs.getBoolean(KEY_CHECK_UPDATE_ON_STARTUP, true)
        set(value) = prefs.edit().putBoolean(KEY_CHECK_UPDATE_ON_STARTUP, value).apply()
}
