package com.xz.wallflip.data.model

import android.net.Uri

sealed class WallpaperSource {
    data class LocalImage(
        val uri: Uri,
        val portraitTransform: WallpaperTransform = WallpaperTransform.Default,
        val landscapeTransform: WallpaperTransform = WallpaperTransform.Default
    ) : WallpaperSource() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is LocalImage) return false
            return uri == other.uri &&
                   portraitTransform == other.portraitTransform &&
                   landscapeTransform == other.landscapeTransform
        }

        override fun hashCode(): Int {
            var result = uri.hashCode()
            result = 31 * result + portraitTransform.hashCode()
            result = 31 * result + landscapeTransform.hashCode()
            return result
        }
    }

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
