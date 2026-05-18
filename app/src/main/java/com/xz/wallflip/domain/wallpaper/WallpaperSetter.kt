package com.xz.wallflip.domain.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.xz.wallflip.data.model.WallpaperSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class WallpaperSetter(private val context: Context) {
    private val wallpaperManager = WallpaperManager.getInstance(context)
    private val imageLoader = ImageLoader(context)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun setWallpaper(source: WallpaperSource): Result<Unit> = withContext(Dispatchers.IO) {
        var bitmap: Bitmap? = null
        try {
            if (source == getLastSetSource(KEY_LAST_SYSTEM_SOURCE)) {
                Log.i(TAG, "setWallpaper: skipping duplicate source")
                return@withContext Result.success(Unit)
            }
            bitmap = loadBitmap(source)
            Log.i(TAG, "setWallpaper: bitmap ${bitmap.width}x${bitmap.height}, setting home screen")
            wallpaperManager.setBitmap(bitmap)
            saveLastSource(KEY_LAST_SYSTEM_SOURCE, source)
            Log.i(TAG, "setWallpaper: home screen set successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "setWallpaper: failed", e)
            Result.failure(e)
        } finally {
            bitmap?.recycle()
        }
    }

    suspend fun setWallpaperToBoth(source: WallpaperSource): Result<Unit> = withContext(Dispatchers.IO) {
        var bitmap: Bitmap? = null
        try {
            if (source == getLastSetSource(KEY_LAST_BOTH_SOURCE)) {
                Log.i(TAG, "setWallpaperToBoth: skipping duplicate source")
                return@withContext Result.success(Unit)
            }
            bitmap = loadBitmap(source)
            Log.i(TAG, "setWallpaperToBoth: bitmap ${bitmap.width}x${bitmap.height}")

            coroutineScope {
                val lockJob = async {
                    wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                    Log.i(TAG, "setWallpaperToBoth: lock screen set")
                }
                val systemJob = async {
                    wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                    Log.i(TAG, "setWallpaperToBoth: home screen set")
                }
                systemJob.await()
                lockJob.await()
            }

            saveLastSource(KEY_LAST_BOTH_SOURCE, source)
            Log.i(TAG, "setWallpaperToBoth: both screens set successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "setWallpaperToBoth: failed", e)
            Result.failure(e)
        } finally {
            bitmap?.recycle()
        }
    }

    private fun getLastSetSource(key: String): WallpaperSource? {
        val raw = prefs.getString(key, null) ?: return null
        val parts = raw.split("|", limit = 6)

        if (parts.size < 2) {
            Log.w(TAG, "getLastSetSource: invalid format, parts.size=${parts.size}")
            return null
        }

        return when (parts[0]) {
            "local" -> {
                val uriString = parts.getOrNull(1)
                if (uriString.isNullOrBlank()) {
                    Log.w(TAG, "getLastSetSource: empty URI for local image")
                    return null
                }
                try {
                    WallpaperSource.LocalImage(Uri.parse(uriString))
                } catch (e: Exception) {
                    Log.w(TAG, "getLastSetSource: invalid URI: $uriString", e)
                    null
                }
            }
            "url" -> {
                val url = parts.getOrNull(1)
                if (url.isNullOrBlank()) {
                    Log.w(TAG, "getLastSetSource: empty URL for network image")
                    return null
                }
                WallpaperSource.NetworkImage(url)
            }
            "color" -> {
                val colorString = parts.getOrNull(1)
                val color = colorString?.toIntOrNull()
                if (color == null) {
                    Log.w(TAG, "getLastSetSource: invalid color: $colorString")
                    return null
                }
                WallpaperSource.SolidColor(color)
            }
            else -> {
                Log.w(TAG, "getLastSetSource: unknown type: ${parts[0]}")
                null
            }
        }
    }

    private fun saveLastSource(key: String, source: WallpaperSource) {
        val raw = when (source) {
            is WallpaperSource.LocalImage -> "local|${source.uri}|${source.portraitTransform}|${source.landscapeTransform}"
            is WallpaperSource.NetworkImage -> "url|${source.url}"
            is WallpaperSource.SolidColor -> "color|${source.color}"
        }
        prefs.edit().putString(key, raw).apply()
    }

    companion object {
        private const val TAG = "WallFlip_WallpaperSetter"
        private const val PREFS_NAME = "wallflip_wallpaper_state"
        private const val KEY_LAST_SYSTEM_SOURCE = "last_set_system_wallpaper_source"
        private const val KEY_LAST_BOTH_SOURCE = "last_set_both_wallpaper_source"
    }

    private suspend fun loadBitmap(source: WallpaperSource): Bitmap = when (source) {
        is WallpaperSource.LocalImage -> loadLocalImage(source)
        is WallpaperSource.NetworkImage -> loadNetworkImage(source)
        is WallpaperSource.SolidColor -> createSolidColorBitmap(source)
    }

    private suspend fun loadLocalImage(source: WallpaperSource.LocalImage): Bitmap {
        val request = ImageRequest.Builder(context)
            .data(source.uri)
            .build()

        val result = imageLoader.execute(request)
        if (result is SuccessResult) {
            val rawBitmap = result.image.toBitmap()
            val targetWidth = wallpaperManager.desiredMinimumWidth.takeIf { it > 0 } ?: 1080
            val targetHeight = wallpaperManager.desiredMinimumHeight.takeIf { it > 0 } ?: 1920
            val transform = if (targetHeight >= targetWidth) {
                source.portraitTransform
            } else {
                source.landscapeTransform
            }
            return try {
                WallpaperRenderer.renderBitmap(
                    source = rawBitmap,
                    targetWidth = targetWidth,
                    targetHeight = targetHeight,
                    transform = transform
                )
            } finally {
                rawBitmap.recycle()
            }
        } else {
            throw IllegalStateException("Failed to load local image")
        }
    }

    private suspend fun loadNetworkImage(source: WallpaperSource.NetworkImage): Bitmap {
        val request = ImageRequest.Builder(context)
            .data(source.url)
            .build()

        return withContext(Dispatchers.IO) {
            withTimeout(45000L) {
                val result = imageLoader.execute(request)
                if (result is SuccessResult) {
                    result.image.toBitmap()
                } else {
                    throw IllegalStateException("Failed to load network image")
                }
            }
        }
    }

    private fun createSolidColorBitmap(source: WallpaperSource.SolidColor): Bitmap {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            color = source.color
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        return bitmap
    }
}
