package com.xz.wallflip.data.model

import android.net.Uri
import kotlinx.serialization.Serializable

@Serializable
sealed class WallpaperSource {
    @Serializable
    data class LocalImage(
        @Serializable(with = UriSerializer::class)
        val uri: Uri,
        val portraitTransform: WallpaperTransform = WallpaperTransform.Default,
        val landscapeTransform: WallpaperTransform = WallpaperTransform.Default,
        val renderedCachePath: String? = null,
        val renderedLandscapeCachePath: String? = null
    ) : WallpaperSource() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is LocalImage) return false
            return uri == other.uri &&
                   portraitTransform == other.portraitTransform &&
                   landscapeTransform == other.landscapeTransform &&
                   renderedCachePath == other.renderedCachePath &&
                   renderedLandscapeCachePath == other.renderedLandscapeCachePath
        }

        override fun hashCode(): Int {
            var result = uri.hashCode()
            result = 31 * result + portraitTransform.hashCode()
            result = 31 * result + landscapeTransform.hashCode()
            result = 31 * result + (renderedCachePath?.hashCode() ?: 0)
            result = 31 * result + (renderedLandscapeCachePath?.hashCode() ?: 0)
            return result
        }
    }

    @Serializable
    data class NetworkImage(val url: String) : WallpaperSource()

    @Serializable
    data class SolidColor(val color: Int) : WallpaperSource()
}

@Serializable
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
