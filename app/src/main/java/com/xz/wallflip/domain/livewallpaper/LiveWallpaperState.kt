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
    const val KEY_LOCK_WALLPAPER_SOURCE = "current_lock_wallpaper_source"
    const val KEY_DESKTOP_WALLPAPER_SOURCE = "current_desktop_wallpaper_source"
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
        saveWallpapers(context, source, source)
    }

    fun saveWallpapers(context: Context, lockSource: WallpaperSource, desktopSource: WallpaperSource) {
        Log.d(TAG, "saveWallpapers: lock=$lockSource, desktop=$desktopSource")
        val prefs = getPrefs(context)
        val lockJson = json.encodeToString(lockSource)
        val desktopJson = json.encodeToString(desktopSource)
        val timestamp = System.currentTimeMillis()

        prefs.edit()
            .putString(KEY_CURRENT_WALLPAPER_SOURCE, desktopJson)
            .putString(KEY_LOCK_WALLPAPER_SOURCE, lockJson)
            .putString(KEY_DESKTOP_WALLPAPER_SOURCE, desktopJson)
            .putLong(KEY_UPDATE_TIMESTAMP, timestamp)
            .commit()

        val intent = Intent(LiveWallpaperUpdateReceiver.ACTION_WALLPAPER_UPDATED).apply {
            putExtra(LiveWallpaperUpdateReceiver.EXTRA_WALLPAPER_SOURCE_JSON, desktopJson)
            putExtra(LiveWallpaperUpdateReceiver.EXTRA_LOCK_WALLPAPER_SOURCE_JSON, lockJson)
            putExtra(LiveWallpaperUpdateReceiver.EXTRA_UPDATE_TIMESTAMP, timestamp)
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)
        Log.d(TAG, "saveWallpapers: Broadcast sent (lock + desktop)")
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

    fun getLockWallpaper(context: Context): WallpaperSource? {
        val jsonString = getPrefs(context).getString(KEY_LOCK_WALLPAPER_SOURCE, null) ?: return null
        return try { json.decodeFromString<WallpaperSource>(jsonString) } catch (_: Exception) { null }
    }

    fun getDesktopWallpaper(context: Context): WallpaperSource? {
        val jsonString = getPrefs(context).getString(KEY_DESKTOP_WALLPAPER_SOURCE, null) ?: return null
        return try { json.decodeFromString<WallpaperSource>(jsonString) } catch (_: Exception) { null }
    }

    fun notifyUpdate(context: Context) {
        val prefs = getPrefs(context)
        val timestamp = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_UPDATE_TIMESTAMP, timestamp)
            .apply()

        // 发送广播通知
        val intent = Intent(LiveWallpaperUpdateReceiver.ACTION_WALLPAPER_UPDATED).apply {
            putExtra(LiveWallpaperUpdateReceiver.EXTRA_UPDATE_TIMESTAMP, timestamp)
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)
        Log.d(TAG, "notifyUpdate: Broadcast sent with timestamp=$timestamp")
    }
}
