package com.xz.wallflip.domain.livewallpaper

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import com.xz.wallflip.data.model.WallpaperSource
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object LiveWallpaperState {
    private const val TAG = "LiveWallpaperState"
    const val PREFS_NAME = "wallflip_live_wallpaper_state"
    const val KEY_CURRENT_WALLPAPER_SOURCE = "current_wallpaper_source"
    private const val KEY_UPDATE_TIMESTAMP = "update_timestamp"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE or Context.MODE_MULTI_PROCESS
        )
    }

    fun saveCurrentWallpaper(context: Context, source: WallpaperSource) {
        Log.d(TAG, "saveCurrentWallpaper: Saving wallpaper source: $source")
        val prefs = getPrefs(context)
        val jsonString = json.encodeToString(source)
        Log.d(TAG, "saveCurrentWallpaper: JSON string: $jsonString")
        val timestamp = System.currentTimeMillis()
        val success = prefs.edit()
            .putString(KEY_CURRENT_WALLPAPER_SOURCE, jsonString)
            .putLong(KEY_UPDATE_TIMESTAMP, timestamp)
            .commit()
        Log.d(TAG, "saveCurrentWallpaper: Commit success: $success")

        // 发送广播通知
        if (success) {
            val intent = Intent(LiveWallpaperUpdateReceiver.ACTION_WALLPAPER_UPDATED).apply {
                putExtra(LiveWallpaperUpdateReceiver.EXTRA_WALLPAPER_SOURCE_JSON, jsonString)
                putExtra(LiveWallpaperUpdateReceiver.EXTRA_UPDATE_TIMESTAMP, timestamp)
                setPackage(context.packageName)
            }
            context.sendBroadcast(intent)
            Log.d(TAG, "saveCurrentWallpaper: Broadcast sent")

            // 读回验证
            val readBack = getCurrentWallpaper(context)
            Log.d(TAG, "saveCurrentWallpaper: Read-back verification: ${readBack == source}")
        }
    }

    fun getCurrentWallpaper(context: Context): WallpaperSource? {
        val prefs = getPrefs(context)
        val jsonString = prefs.getString(KEY_CURRENT_WALLPAPER_SOURCE, null) ?: return null
        return try {
            json.decodeFromString<WallpaperSource>(jsonString)
        } catch (e: Exception) {
            null
        }
    }

    fun notifyUpdate(context: Context) {
        val prefs = getPrefs(context)
        val timestamp = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_UPDATE_TIMESTAMP, timestamp)
            .commit()

        // 发送广播通知
        val intent = Intent(LiveWallpaperUpdateReceiver.ACTION_WALLPAPER_UPDATED).apply {
            putExtra(LiveWallpaperUpdateReceiver.EXTRA_UPDATE_TIMESTAMP, timestamp)
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)
        Log.d(TAG, "notifyUpdate: Broadcast sent with timestamp=$timestamp")
    }
}
