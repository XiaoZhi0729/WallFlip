package com.xz.wallflip.data.model

import android.net.Uri

sealed class WallpaperSource {
    data class LocalImage(
        val uri: Uri,
        val portraitTransform: WallpaperTransform = WallpaperTransform.Default,
        val landscapeTransform: WallpaperTransform = WallpaperTransform.Default
    ) : WallpaperSource()

    data class NetworkImage(val url: String) : WallpaperSource()

    data class SolidColor(val color: Int) : WallpaperSource()
}

data class WallpaperTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationDegrees: Float = 0f,
    val blurRadius: Float = 0f,
    val brightness: Float = 0f
) {
    companion object {
        val Default = WallpaperTransform()
    }
}
