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
        val renderedLandscapeCachePath: String? = null,
        val livePhotoVideoFileName: String? = null,
        val livePhotoEnabled: Boolean = false,
        val imageWidth: Int = 0,
        val imageHeight: Int = 0,
        val isVideoWallpaper: Boolean = false,
        val slowMotionMode: SlowMotionMode = SlowMotionMode.OPTICAL_FLOW,
    ) : WallpaperSource() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is LocalImage) return false
            return uri == other.uri &&
                   portraitTransform == other.portraitTransform &&
                   landscapeTransform == other.landscapeTransform &&
                   renderedCachePath == other.renderedCachePath &&
                   renderedLandscapeCachePath == other.renderedLandscapeCachePath &&
                   livePhotoVideoFileName == other.livePhotoVideoFileName &&
                   livePhotoEnabled == other.livePhotoEnabled &&
                   imageWidth == other.imageWidth &&
                   imageHeight == other.imageHeight &&
                   isVideoWallpaper == other.isVideoWallpaper &&
                   slowMotionMode == other.slowMotionMode
        }

        override fun hashCode(): Int {
            var result = uri.hashCode()
            result = 31 * result + portraitTransform.hashCode()
            result = 31 * result + landscapeTransform.hashCode()
            result = 31 * result + (renderedCachePath?.hashCode() ?: 0)
            result = 31 * result + (renderedLandscapeCachePath?.hashCode() ?: 0)
            result = 31 * result + (livePhotoVideoFileName?.hashCode() ?: 0)
            result = 31 * result + livePhotoEnabled.hashCode()
            result = 31 * result + imageWidth
            result = 31 * result + imageHeight
            result = 31 * result + isVideoWallpaper.hashCode()
            result = 31 * result + slowMotionMode.hashCode()
            return result
        }
    }

    @Serializable
    data class NetworkImage(val url: String) : WallpaperSource()

    @Serializable
    data class SolidColor(val color: Int) : WallpaperSource()
}

@Serializable
enum class SlowMotionMode { OPTICAL_FLOW }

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
