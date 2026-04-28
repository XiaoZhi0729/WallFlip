package com.xz.wallflip.domain.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.xz.wallflip.data.model.WallpaperSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WallpaperSetter(private val context: Context) {
    private val wallpaperManager = WallpaperManager.getInstance(context)
    private val imageLoader = ImageLoader(context)

    suspend fun setWallpaper(source: WallpaperSource): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val bitmap = when (source) {
                is WallpaperSource.LocalImage -> loadLocalImage(source)
                is WallpaperSource.NetworkImage -> loadNetworkImage(source)
                is WallpaperSource.SolidColor -> createSolidColorBitmap(source)
            }

            wallpaperManager.setBitmap(bitmap)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun loadLocalImage(source: WallpaperSource.LocalImage): Bitmap {
        val request = ImageRequest.Builder(context)
            .data(source.uri)
            .build()

        val result = imageLoader.execute(request)
        if (result is SuccessResult) {
            return result.image.toBitmap()
        } else {
            throw IllegalStateException("Failed to load local image")
        }
    }

    private suspend fun loadNetworkImage(source: WallpaperSource.NetworkImage): Bitmap {
        val request = ImageRequest.Builder(context)
            .data(source.url)
            .build()

        val result = imageLoader.execute(request)
        if (result is SuccessResult) {
            return result.image.toBitmap()
        } else {
            throw IllegalStateException("Failed to load network image")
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
