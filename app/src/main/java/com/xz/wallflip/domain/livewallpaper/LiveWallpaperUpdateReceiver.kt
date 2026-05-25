package com.xz.wallflip.domain.livewallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log

class LiveWallpaperUpdateReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "LiveWallpaperUpdateRx"
        const val ACTION_WALLPAPER_UPDATED = "com.xz.wallflip.LIVE_WALLPAPER_UPDATED"
        const val EXTRA_WALLPAPER_SOURCE_JSON = "wallpaper_source_json"
        const val EXTRA_LOCK_WALLPAPER_SOURCE_JSON = "lock_wallpaper_source_json"
        const val EXTRA_UPDATE_TIMESTAMP = "update_timestamp"

        fun createIntentFilter(): IntentFilter {
            return IntentFilter(ACTION_WALLPAPER_UPDATED)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_WALLPAPER_UPDATED) {
            val timestamp = intent.getLongExtra(EXTRA_UPDATE_TIMESTAMP, 0)
            val sourceJson = intent.getStringExtra(EXTRA_WALLPAPER_SOURCE_JSON)
            Log.d(TAG, "onReceive: Wallpaper update broadcast received")
            Log.d(TAG, "onReceive: Timestamp=$timestamp, hasSource=${sourceJson != null}")
        }
    }
}
